package com.coredumped.project.features.calm.fluid

import android.opengl.GLES20
import android.opengl.GLES30
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.floor

private const val TAG = "FluidFramebuffers"
private const val GL_HALF_FLOAT_OES = 0x8D61

data class TextureFormat(
    val internalFormat: Int,
    val format: Int,
    val type: Int
)

data class GlCapabilities(
    val isGLES3: Boolean,
    val formatRGBA: TextureFormat,
    val formatRG: TextureFormat,
    val formatR: TextureFormat,
    val supportLinearFiltering: Boolean
)

fun detectCapabilities(isGLES3: Boolean): GlCapabilities {
    val extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS) ?: ""
    Log.d(TAG, "GL ES 3: $isGLES3")

    if (isGLES3) {
        val rgba16f = probeFormatChain(GLES30.GL_RGBA16F, GLES20.GL_RGBA, GLES30.GL_HALF_FLOAT)
        if (rgba16f != null) {
            val rg16f = probeFormatChain(GLES30.GL_RG16F, GLES30.GL_RG, GLES30.GL_HALF_FLOAT) ?: rgba16f
            val r16f = probeFormatChain(GLES30.GL_R16F, GLES30.GL_RED, GLES30.GL_HALF_FLOAT) ?: rg16f
            val linearSupported = supportRenderTextureFormat(
                rgba16f.internalFormat,
                rgba16f.format,
                rgba16f.type,
                GLES20.GL_LINEAR
            )
            Log.d(
                TAG,
                "Selected ES3 half-float formats: RGBA=${rgba16f.internalFormat}, RG=${rg16f.internalFormat}, R=${r16f.internalFormat}, linear=$linearSupported"
            )
            return GlCapabilities(
                isGLES3 = true,
                formatRGBA = rgba16f,
                formatRG = rg16f,
                formatR = r16f,
                supportLinearFiltering = linearSupported
            )
        }
    }

    // Fallback 1: OES half-float texture FBO (ES 2.0 or drivers exposing OES half-float)
    if (supportRenderTextureFormat(GLES20.GL_RGBA, GLES20.GL_RGBA, GL_HALF_FLOAT_OES, GLES20.GL_NEAREST)) {
        val fmt = TextureFormat(GLES20.GL_RGBA, GLES20.GL_RGBA, GL_HALF_FLOAT_OES)
        val linear = extensions.contains("OES_texture_half_float_linear") &&
            supportRenderTextureFormat(fmt.internalFormat, fmt.format, fmt.type, GLES20.GL_LINEAR)
        Log.d(TAG, "Selected OES half-float format, linear=$linear")
        return GlCapabilities(isGLES3, fmt, fmt, fmt, linear)
    }

    // Fallback 2: ES 3.0 32-bit float FBO
    if (isGLES3 && supportRenderTextureFormat(GLES30.GL_RGBA32F, GLES20.GL_RGBA, GLES20.GL_FLOAT, GLES20.GL_NEAREST)) {
        val fmt = TextureFormat(GLES30.GL_RGBA32F, GLES20.GL_RGBA, GLES20.GL_FLOAT)
        val linear = extensions.contains("OES_texture_float_linear") &&
            supportRenderTextureFormat(fmt.internalFormat, fmt.format, fmt.type, GLES20.GL_LINEAR)
        Log.d(TAG, "Selected ES3 RGBA32F format, linear=$linear")
        return GlCapabilities(true, fmt, fmt, fmt, linear)
    }

    // Ultimate fallback: RGBA8 unsigned byte so simulation never crashes on any driver
    val fallback = TextureFormat(GLES20.GL_RGBA, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE)
    Log.w(TAG, "Falling back to RGBA8 UNSIGNED_BYTE FBOs")
    return GlCapabilities(isGLES3, fallback, fallback, fallback, supportLinearFiltering = true)
}

private fun probeFormatChain(internalFormat: Int, format: Int, type: Int): TextureFormat? {
    if (supportRenderTextureFormat(internalFormat, format, type, GLES20.GL_NEAREST)) {
        return TextureFormat(internalFormat, format, type)
    }
    return when (internalFormat) {
        GLES30.GL_R16F -> probeFormatChain(GLES30.GL_RG16F, GLES30.GL_RG, type)
        GLES30.GL_RG16F -> probeFormatChain(GLES30.GL_RGBA16F, GLES20.GL_RGBA, type)
        else -> null
    }
}

private fun supportRenderTextureFormat(
    internalFormat: Int,
    format: Int,
    type: Int,
    filter: Int
): Boolean {
    // Drain any pre-existing GL errors
    while (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
        // no-op
    }

    val texIds = IntArray(1)
    val fboIds = IntArray(1)
    GLES20.glGenTextures(1, texIds, 0)
    GLES20.glGenFramebuffers(1, fboIds, 0)

    val texture = texIds[0]
    val fbo = fboIds[0]

    var complete = false
    try {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, internalFormat, 4, 4, 0, format, type, null)

        val texErr = GLES20.glGetError()
        if (texErr == GLES20.GL_NO_ERROR) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo)
            GLES20.glFramebufferTexture2D(
                GLES20.GL_FRAMEBUFFER,
                GLES20.GL_COLOR_ATTACHMENT0,
                GLES20.GL_TEXTURE_2D,
                texture,
                0
            )
            val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
            complete = (status == GLES20.GL_FRAMEBUFFER_COMPLETE) &&
                (GLES20.glGetError() == GLES20.GL_NO_ERROR)
        }
    } finally {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glDeleteFramebuffers(1, fboIds, 0)
        GLES20.glDeleteTextures(1, texIds, 0)
        // Clear any error raised during negative probing
        while (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
            // no-op
        }
    }
    return complete
}

