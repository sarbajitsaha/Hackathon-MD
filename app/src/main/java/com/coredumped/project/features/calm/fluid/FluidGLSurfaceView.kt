package com.coredumped.project.features.calm.fluid

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.util.Log
import android.view.MotionEvent
import com.coredumped.project.common.utils.SoundEffects
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay

private const val TAG = "FluidGLSurfaceView"
private const val EGL_CONTEXT_CLIENT_VERSION = 0x3098
private const val TUTORIAL_POINTER_ID = -99

@SuppressLint("ViewConstructor")
class FluidGLSurfaceView(
    context: Context,
    onSurfaceReady: () -> Unit = {},
    var onUserTouch: (() -> Unit)? = null,
    onUnsupported: () -> Unit = {}
) : GLSurfaceView(context) {

    private val fluidRenderer = FluidRenderer(context, onSurfaceReady, onUnsupported)

    init {
        // Must be set before the config chooser so EGL picks an ES2-renderable config; without it
        // strict drivers may hand back an ES1-only config and context creation fails.
        setEGLContextClientVersion(2)
        setEGLContextFactory(Es3FallbackContextFactory())
        // 8-bit RGBA, 0 depth, 0 stencil — avoids unnecessary offscreen buffers on budget phones
        setEGLConfigChooser(8, 8, 8, 8, 0, 0)
        preserveEGLContextOnPause = true
        setRenderer(fluidRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun tutorialDown(x: Float, y: Float) {
        fluidRenderer.onPointerDown(TUTORIAL_POINTER_ID, x, y)
    }

    fun tutorialMove(x: Float, y: Float) {
        fluidRenderer.onPointerMove(TUTORIAL_POINTER_ID, x, y)
    }

    fun tutorialUp() {
        fluidRenderer.onPointerUp(TUTORIAL_POINTER_ID)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                onUserTouch?.invoke()
                SoundEffects.playPop(context)
                val index = event.actionIndex
                val pointerId = event.getPointerId(index)
                fluidRenderer.onPointerDown(pointerId, event.getX(index), event.getY(index))
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pointerId = event.getPointerId(i)
                    fluidRenderer.onPointerMove(pointerId, event.getX(i), event.getY(i))
                }
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val index = event.actionIndex
                val pointerId = event.getPointerId(index)
                fluidRenderer.onPointerUp(pointerId)
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                for (i in 0 until event.pointerCount) {
                    fluidRenderer.onPointerUp(event.getPointerId(i))
                }
            }
        }
        return true
    }

    /**
     * Attempts to create an OpenGL ES 3.0 context and cleanly falls back to ES 2.0
     * on older GPU drivers that do not support ES 3.0.
     */
    private class Es3FallbackContextFactory : EGLContextFactory {
        override fun createContext(
            egl: EGL10,
            display: EGLDisplay,
            eglConfig: EGLConfig
        ): EGLContext {
            val es3Attribs = intArrayOf(EGL_CONTEXT_CLIENT_VERSION, 3, EGL10.EGL_NONE)
            var context = egl.eglCreateContext(display, eglConfig, EGL10.EGL_NO_CONTEXT, es3Attribs)
            if (context == null || context == EGL10.EGL_NO_CONTEXT) {
                Log.w(TAG, "OpenGL ES 3.0 context creation failed; falling back to ES 2.0")
                val es2Attribs = intArrayOf(EGL_CONTEXT_CLIENT_VERSION, 2, EGL10.EGL_NONE)
                context = egl.eglCreateContext(display, eglConfig, EGL10.EGL_NO_CONTEXT, es2Attribs)
            }
            return context
        }

        override fun destroyContext(
            egl: EGL10,
            display: EGLDisplay,
            context: EGLContext
        ) {
            if (!egl.eglDestroyContext(display, context)) {
                Log.e(TAG, "eglDestroyContext failed: ${egl.eglGetError()}")
            }
        }
    }
}
