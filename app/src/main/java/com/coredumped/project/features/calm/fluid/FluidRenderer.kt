package com.coredumped.project.features.calm.fluid

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "FluidRenderer"

private data class RgbColor(
    var r: Float,
    var g: Float,
    var b: Float
)

private class FluidPointer(
    val id: Int,
    var texcoordX: Float = 0f,
    var texcoordY: Float = 0f,
    var prevTexcoordX: Float = 0f,
    var prevTexcoordY: Float = 0f,
    var deltaX: Float = 0f,
    var deltaY: Float = 0f,
    var down: Boolean = false,
    var moved: Boolean = false,
    var color: RgbColor = RgbColor(0.15f, 0f, 0.15f)
)

private sealed class PointerCommand {
    data class Down(val id: Int, val x: Float, val y: Float) : PointerCommand()
    data class Move(val id: Int, val x: Float, val y: Float) : PointerCommand()
    data class Up(val id: Int) : PointerCommand()
    data class RandomSplats(val amount: Int) : PointerCommand()
}

class FluidRenderer(
    private val context: Context,
    private val onReady: () -> Unit = {},
    private val onUnsupported: () -> Unit = {}
) : GLSurfaceView.Renderer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val commandQueue = ConcurrentLinkedQueue<PointerCommand>()
    private val pointers = HashMap<Int, FluidPointer>()

    private var surfaceWidth = 1
    private var surfaceHeight = 1
    private var hasNotifiedReady = false

    /** True when this GPU can't run the simulation; we stop drawing and the UI shows a fallback. */
    @Volatile
    private var isUnsupported = false

    private var lastUpdateTimeNs = 0L
    private var colorUpdateTimer = 0f

    private lateinit var capabilities: GlCapabilities
    private lateinit var config: FluidConfig

    // Fullscreen quad buffers
    private var quadVbo = 0
    private var quadIbo = 0

    // Shaders & Programs
    private var baseVertexShader = 0
    private var blurVertexShader = 0
    private lateinit var blurProgram: GlProgram
    private lateinit var copyProgram: GlProgram
    private lateinit var clearProgram: GlProgram
    private lateinit var colorProgram: GlProgram
    private lateinit var bloomPrefilterProgram: GlProgram
    private lateinit var bloomBlurProgram: GlProgram
    private lateinit var bloomFinalProgram: GlProgram
    private lateinit var sunraysMaskProgram: GlProgram
    private lateinit var sunraysProgram: GlProgram
    private lateinit var splatProgram: GlProgram
    private lateinit var advectionProgram: GlProgram
    private lateinit var divergenceProgram: GlProgram
    private lateinit var curlProgram: GlProgram
    private lateinit var vorticityProgram: GlProgram
    private lateinit var pressureProgram: GlProgram
    private lateinit var gradientSubtractProgram: GlProgram
    private lateinit var displayMaterial: GlMaterial

    private var ditheringTexture: DitheringTexture? = null

    // Framebuffers
    private var dye: DoubleFBO? = null
    private var velocity: DoubleFBO? = null
    private var divergence: FBO? = null
    private var curl: FBO? = null
    private var pressure: DoubleFBO? = null
    private var bloom: FBO? = null
    private val bloomFramebuffers = mutableListOf<FBO>()
    private var sunrays: FBO? = null
    private var sunraysTemp: FBO? = null

    fun onPointerDown(id: Int, x: Float, y: Float) {
        commandQueue.add(PointerCommand.Down(id, x, y))
    }

    fun onPointerMove(id: Int, x: Float, y: Float) {
        commandQueue.add(PointerCommand.Move(id, x, y))
    }

    fun onPointerUp(id: Int) {
        commandQueue.add(PointerCommand.Up(id))
    }

    fun queueRandomSplats(amount: Int) {
        commandQueue.add(PointerCommand.RandomSplats(amount))
    }

    override fun onSurfaceCreated(gl: GL10?, eglConfig: EGLConfig?) {
        // Reset FBO references because any recreated EGL context invalidates old GL handles
        dye = null
        velocity = null
        divergence = null
        curl = null
        pressure = null
        bloom = null
        bloomFramebuffers.clear()
        sunrays = null
        sunraysTemp = null
        hasNotifiedReady = false

        val glVersion = GLES20.glGetString(GLES20.GL_VERSION) ?: ""
        val glRenderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "unknown"
        val isGLES3 = glVersion.contains("OpenGL ES 3.")
        Log.d(TAG, "Surface created: version=$glVersion, renderer=$glRenderer")

        capabilities = detectCapabilities(isGLES3)
        config = createConfigForDevice(context, glRenderer, capabilities.supportLinearFiltering)
        Log.d(TAG, "Active config: $config")

        GLES20.glClearColor(0f, 0f, 0f, 1f)
        shaderSetupFailed = false
        initQuadBuffers()
        initPrograms()
        ditheringTexture = DitheringTexture()
        updateKeywords()

        // Velocity/pressure are signed and exceed 1.0, so the RGBA8 last-resort format clamps them
        // and the fluid can't move left/down. Together with shader failures (e.g. no fragment highp
        // on Mali-4xx), that means this GPU can't run the sim: show the calm fallback instead.
        val only8BitTargets = capabilities.formatRGBA.type == GLES20.GL_UNSIGNED_BYTE
        if (shaderSetupFailed || only8BitTargets) {
            Log.w(TAG, "Fluid sim unsupported (shaderFailed=$shaderSetupFailed, rgba8=$only8BitTargets); using fallback")
            isUnsupported = true
            mainHandler.post { onUnsupported() }
            return
        }

        lastUpdateTimeNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        if (width <= 0 || height <= 0 || isUnsupported) return
        surfaceWidth = width
        surfaceHeight = height
        Log.d(TAG, "Surface changed: ${width}x${height}")

        val isFirstInit = (dye == null)
        initFramebuffers()

        if (isFirstInit) {
            multipleSplats(Random.nextInt(5, 25))
        }

        if (!hasNotifiedReady) {
            hasNotifiedReady = true
            mainHandler.post { onReady() }
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        if (isUnsupported) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            return
        }
        if (dye == null || velocity == null) return

        val dt = calcDeltaTime()
        drainCommands()
        updateColors(dt)
        applyInputs()
        step(dt)
        render(null)
    }

    private fun initQuadBuffers() {
        val vertices = floatArrayOf(
            -1f, -1f,
            -1f, 1f,
            1f, 1f,
            1f, -1f
        )
        val indices = shortArrayOf(0, 1, 2, 0, 2, 3)

        val vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(vertices)
                position(0)
            }

        val indexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply {
                put(indices)
                position(0)
            }

        val buffers = IntArray(2)
        GLES20.glGenBuffers(2, buffers, 0)
        quadVbo = buffers[0]
        quadIbo = buffers[1]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertices.size * 4,
            vertexBuffer,
            GLES20.GL_STATIC_DRAW
        )

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, quadIbo)
        GLES20.glBufferData(
            GLES20.GL_ELEMENT_ARRAY_BUFFER,
            indices.size * 2,
            indexBuffer,
            GLES20.GL_STATIC_DRAW
        )

        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glEnableVertexAttribArray(0)
    }

    private fun initPrograms() {
        baseVertexShader = compileShader(GLES20.GL_VERTEX_SHADER, FluidShaderSources.BASE_VERTEX_SHADER)
        blurVertexShader = compileShader(GLES20.GL_VERTEX_SHADER, FluidShaderSources.BLUR_VERTEX_SHADER)

        fun buildProgram(vs: Int, fsSource: String, keywords: List<String>? = null): GlProgram {
            val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource, keywords)
            val prog = GlProgram(vs, fs)
            GLES20.glDeleteShader(fs)
            return prog
        }

        blurProgram = buildProgram(blurVertexShader, FluidShaderSources.BLUR_SHADER)
        copyProgram = buildProgram(baseVertexShader, FluidShaderSources.COPY_SHADER)
        clearProgram = buildProgram(baseVertexShader, FluidShaderSources.CLEAR_SHADER)
        colorProgram = buildProgram(baseVertexShader, FluidShaderSources.COLOR_SHADER)
        bloomPrefilterProgram = buildProgram(baseVertexShader, FluidShaderSources.BLOOM_PREFILTER_SHADER)
        bloomBlurProgram = buildProgram(baseVertexShader, FluidShaderSources.BLOOM_BLUR_SHADER)
        bloomFinalProgram = buildProgram(baseVertexShader, FluidShaderSources.BLOOM_FINAL_SHADER)
        sunraysMaskProgram = buildProgram(baseVertexShader, FluidShaderSources.SUNRAYS_MASK_SHADER)
        sunraysProgram = buildProgram(baseVertexShader, FluidShaderSources.SUNRAYS_SHADER)
        splatProgram = buildProgram(baseVertexShader, FluidShaderSources.SPLAT_SHADER)
        advectionProgram = buildProgram(
            baseVertexShader,
            FluidShaderSources.ADVECTION_SHADER,
            if (capabilities.supportLinearFiltering) null else listOf("MANUAL_FILTERING")
        )
        divergenceProgram = buildProgram(baseVertexShader, FluidShaderSources.DIVERGENCE_SHADER)
        curlProgram = buildProgram(baseVertexShader, FluidShaderSources.CURL_SHADER)
        vorticityProgram = buildProgram(baseVertexShader, FluidShaderSources.VORTICITY_SHADER)
        pressureProgram = buildProgram(baseVertexShader, FluidShaderSources.PRESSURE_SHADER)
        gradientSubtractProgram = buildProgram(baseVertexShader, FluidShaderSources.GRADIENT_SUBTRACT_SHADER)

        displayMaterial = GlMaterial(baseVertexShader, FluidShaderSources.DISPLAY_SHADER_SOURCE)
    }

    private fun updateKeywords() {
        val keywords = mutableListOf<String>()
        if (config.shading) keywords.add("SHADING")
        if (config.bloom) keywords.add("BLOOM")
        if (config.sunrays) keywords.add("SUNRAYS")
        displayMaterial.setKeywords(keywords)
    }

    private fun initFramebuffers() {
        val simRes = getResolution(config.simResolution)
        val dyeRes = getResolution(config.dyeResolution)

        val filtering = if (capabilities.supportLinearFiltering) GLES20.GL_LINEAR else GLES20.GL_NEAREST

        GLES20.glDisable(GLES20.GL_BLEND)

        val currentDye = dye
        dye = if (currentDye == null) {
            createDoubleFBO(dyeRes.first, dyeRes.second, capabilities.formatRGBA, filtering)
        } else {
            resizeDoubleFBO(
                currentDye,
                dyeRes.first,
                dyeRes.second,
                capabilities.formatRGBA,
                filtering,
                copyProgram,
                ::blit
            )
        }

        val currentVelocity = velocity
        velocity = if (currentVelocity == null) {
            createDoubleFBO(simRes.first, simRes.second, capabilities.formatRG, filtering)
        } else {
            resizeDoubleFBO(
                currentVelocity,
                simRes.first,
                simRes.second,
                capabilities.formatRG,
                filtering,
                copyProgram,
                ::blit
            )
        }

        divergence?.delete()
        curl?.delete()
        pressure?.delete()

        divergence = createFBO(simRes.first, simRes.second, capabilities.formatR, GLES20.GL_NEAREST)
        curl = createFBO(simRes.first, simRes.second, capabilities.formatR, GLES20.GL_NEAREST)
        pressure = createDoubleFBO(simRes.first, simRes.second, capabilities.formatR, GLES20.GL_NEAREST)

        initBloomFramebuffers(filtering)
        initSunraysFramebuffers(filtering)
    }

    private fun initBloomFramebuffers(filtering: Int) {
        bloom?.delete()
        for (fbo in bloomFramebuffers) {
            fbo.delete()
        }
        bloomFramebuffers.clear()

        if (!config.bloom) {
            bloom = null
            return
        }

        val res = getResolution(config.bloomResolution)
        bloom = createFBO(res.first, res.second, capabilities.formatRGBA, filtering)

        for (i in 0 until config.bloomIterations) {
            val w = res.first shr (i + 1)
            val h = res.second shr (i + 1)
            if (w < 2 || h < 2) break
            bloomFramebuffers.add(createFBO(w, h, capabilities.formatRGBA, filtering))
        }
    }

    private fun initSunraysFramebuffers(filtering: Int) {
        sunrays?.delete()
        sunraysTemp?.delete()

        if (!config.sunrays) {
            sunrays = null
            sunraysTemp = null
            return
        }

        val res = getResolution(config.sunraysResolution)
        sunrays = createFBO(res.first, res.second, capabilities.formatR, filtering)
        sunraysTemp = createFBO(res.first, res.second, capabilities.formatR, filtering)
    }

    private fun blit(target: FBO?, clear: Boolean = false) {
        if (target == null) {
            GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        } else {
            GLES20.glViewport(0, 0, target.width, target.height)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, target.fbo)
        }

        if (clear) {
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        }

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, quadIbo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, 6, GLES20.GL_UNSIGNED_SHORT, 0)
    }

    private fun calcDeltaTime(): Float {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastUpdateTimeNs) / 1_000_000_000.0).toFloat()
        lastUpdateTimeNs = nowNs
        return min(dt.coerceAtLeast(0.0001f), 0.016666f)
    }

    private fun drainCommands() {
        while (true) {
            val cmd = commandQueue.poll() ?: break
            when (cmd) {
                is PointerCommand.Down -> {
                    val pointer = pointers.getOrPut(cmd.id) { FluidPointer(cmd.id) }
                    updatePointerDownData(pointer, cmd.x, cmd.y)
                    if (cmd.id >= 0) {
                        // Tap splash and the following drag share one hue so they blend, not whiten
                        val hue = Random.nextFloat()
                        pointer.color = hsvToRgb(hue, 1f, 1f).apply {
                            r *= 0.15f
                            g *= 0.15f
                            b *= 0.15f
                        }
                        pokeSplash(pointer.texcoordX, pointer.texcoordY, hue)
                    }
                }
                is PointerCommand.Move -> {
                    val pointer = pointers[cmd.id]
                    if (pointer != null && pointer.down) {
                        updatePointerMoveData(pointer, cmd.x, cmd.y)
                    }
                }
                is PointerCommand.Up -> {
                    pointers[cmd.id]?.down = false
                    pointers.remove(cmd.id)
                }
                is PointerCommand.RandomSplats -> {
                    multipleSplats(cmd.amount)
                }
            }
        }
    }

    private fun updateColors(dt: Float) {
        if (!config.colorful) return
        colorUpdateTimer += dt * config.colorUpdateSpeed
        if (colorUpdateTimer >= 1f) {
            colorUpdateTimer = wrap(colorUpdateTimer, 0f, 1f)
            for (pointer in pointers.values) {
                pointer.color = generateColor()
            }
        }
    }

    private fun applyInputs() {
        for (pointer in pointers.values) {
            if (pointer.moved) {
                pointer.moved = false
                splatPointer(pointer)
            }
        }
    }

    private fun step(dt: Float) {
        val vel = velocity ?: return
        val dyeBuf = dye ?: return
        val curlBuf = curl ?: return
        val divBuf = divergence ?: return
        val pressBuf = pressure ?: return

        GLES20.glDisable(GLES20.GL_BLEND)

        curlProgram.bind()
        GLES20.glUniform2f(curlProgram.uniform("texelSize"), vel.texelSizeX, vel.texelSizeY)
        GLES20.glUniform1i(curlProgram.uniform("uVelocity"), vel.read.attach(0))
        blit(curlBuf)

        vorticityProgram.bind()
        GLES20.glUniform2f(vorticityProgram.uniform("texelSize"), vel.texelSizeX, vel.texelSizeY)
        GLES20.glUniform1i(vorticityProgram.uniform("uVelocity"), vel.read.attach(0))
        GLES20.glUniform1i(vorticityProgram.uniform("uCurl"), curlBuf.attach(1))
        GLES20.glUniform1f(vorticityProgram.uniform("curl"), config.curl)
        GLES20.glUniform1f(vorticityProgram.uniform("dt"), dt)
        blit(vel.write)
        vel.swap()

        divergenceProgram.bind()
        GLES20.glUniform2f(divergenceProgram.uniform("texelSize"), vel.texelSizeX, vel.texelSizeY)
        GLES20.glUniform1i(divergenceProgram.uniform("uVelocity"), vel.read.attach(0))
        blit(divBuf)

        clearProgram.bind()
        GLES20.glUniform1i(clearProgram.uniform("uTexture"), pressBuf.read.attach(0))
        GLES20.glUniform1f(clearProgram.uniform("value"), config.pressure)
        blit(pressBuf.write)
        pressBuf.swap()

        pressureProgram.bind()
        GLES20.glUniform2f(pressureProgram.uniform("texelSize"), vel.texelSizeX, vel.texelSizeY)
        GLES20.glUniform1i(pressureProgram.uniform("uDivergence"), divBuf.attach(0))
        for (i in 0 until config.pressureIterations) {
            GLES20.glUniform1i(pressureProgram.uniform("uPressure"), pressBuf.read.attach(1))
            blit(pressBuf.write)
            pressBuf.swap()
        }

        gradientSubtractProgram.bind()
        GLES20.glUniform2f(gradientSubtractProgram.uniform("texelSize"), vel.texelSizeX, vel.texelSizeY)
        GLES20.glUniform1i(gradientSubtractProgram.uniform("uPressure"), pressBuf.read.attach(0))
        GLES20.glUniform1i(gradientSubtractProgram.uniform("uVelocity"), vel.read.attach(1))
        blit(vel.write)
        vel.swap()

        advectionProgram.bind()
        GLES20.glUniform2f(advectionProgram.uniform("texelSize"), vel.texelSizeX, vel.texelSizeY)
        if (!capabilities.supportLinearFiltering) {
            GLES20.glUniform2f(advectionProgram.uniform("dyeTexelSize"), vel.texelSizeX, vel.texelSizeY)
        }
        val velocityUnit = vel.read.attach(0)
        GLES20.glUniform1i(advectionProgram.uniform("uVelocity"), velocityUnit)
        GLES20.glUniform1i(advectionProgram.uniform("uSource"), velocityUnit)
        GLES20.glUniform1f(advectionProgram.uniform("dt"), dt)
        GLES20.glUniform1f(advectionProgram.uniform("dissipation"), config.velocityDissipation)
        blit(vel.write)
        vel.swap()

        if (!capabilities.supportLinearFiltering) {
            GLES20.glUniform2f(advectionProgram.uniform("dyeTexelSize"), dyeBuf.texelSizeX, dyeBuf.texelSizeY)
        }
        GLES20.glUniform1i(advectionProgram.uniform("uVelocity"), vel.read.attach(0))
        GLES20.glUniform1i(advectionProgram.uniform("uSource"), dyeBuf.read.attach(1))
        GLES20.glUniform1f(advectionProgram.uniform("dissipation"), config.densityDissipation)
        blit(dyeBuf.write)
        dyeBuf.swap()
    }

    private fun render(target: FBO?) {
        val dyeBuf = dye ?: return

        if (config.bloom) {
            bloom?.let { applyBloom(dyeBuf.read, it) }
        }
        if (config.sunrays) {
            val sr = sunrays
            val srTemp = sunraysTemp
            if (sr != null && srTemp != null) {
                applySunrays(dyeBuf.read, dyeBuf.write, sr)
                blur(sr, srTemp, 1)
            }
        }

        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glEnable(GLES20.GL_BLEND)

        drawColor(target, config.backColorR, config.backColorG, config.backColorB)
        drawDisplay(target)
    }

    private fun drawColor(target: FBO?, r: Float, g: Float, b: Float) {
        colorProgram.bind()
        GLES20.glUniform4f(colorProgram.uniform("color"), r, g, b, 1f)
        blit(target)
    }

    private fun drawDisplay(target: FBO?) {
        val dyeBuf = dye ?: return
        val width = target?.width ?: surfaceWidth
        val height = target?.height ?: surfaceHeight

        displayMaterial.bind()
        if (config.shading) {
            GLES20.glUniform2f(displayMaterial.uniform("texelSize"), 1f / width, 1f / height)
        }
        GLES20.glUniform1i(displayMaterial.uniform("uTexture"), dyeBuf.read.attach(0))

        if (config.bloom) {
            bloom?.let { bloomBuf ->
                GLES20.glUniform1i(displayMaterial.uniform("uBloom"), bloomBuf.attach(1))
            }
            ditheringTexture?.let { dither ->
                GLES20.glUniform1i(displayMaterial.uniform("uDithering"), dither.attach(2))
                GLES20.glUniform2f(
                    displayMaterial.uniform("ditherScale"),
                    width.toFloat() / dither.width,
                    height.toFloat() / dither.height
                )
            }
        }
        if (config.sunrays) {
            sunrays?.let { sr ->
                GLES20.glUniform1i(displayMaterial.uniform("uSunrays"), sr.attach(3))
            }
        }

        blit(target)
    }

    private fun applyBloom(source: FBO, destination: FBO) {
        if (bloomFramebuffers.size < 2) return

        var last = destination

        GLES20.glDisable(GLES20.GL_BLEND)
        bloomPrefilterProgram.bind()
        val knee = config.bloomThreshold * config.bloomSoftKnee + 0.0001f
        val curve0 = config.bloomThreshold - knee
        val curve1 = knee * 2f
        val curve2 = 0.25f / knee
        GLES20.glUniform3f(bloomPrefilterProgram.uniform("curve"), curve0, curve1, curve2)
        GLES20.glUniform1f(bloomPrefilterProgram.uniform("threshold"), config.bloomThreshold)
        GLES20.glUniform1i(bloomPrefilterProgram.uniform("uTexture"), source.attach(0))
        blit(last)

        bloomBlurProgram.bind()
        for (i in bloomFramebuffers.indices) {
            val dest = bloomFramebuffers[i]
            GLES20.glUniform2f(bloomBlurProgram.uniform("texelSize"), last.texelSizeX, last.texelSizeY)
            GLES20.glUniform1i(bloomBlurProgram.uniform("uTexture"), last.attach(0))
            blit(dest)
            last = dest
        }

        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE)
        GLES20.glEnable(GLES20.GL_BLEND)

        for (i in bloomFramebuffers.size - 2 downTo 0) {
            val baseTex = bloomFramebuffers[i]
            GLES20.glUniform2f(bloomBlurProgram.uniform("texelSize"), last.texelSizeX, last.texelSizeY)
            GLES20.glUniform1i(bloomBlurProgram.uniform("uTexture"), last.attach(0))
            blit(baseTex, clear = false)
            last = baseTex
        }

        GLES20.glDisable(GLES20.GL_BLEND)
        bloomFinalProgram.bind()
        GLES20.glUniform2f(bloomFinalProgram.uniform("texelSize"), last.texelSizeX, last.texelSizeY)
        GLES20.glUniform1i(bloomFinalProgram.uniform("uTexture"), last.attach(0))
        GLES20.glUniform1f(bloomFinalProgram.uniform("intensity"), config.bloomIntensity)
        blit(destination)
    }

    private fun applySunrays(source: FBO, mask: FBO, destination: FBO) {
        GLES20.glDisable(GLES20.GL_BLEND)
        sunraysMaskProgram.bind()
        GLES20.glUniform1i(sunraysMaskProgram.uniform("uTexture"), source.attach(0))
        blit(mask)

        sunraysProgram.bind()
        GLES20.glUniform1f(sunraysProgram.uniform("weight"), config.sunraysWeight)
        GLES20.glUniform1i(sunraysProgram.uniform("uTexture"), mask.attach(0))
        blit(destination)
    }

    private fun blur(target: FBO, temp: FBO, iterations: Int) {
        blurProgram.bind()
        for (i in 0 until iterations) {
            GLES20.glUniform2f(blurProgram.uniform("texelSize"), target.texelSizeX, 0f)
            GLES20.glUniform1i(blurProgram.uniform("uTexture"), target.attach(0))
            blit(temp)

            GLES20.glUniform2f(blurProgram.uniform("texelSize"), 0f, target.texelSizeY)
            GLES20.glUniform1i(blurProgram.uniform("uTexture"), temp.attach(0))
            blit(target)
        }
    }

    private fun splatPointer(pointer: FluidPointer) {
        val dx = pointer.deltaX * config.splatForce
        val dy = pointer.deltaY * config.splatForce
        splat(pointer.texcoordX, pointer.texcoordY, dx, dy, pointer.color)
    }

    private fun multipleSplats(amount: Int) {
        for (i in 0 until amount) {
            val color = generateColor()
            color.r *= 10f
            color.g *= 10f
            color.b *= 10f
            val x = Random.nextFloat()
            val y = Random.nextFloat()
            val dx = 1000f * (Random.nextFloat() - 0.5f)
            val dy = 1000f * (Random.nextFloat() - 0.5f)
            splat(x, y, dx, dy, color)
        }
    }

    /**
     * Emits a colorful 6-way radial splash when a user taps or pokes the screen,
     * rewarding children with motor delays who tap instead of dragging smoothly.
     */
    private fun pokeSplash(x: Float, y: Float, baseHue: Float) {
        val aspectRatio = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        // All petals use (nearly) the same hue: spreading hues around the wheel makes the
        // overlapping centre add up to white. Petals are also spaced wider and kept dim so
        // the centre stays a saturated colour (~0.25 peak, similar to a short drag).
        val petalScale = 0.06f
        val petalCount = 6
        val baseOffset = 0.035f
        val offsetXScale = if (aspectRatio > 1f) baseOffset / aspectRatio else baseOffset
        val offsetYScale = if (aspectRatio < 1f) baseOffset * aspectRatio else baseOffset

        for (i in 0 until petalCount) {
            val angle = (i.toFloat() / petalCount) * (2f * PI.toFloat())
            val cosA = cos(angle)
            val sinA = sin(angle)
            val hue = (baseHue + (i - petalCount / 2) * 0.012f + 1f) % 1f
            val color = hsvToRgb(hue, 1f, 1f).apply {
                r *= petalScale
                g *= petalScale
                b *= petalScale
            }
            val sx = (x + cosA * offsetXScale).coerceIn(0.01f, 0.99f)
            val sy = (y + sinA * offsetYScale).coerceIn(0.01f, 0.99f)
            val dx = cosA * 1300f
            val dy = sinA * 1300f
            splat(sx, sy, dx, dy, color)
        }
    }

    private fun splat(
        x: Float,
        y: Float,
        dx: Float,
        dy: Float,
        color: RgbColor,
        radiusMultiplier: Float = 1.0f
    ) {
        val vel = velocity ?: return
        val dyeBuf = dye ?: return
        val aspectRatio = surfaceWidth.toFloat() / surfaceHeight.toFloat()

        GLES20.glDisable(GLES20.GL_BLEND)
        splatProgram.bind()
        GLES20.glUniform1i(splatProgram.uniform("uTarget"), vel.read.attach(0))
        GLES20.glUniform1f(splatProgram.uniform("aspectRatio"), aspectRatio)
        GLES20.glUniform2f(splatProgram.uniform("point"), x, y)
        GLES20.glUniform3f(splatProgram.uniform("color"), dx, dy, 0f)
        GLES20.glUniform1f(
            splatProgram.uniform("radius"),
            correctRadius((config.splatRadius * radiusMultiplier) / 100f)
        )
        blit(vel.write)
        vel.swap()

        GLES20.glUniform1i(splatProgram.uniform("uTarget"), dyeBuf.read.attach(0))
        GLES20.glUniform3f(splatProgram.uniform("color"), color.r, color.g, color.b)
        blit(dyeBuf.write)
        dyeBuf.swap()
    }

    private fun updatePointerDownData(pointer: FluidPointer, posX: Float, posY: Float) {
        pointer.down = true
        pointer.moved = false
        pointer.texcoordX = posX / surfaceWidth.toFloat()
        pointer.texcoordY = 1f - posY / surfaceHeight.toFloat()
        pointer.prevTexcoordX = pointer.texcoordX
        pointer.prevTexcoordY = pointer.texcoordY
        pointer.deltaX = 0f
        pointer.deltaY = 0f
        pointer.color = generateColor()
    }

    private fun updatePointerMoveData(pointer: FluidPointer, posX: Float, posY: Float) {
        pointer.prevTexcoordX = pointer.texcoordX
        pointer.prevTexcoordY = pointer.texcoordY
        pointer.texcoordX = posX / surfaceWidth.toFloat()
        pointer.texcoordY = 1f - posY / surfaceHeight.toFloat()
        pointer.deltaX = correctDeltaX(pointer.texcoordX - pointer.prevTexcoordX)
        pointer.deltaY = correctDeltaY(pointer.texcoordY - pointer.prevTexcoordY)
        pointer.moved = abs(pointer.deltaX) > 0f || abs(pointer.deltaY) > 0f
    }

    private fun correctDeltaX(delta: Float): Float {
        val aspectRatio = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        return if (aspectRatio < 1f) delta * aspectRatio else delta
    }

    private fun correctDeltaY(delta: Float): Float {
        val aspectRatio = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        return if (aspectRatio > 1f) delta / aspectRatio else delta
    }

    private fun correctRadius(radius: Float): Float {
        val aspectRatio = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        return if (aspectRatio > 1f) radius * aspectRatio else radius
    }

    private fun getResolution(resolution: Int): Pair<Int, Int> {
        var aspectRatio = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        if (aspectRatio < 1f) {
            aspectRatio = 1f / aspectRatio
        }
        val minSide = resolution
        val maxSide = (resolution * aspectRatio).roundToInt()
        return if (surfaceWidth > surfaceHeight) {
            Pair(maxSide, minSide)
        } else {
            Pair(minSide, maxSide)
        }
    }

    private fun generateColor(): RgbColor {
        val c = hsvToRgb(Random.nextFloat(), 1f, 1f)
        c.r *= 0.15f
        c.g *= 0.15f
        c.b *= 0.15f
        return c
    }

    private fun hsvToRgb(h: Float, s: Float, v: Float): RgbColor {
        val i = floor(h * 6f).toInt()
        val f = h * 6f - i
        val p = v * (1f - s)
        val q = v * (1f - f * s)
        val t = v * (1f - (1f - f) * s)

        return when (i % 6) {
            0 -> RgbColor(v, t, p)
            1 -> RgbColor(q, v, p)
            2 -> RgbColor(p, v, t)
            3 -> RgbColor(p, q, v)
            4 -> RgbColor(t, p, v)
            else -> RgbColor(v, p, q)
        }
    }

    private fun wrap(value: Float, minVal: Float, maxVal: Float): Float {
        val range = maxVal - minVal
        if (range == 0f) return minVal
        return ((value - minVal) % range) + minVal
    }
}
