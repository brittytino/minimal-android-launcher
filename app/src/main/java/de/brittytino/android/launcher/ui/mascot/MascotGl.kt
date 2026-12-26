package de.brittytino.android.launcher.ui.mascot

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** OpenGL ES 2 context which draws into a [SurfaceTexture]. Must be used from a single thread. */
internal class EglSurface(private val texture: SurfaceTexture) {
    private val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var surface: EGLSurface = EGL14.EGL_NO_SURFACE
    private val config: EGLConfig
    private var width = 0
    private var height = 0

    init {
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1)) { "eglInitialize" }
        try {
            val configs = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            EGL14.eglChooseConfig(
                display,
                intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_NONE
                ), 0, configs, 0, 1, count, 0
            )
            config = checkNotNull(configs[0].takeIf { count[0] > 0 }) { "eglChooseConfig" }
            context = EGL14.eglCreateContext(
                display, config, EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
            )
            check(context != EGL14.EGL_NO_CONTEXT) { "eglCreateContext" }
        } catch (e: RuntimeException) {
            release()
            throw e
        }
    }

    /**
     * Has to be called before drawing. An existing surface would only notice the new size after
     * the next frame, so it is replaced.
     */
    fun prepare(width: Int, height: Int) {
        if (width == this.width && height == this.height) return
        this.width = width
        this.height = height
        destroySurface()
        texture.setDefaultBufferSize(width, height)
        surface = EGL14.eglCreateWindowSurface(
            display, config, texture, intArrayOf(EGL14.EGL_NONE), 0
        )
        check(surface != EGL14.EGL_NO_SURFACE) { "eglCreateWindowSurface" }
        check(EGL14.eglMakeCurrent(display, surface, surface, context)) { "eglMakeCurrent" }
    }

    private fun destroySurface() {
        EGL14.eglMakeCurrent(
            display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT
        )
        if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
        surface = EGL14.EGL_NO_SURFACE
    }

    fun swap(): Boolean = EGL14.eglSwapBuffers(display, surface)

    fun release() {
        destroySurface()
        if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
        // The display is shared with the rest of the process, so it is not terminated.
        EGL14.eglReleaseThread()
    }
}

/** Draws the companion, everything interesting happens in the fragment shader. */
internal class MascotProgram(fragmentShader: String) {
    private val program = GLES20.glCreateProgram()
    private val uniforms = HashMap<String, Int>()

    init {
        val vertex = compile(
            GLES20.GL_VERTEX_SHADER,
            "attribute vec2 aPosition; void main() { gl_Position = vec4(aPosition, 0.0, 1.0); }"
        )
        val fragment = compile(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
        GLES20.glAttachShader(program, vertex)
        GLES20.glAttachShader(program, fragment)
        GLES20.glBindAttribLocation(program, 0, "aPosition")
        GLES20.glLinkProgram(program)
        val status = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { GLES20.glGetProgramInfoLog(program) }
        GLES20.glUseProgram(program)

        // one triangle which covers the whole viewport
        val triangle = ByteBuffer.allocateDirect(6 * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
            .put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f))
        triangle.position(0)
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, triangle)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
    }

    fun draw(width: Int, height: Int, time: Float, pose: MascotPose, rank: Int, light: MascotLight) {
        GLES20.glViewport(0, 0, width, height)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUniform2f(uniform("uResolution"), width.toFloat(), height.toFloat())
        GLES20.glUniform2f(uniform("uLook"), pose.lookX, pose.lookY)
        GLES20.glUniform1f(uniform("uTime"), time)
        GLES20.glUniform1f(uniform("uYaw"), pose.yaw)
        GLES20.glUniform1f(uniform("uLid"), pose.lid)
        GLES20.glUniform1f(uniform("uCalm"), pose.calm)
        GLES20.glUniform1f(uniform("uSleep"), pose.sleep)
        GLES20.glUniform1f(uniform("uWave"), pose.wave)
        GLES20.glUniform1f(uniform("uHop"), pose.hop)
        GLES20.glUniform1f(uniform("uBreath"), pose.breath)
        GLES20.glUniform1f(uniform("uJoy"), pose.joy)
        GLES20.glUniform1f(uniform("uRank"), rank.toFloat())
        GLES20.glUniform3f(uniform("uLight"), light.sunRed, light.sunGreen, light.sunBlue)
        GLES20.glUniform3f(uniform("uSky"), light.skyRed, light.skyGreen, light.skyBlue)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)
    }

    private fun uniform(name: String): Int =
        uniforms.getOrPut(name) { GLES20.glGetUniformLocation(program, name) }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { GLES20.glGetShaderInfoLog(shader) }
        return shader
    }
}

/** Colors of the sun (or moon) and the sky which light the companion. */
data class MascotLight(
    val sunRed: Float = 1f, val sunGreen: Float = 0.93f, val sunBlue: Float = 0.82f,
    val skyRed: Float = 0.62f, val skyGreen: Float = 0.78f, val skyBlue: Float = 1f
)