class FBO(
    val texture: Int,
    val fbo: Int,
    val width: Int,
    val height: Int
) {
    val texelSizeX: Float = 1.0f / width
    val texelSizeY: Float = 1.0f / height

    fun attach(unit: Int): Int {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        return unit
    }

    fun delete() {
        GLES20.glDeleteFramebuffers(1, intArrayOf(fbo), 0)
        GLES20.glDeleteTextures(1, intArrayOf(texture), 0)
    }
}

class DoubleFBO(
    var read: FBO,
    var write: FBO
) {
    var width: Int = read.width
    var height: Int = read.height
    var texelSizeX: Float = read.texelSizeX
    var texelSizeY: Float = read.texelSizeY

    fun swap() {
        val temp = read
        read = write
        write = temp
    }

    fun delete() {
        read.delete()
        write.delete()
    }
}

fun createFBO(width: Int, height: Int, texFormat: TextureFormat, filter: Int): FBO {
    val w = maxOf(width, 2)
    val h = maxOf(height, 2)

    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    val texIds = IntArray(1)
    GLES20.glGenTextures(1, texIds, 0)
    val texture = texIds[0]

    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filter)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    GLES20.glTexImage2D(
        GLES20.GL_TEXTURE_2D,
        0,
        texFormat.internalFormat,
        w,
        h,
        0,
        texFormat.format,
        texFormat.type,
        null
    )

    val fboIds = IntArray(1)
    GLES20.glGenFramebuffers(1, fboIds, 0)
    val fbo = fboIds[0]

    GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo)
    GLES20.glFramebufferTexture2D(
        GLES20.GL_FRAMEBUFFER,
        GLES20.GL_COLOR_ATTACHMENT0,
        GLES20.GL_TEXTURE_2D,
        texture,
        0
    )
    GLES20.glViewport(0, 0, w, h)
    GLES20.glClearColor(0f, 0f, 0f, 1f)
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

    val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
    if (status != GLES20.GL_FRAMEBUFFER_COMPLETE) {
        Log.e(TAG, "Framebuffer incomplete (${w}x${h}, internal=${texFormat.internalFormat}): status=$status")
    }

    return FBO(texture, fbo, w, h)
}

fun createDoubleFBO(width: Int, height: Int, texFormat: TextureFormat, filter: Int): DoubleFBO {
    val fbo1 = createFBO(width, height, texFormat, filter)
    val fbo2 = createFBO(width, height, texFormat, filter)
    return DoubleFBO(fbo1, fbo2)
}

fun resizeFBO(
    target: FBO,
    width: Int,
    height: Int,
    texFormat: TextureFormat,
    filter: Int,
    copyProgram: GlProgram,
    blit: (FBO?, Boolean) -> Unit
): FBO {
    val newFBO = createFBO(width, height, texFormat, filter)
    copyProgram.bind()
    GLES20.glUniform1i(copyProgram.uniform("uTexture"), target.attach(0))
    blit(newFBO, false)
    target.delete()
    return newFBO
}

fun resizeDoubleFBO(
    target: DoubleFBO,
    width: Int,
    height: Int,
    texFormat: TextureFormat,
    filter: Int,
    copyProgram: GlProgram,
    blit: (FBO?, Boolean) -> Unit
): DoubleFBO {
    if (target.width == width && target.height == height) {
        return target
    }
    target.read = resizeFBO(target.read, width, height, texFormat, filter, copyProgram, blit)
    target.write.delete()
    target.write = createFBO(width, height, texFormat, filter)
    target.width = target.read.width
    target.height = target.read.height
    target.texelSizeX = target.read.texelSizeX
    target.texelSizeY = target.read.texelSizeY
    return target
}

/**
 * Procedurally generates a tileable 64x64 interleaved gradient noise RGB texture
 * used to prevent color banding in bloom, eliminating the need for LDR_LLL1_0.png.
 */
class DitheringTexture(val width: Int = 64, val height: Int = 64) {
    val texture: Int

    init {
        val data = ByteBuffer.allocateDirect(width * height * 3).order(ByteOrder.nativeOrder())
        for (y in 0 until height) {
            for (x in 0 until width) {
                val n = interleavedGradientNoise(x.toFloat(), y.toFloat())
                val byteVal = (n * 255f).toInt().coerceIn(0, 255).toByte()
                data.put(byteVal)
                data.put(byteVal)
                data.put(byteVal)
            }
        }
        data.position(0)

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        texture = texIds[0]

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D,
            0,
            GLES20.GL_RGB,
            width,
            height,
            0,
            GLES20.GL_RGB,
            GLES20.GL_UNSIGNED_BYTE,
            data
        )
    }

    fun attach(unit: Int): Int {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        return unit
    }

    fun delete() {
        GLES20.glDeleteTextures(1, intArrayOf(texture), 0)
    }

    private fun interleavedGradientNoise(x: Float, y: Float): Float {
        val inner = 0.06711056f * x + 0.00583715f * y
        val fracInner = inner - floor(inner)
        val outer = 52.9829189f * fracInner
        return outer - floor(outer)
    }
}
