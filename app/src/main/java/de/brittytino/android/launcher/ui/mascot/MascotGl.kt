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

/**
 * OpenGL ES 2 context which draws into a [SurfaceTexture]. Must be used from a single thread.
 *
 * There is one surface for the whole life of the texture, and the size of its buffers is up to the
 * TextureView. It sets the size whenever it likes, and stops showing anything if the surface is
 * replaced.
 */
internal class EglSurface(texture: SurfaceTexture) {
    private val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var surface: EGLSurface = EGL14.EGL_NO_SURFACE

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
            val config = checkNotNull(configs[0].takeIf { count[0] > 0 }) { "eglChooseConfig" }
            context = EGL14.eglCreateContext(
                display, config, EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
            )
            check(context != EGL14.EGL_NO_CONTEXT) { "eglCreateContext" }
            surface = EGL14.eglCreateWindowSurface(
                display, config, texture, intArrayOf(EGL14.EGL_NONE), 0
            )
            check(surface != EGL14.EGL_NO_SURFACE) { "eglCreateWindowSurface" }
            check(EGL14.eglMakeCurrent(display, surface, surface, context)) { "eglMakeCurrent" }
        } catch (e: RuntimeException) {
            release()
            throw e
        }
    }

    /** The size of the buffer which is drawn next. */
    val width: Int get() = query(EGL14.EGL_WIDTH)
    val height: Int get() = query(EGL14.EGL_HEIGHT)

    private fun query(attribute: Int): Int {
        val value = IntArray(1)
        EGL14.eglQuerySurface(display, surface, attribute, value, 0)
        return value[0].coerceAtLeast(1)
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

/**
 * Draws the companion, everything interesting happens in the fragment shader.
 *
 * It is expensive, so it renders into an image which may be smaller than the view.
 */
internal class MascotProgram(fragmentShader: String) {
    private val companion = Program(fragmentShader)
    private val enlarge = Program(
        """
        precision mediump float;
        uniform sampler2D uImage;
        uniform vec2 uResolution;
        void main() { gl_FragColor = texture2D(uImage, gl_FragCoord.xy / uResolution); }
        """.trimIndent()
    )
    private val image = IntArray(1)
    private val framebuffer = IntArray(1)
    private var imageWidth = 0
    private var imageHeight = 0

    init {
        // one triangle which covers the whole viewport
        val triangle = ByteBuffer.allocateDirect(6 * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
            .put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f))
        triangle.position(0)
        // Has to be copied to the GPU. OpenGL doesn't keep the buffer from being garbage collected,
        // and nothing is visible afterwards.
        val vertices = IntArray(1)
        GLES20.glGenBuffers(1, vertices, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vertices[0])
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER, 6 * Float.SIZE_BYTES, triangle, GLES20.GL_STATIC_DRAW
        )
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glClearColor(0f, 0f, 0f, 0f)

        GLES20.glGenTextures(1, image, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, image[0])
        for ((name, value) in listOf(
            GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR,
            GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR,
            // required for sizes which are not a power of two
            GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE,
            GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE
        )) GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, name, value)
        GLES20.glGenFramebuffers(1, framebuffer, 0)
    }

    /** @param width size of the image, which is enlarged to the size of the surface */
    fun draw(
        width: Int, height: Int, surface: EglSurface,
        time: Float, pose: MascotPose, rank: Int, light: MascotLight
    ) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, framebuffer[0])
        resizeImage(width, height)
        companion.use(width, height)
        with(companion) {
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
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)

        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        enlarge.use(surface.width, surface.height)
        GLES20.glUniform1i(enlarge.uniform("uImage"), 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)
    }

    private fun resizeImage(width: Int, height: Int) {
        if (width == imageWidth && height == imageHeight) return
        imageWidth = width
        imageHeight = height
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, width, height, 0,
            GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null
        )
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, image[0], 0
        )
        check(
            GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) == GLES20.GL_FRAMEBUFFER_COMPLETE
        ) { "glCheckFramebufferStatus" }
    }
}

/** A fragment shader which is applied to the whole viewport. */
private class Program(fragmentShader: String) {
    private val id = GLES20.glCreateProgram()
    private val uniforms = HashMap<String, Int>()

    init {
        val vertex = compile(
            GLES20.GL_VERTEX_SHADER,
            "attribute vec2 aPosition; void main() { gl_Position = vec4(aPosition, 0.0, 1.0); }"
        )
        GLES20.glAttachShader(id, vertex)
        GLES20.glAttachShader(id, compile(GLES20.GL_FRAGMENT_SHADER, fragmentShader))
        GLES20.glBindAttribLocation(id, 0, "aPosition")
        GLES20.glLinkProgram(id)
        val status = IntArray(1)
        GLES20.glGetProgramiv(id, GLES20.GL_LINK_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { GLES20.glGetProgramInfoLog(id) }
    }

    fun use(width: Int, height: Int) {
        GLES20.glUseProgram(id)
        GLES20.glViewport(0, 0, width, height)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUniform2f(uniform("uResolution"), width.toFloat(), height.toFloat())
    }

    fun uniform(name: String): Int =
        uniforms.getOrPut(name) { GLES20.glGetUniformLocation(id, name) }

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
