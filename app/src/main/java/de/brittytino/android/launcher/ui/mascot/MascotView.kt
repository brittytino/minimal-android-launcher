package de.brittytino.android.launcher.ui.mascot

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.util.Log
import android.view.TextureView
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.preferences.theme.SceneMotion
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

/** Everything the render thread has to know about what is going on. */
internal data class MascotState(
    val mood: MascotMood = MascotMood.IDLE,
    val rank: Int = 0,
    val light: MascotLight = MascotLight(),
    val motion: SceneMotion = SceneMotion.SETTLE,
    /** Whether an idle companion falls asleep, which ends the animation. */
    val mayFallAsleep: Boolean = true
)

/**
 * Renders the companion on its own thread.
 *
 * Frames are only produced while the view is [resume]d and something is moving. A phone which lies
 * around with the home screen open doesn't need any power for it: the companion falls asleep.
 */
@SuppressLint("ViewConstructor")
internal class MascotView(
    context: Context,
    /** Whether there is a picture, called on the main thread. */
    private val onRenderedChanged: (Boolean) -> Unit
) : TextureView(context), TextureView.SurfaceTextureListener {
    private val lock = Object()
    private var state = MascotState()
    private var resumed = false
    private var thread: RenderThread? = null
    private val tilt = TiltSensor(context) { x, y -> thread?.setTilt(x, y) }

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun setState(newState: MascotState) = synchronized(lock) {
        if (state != newState) {
            state = newState
            thread?.wake(greet = false)
        }
    }

    fun resume() {
        synchronized(lock) {
            if (resumed) return
            resumed = true
            thread?.wake(greet = true)
        }
        if (state.motion != SceneMotion.OFF) tilt.start()
        // The surface is destroyed with the window's, and only created again when it is drawn.
        // Compose doesn't know about that and would keep its recording of this view.
        invalidate()
    }

    fun pause() {
        synchronized(lock) { resumed = false }
        tilt.stop()
    }

    fun poke() {
        thread?.post { it.poke() }
    }

    fun turn(radians: Float) {
        thread?.post { it.turn(radians) }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        thread = RenderThread(surface, width, height).also { it.start() }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        thread?.resize(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        // The thread releases the surface once it is done with it.
        thread?.finish()
        thread = null
        onRenderedChanged(false)
        return false
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pause()
    }

    private inner class RenderThread(
        private val texture: SurfaceTexture,
        private var viewWidth: Int,
        private var viewHeight: Int
    ) : Thread("companion") {
        private val animator = MascotAnimator()
        private val input = AtomicReference<List<(MascotAnimator) -> Unit>>(emptyList())

        // guarded by lock
        private var finished = false
        private var greet = true
        private var dirty = true

        /** Whether the size of the last frame is outdated. */
        private var resized = false

        /** Seconds since something happened. */
        private var idleFor = 0f

        /** The shader is expensive, slow devices render fewer pixels. */
        private var quality = INITIAL_QUALITY
        private var averageSeconds = FRAME_SECONDS

        /** Even the lowest quality is too much for this device, so it only gets still images. */
        private var tooSlow = false

        @Volatile private var tiltX = 0f
        @Volatile private var tiltY = 0f

        fun setTilt(x: Float, y: Float) {
            tiltX = x
            tiltY = y
        }

        fun wake(greet: Boolean) = synchronized(lock) {
            dirty = true
            this.greet = this.greet || greet
            lock.notifyAll()
        }

        fun post(action: (MascotAnimator) -> Unit) {
            input.updateCompat { it + action }
            wake(greet = false)
        }

        fun resize(width: Int, height: Int) = synchronized(lock) {
            viewWidth = width
            viewHeight = height
            dirty = true
            resized = true
            lock.notifyAll()
        }

        fun finish() = synchronized(lock) {
            finished = true
            lock.notifyAll()
        }

        override fun run() {
            var egl: EglSurface? = null
            try {
                val source = resources.openRawResource(R.raw.mascot_fragment)
                    .bufferedReader().use { it.readText() }
                egl = EglSurface(texture)
                // there has to be a surface before anything can be compiled
                bufferSize().let { (width, height) -> egl.prepare(width, height) }
                renderFrames(egl, MascotProgram(source))
            } catch (_: InterruptedException) {
            } catch (e: RuntimeException) {
                // There is a still image below this view.
                Log.w("MascotView", "Unable to render the companion", e)
            } finally {
                egl?.release()
                // The view uses the texture until it is destroyed, even if rendering failed.
                synchronized(lock) { while (!finished) lock.wait() }
                texture.release()
            }
        }

        private fun renderFrames(egl: EglSurface, program: MascotProgram) {
            var last = System.nanoTime()
            var first = true
            while (true) {
                val current: MascotState
                var paused = false
                synchronized(lock) {
                    while (!finished && !(resumed && dirty)) {
                        paused = true
                        lock.wait()
                    }
                    if (finished) return
                    current = this@MascotView.state
                    resized = false
                    if (greet) {
                        greet = false
                        idleFor = 0f
                        animator.wake()
                    }
                }
                val start = System.nanoTime()
                val delta = if (paused || first) FRAME_SECONDS else (start - last) / 1e9f
                last = start

                val still = animate(current, delta)
                val (width, height) = bufferSize()
                egl.prepare(width, height)
                program.draw(
                    width, height, animator.time, animator.pose, current.rank, current.light
                )
                if (!egl.swap()) return
                if (first) {
                    first = false
                    this@MascotView.post { if (thread === this) onRenderedChanged(true) }
                } else if (!paused) {
                    adjustQuality(delta)
                }

                synchronized(lock) {
                    // Something may have happened while the frame was drawn.
                    if (still && this@MascotView.state == current && input.get().isEmpty() && !greet && !resized) dirty = false
                }
                val remaining = FRAME_SECONDS - (System.nanoTime() - start) / 1e9f
                if (remaining > 0.001f) sleep((remaining * 1000).toLong())
            }
        }

        /** @return whether nothing is going to move anymore */
        private fun animate(state: MascotState, delta: Float): Boolean {
            if (state.motion == SceneMotion.OFF || tooSlow) {
                input.set(emptyList())
                animator.mood = state.mood
                animator.settle()
                return true
            }
            val actions = input.getAndSet(emptyList())
            if (actions.isNotEmpty()) idleFor = 0f
            // real time, so slow devices come to rest just as early
            idleFor += delta

            val settles = state.motion == SceneMotion.SETTLE && state.mayFallAsleep
            val tired = settles && idleFor > SLEEP_AFTER
            animator.mood = if (tired && state.mood != MascotMood.CALM) MascotMood.ASLEEP else state.mood
            animator.tiltX = tiltX
            animator.tiltY = tiltY
            actions.forEach { it(animator) }
            animator.update(delta.coerceAtMost(0.1f))
            return settles && idleFor > REST_AFTER && animator.isResting
        }

        private fun bufferSize(): Pair<Int, Int> {
            val (width, height) = synchronized(lock) { viewWidth to viewHeight }
            val scale = minOf(1f, MAX_PIXELS / maxOf(width, height, 1).toFloat()) * quality
            return (width * scale).roundToInt().coerceAtLeast(1) to
                    (height * scale).roundToInt().coerceAtLeast(1)
        }

        private fun adjustQuality(seconds: Float) {
            averageSeconds += (seconds - averageSeconds) * 0.12f
            if (averageSeconds > FRAME_SECONDS * 1.35f && quality > MIN_QUALITY) {
                quality = (quality * 0.85f).coerceAtLeast(MIN_QUALITY)
                averageSeconds = FRAME_SECONDS
            } else if (averageSeconds > UNBEARABLE_SECONDS) {
                tooSlow = true
                quality = INITIAL_QUALITY
            }
        }
    }

    private companion object {
        /** 30 frames per second are smooth enough for a small fox. */
        const val FRAME_SECONDS = 1 / 30f
        const val UNBEARABLE_SECONDS = 1 / 8f
        const val MAX_PIXELS = 720f
        const val INITIAL_QUALITY = 0.85f
        const val MIN_QUALITY = 0.42f

        const val SLEEP_AFTER = 14f

        /** The companion needs a moment to curl up. */
        const val REST_AFTER = 18f
    }
}

/** [AtomicReference.getAndUpdate] requires API level 24. */
private inline fun <T> AtomicReference<T>.updateCompat(update: (T) -> T) {
    while (true) {
        val current = get()
        if (compareAndSet(current, update(current))) return
    }
}
