package de.brittytino.android.launcher.ui.mascot

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.random.Random

enum class MascotMood {
    /** Looks around and waves when it wakes up. */
    IDLE,

    /** Sits with closed eyes, during a focus session. */
    CALM,

    /** Sits and breathes slowly, to breathe along with. */
    BREATHING,

    /** Can't stand still, something was achieved. */
    HAPPY,

    /** Curled up. */
    ASLEEP
}

/** What the companion looks like at one moment. See mascot_fragment.glsl for the units. */
class MascotPose {
    var lookX = 0f
    var lookY = 0f
    var yaw = RESTING_YAW
    var lid = 0f
    var calm = 0f
    var sleep = 0f
    var wave = 0f
    var hop = 0f
    var breath = 0f
    var joy = 0f

    companion object {
        /** Standing slightly turned is much more alive than looking straight ahead. */
        const val RESTING_YAW = -0.22f
    }
}

/**
 * Moves the [pose] of the companion towards its [mood].
 *
 * Doesn't know anything about rendering. Not thread safe, belongs to the render thread.
 */
class MascotAnimator(private val random: Random = Random.Default) {
    val pose = MascotPose()
    var mood = MascotMood.IDLE
    var tiltX = 0f
    var tiltY = 0f

    var time = 0f
        private set

    private var wokenAt = 0f
    private var glanceX = 0f
    private var glanceY = 0f
    private var nextGlance = 1.8f
    private var nextBlink = 1.2f
    private var blinkStart = Float.NEGATIVE_INFINITY
    private var hopVelocity = 0f
    private var nextHop = 0f
    private var spin = 0f
    private var breathPhase = 0f

    /** Whether it reached the position in which it sleeps or sits. */
    val isResting get() = with(pose) { lid == 1f && hop == 0f && (sleep == 1f || calm == 1f) }

    /** The companion greets the user again. */
    fun wake() {
        wokenAt = time
        nextGlance = time + 1.8f
        nextHop = time + 0.5f
    }

    fun poke() {
        if (pose.hop == 0f) hopVelocity = HOP_SPEED
        blinkStart = time
    }

    fun turn(radians: Float) {
        spin = (spin + radians).coerceIn(-MAX_SPIN, MAX_SPIN)
    }

    fun update(delta: Float) {
        time += delta
        val awakeFor = time - wokenAt
        val awake = mood == MascotMood.IDLE || mood == MascotMood.HAPPY
        val sitting = mood == MascotMood.CALM || mood == MascotMood.BREATHING

        with(pose) {
            sleep = approach(sleep, if (mood == MascotMood.ASLEEP) 1f else 0f, 2.6f, delta)
            calm = approach(calm, if (sitting) 1f else 0f, 3.5f, delta)
            joy = approach(joy, if (mood == MascotMood.HAPPY) 1f else 0.25f, 4f, delta)

            val waving = awake && awakeFor in WAVE_START..WAVE_END
            wave = approach(wave, if (waving) 1f else 0f, 7f, delta)

            // --- eyes
            if (time >= nextBlink) {
                blinkStart = time
                // sometimes twice in a row
                nextBlink = time + if (random.nextFloat() < 0.2f) 0.35f else 2f + random.nextFloat() * 3.5f
            }
            val blink = (1 - abs((time - blinkStart) / BLINK_SECONDS * 2 - 1)).coerceAtLeast(0f)
            val restingLid = if (awake) 0f else 1f
            lid = maxOf(approach(minOf(lid, 1f), restingLid, if (awake) 9f else 3f, delta), blink)

            // --- head
            if (time >= nextGlance) {
                nextGlance = time + 1.6f + random.nextFloat() * 2.6f
                val lookAtUser = random.nextFloat() < 0.45f
                glanceX = if (lookAtUser) 0f else random.nextFloat() * 1.7f - 0.85f
                glanceY = if (lookAtUser) 0f else random.nextFloat() * 0.8f - 0.4f
            }
            val attention = if (awake) 1f else 0f
            lookX = approach(lookX, ((if (waving) 0f else glanceX) - tiltX * 1.4f).coerceIn(-1f, 1f) * attention, 5f, delta)
            lookY = approach(lookY, ((if (waving) 0f else glanceY) + tiltY * 0.8f).coerceIn(-1f, 1f) * attention, 5f, delta)

            // --- body
            spin = approach(spin, 0f, 1.3f, delta)
            yaw = (if (sitting) 0.06f else MascotPose.RESTING_YAW) + spin - tiltX * 0.5f
            breathPhase += delta / when (mood) {
                MascotMood.BREATHING -> BREATH_SECONDS
                MascotMood.ASLEEP -> 5f
                MascotMood.CALM -> 6f
                else -> 3f
            }
            breath = -cos(breathPhase * 2 * PI.toFloat()) *
                    if (mood == MascotMood.BREATHING) 2.2f else 1f

            if (mood == MascotMood.HAPPY && hop == 0f && time >= nextHop) {
                hopVelocity = HOP_SPEED
                nextHop = time + 1.1f + random.nextFloat() * 1.6f
            }
            if (hop > 0f || hopVelocity > 0f) {
                hop += hopVelocity * delta
                hopVelocity -= GRAVITY * delta
                if (hop <= 0f) {
                    hop = 0f
                    hopVelocity = 0f
                }
            }
        }
    }

    /** Applies the mood immediately, for still images. */
    fun settle() {
        with(pose) {
            sleep = if (mood == MascotMood.ASLEEP) 1f else 0f
            calm = if (mood == MascotMood.CALM || mood == MascotMood.BREATHING) 1f else 0f
            lid = if (mood == MascotMood.IDLE || mood == MascotMood.HAPPY) 0f else 1f
            joy = if (mood == MascotMood.HAPPY) 1f else 0.25f
            yaw = if (calm > 0) 0.06f else MascotPose.RESTING_YAW
            lookX = if (lid == 0f) 0.25f else 0f
            lookY = 0f
            wave = 0f
            hop = 0f
            breath = 0f
        }
    }

    companion object {
        private const val WAVE_START = 0.5f
        private const val WAVE_END = 2.1f
        private const val BLINK_SECONDS = 0.18f
        private const val HOP_SPEED = 1.55f
        private const val GRAVITY = 6.5f
        private const val MAX_SPIN = 2.4f

        /** Four seconds in, four seconds out. */
        const val BREATH_SECONDS = 8f

        /** Exponential smoothing, independent of the frame rate. */
        private fun approach(from: Float, to: Float, speed: Float, delta: Float): Float {
            val next = to + (from - to) * exp(-speed * delta)
            return if (abs(next - to) < 0.0005f) to else next
        }
    }
}
