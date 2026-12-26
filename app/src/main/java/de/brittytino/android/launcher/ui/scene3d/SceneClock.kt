package de.brittytino.android.launcher.ui.scene3d

import android.animation.ValueAnimator
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.theme.SceneMotion

/**
 * Drives the animation of a scene.
 *
 * Read the properties while drawing, not while composing: that way a new frame only causes a redraw.
 */
@Stable
class SceneClock(initialTime: Float = 0f) {
    /** Animation time in seconds. Runs slower while the scene comes to rest. */
    var time by mutableFloatStateOf(initialTime)
        internal set

    /** How far the device is tilted, both axes are in -1..1. */
    var tilt by mutableStateOf(Offset.Zero)
        internal set
}

/** Whether the user or the system asked for less movement or less power consumption. */
fun isReducedMotion(context: Context): Boolean {
    val powerSave = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
        ?.isPowerSaveMode == true
    val animationsDisabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        !ValueAnimator.areAnimatorsEnabled()
    } else {
        Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        ) == 0f
    }
    return powerSave || animationsDisabled
}

/**
 * @param motion whether the scene moves at all, and whether it comes to rest after a while
 * @param wakeKey a new value wakes up a scene which came to rest
 */
@Composable
fun rememberSceneClock(
    motion: SceneMotion = LauncherPreferences.scene().motion(),
    wakeKey: Any? = null
): SceneClock {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Starting a few seconds in, the crystal shows its better side.
    val clock = remember { SceneClock(initialTime = 2f) }

    LaunchedEffect(motion, wakeKey, lifecycle) {
        if (motion == SceneMotion.OFF) return@LaunchedEffect
        // No frames are produced and no sensor is active unless the scene is visible.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (isReducedMotion(context)) return@repeatOnLifecycle
            val tiltSensor = TiltSensor(context)
            tiltSensor.start()
            try {
                runFrames(clock, tiltSensor, settle = motion == SceneMotion.SETTLE)
            } finally {
                tiltSensor.stop()
            }
        }
    }
    return clock
}

private suspend fun runFrames(clock: SceneClock, tiltSensor: TiltSensor, settle: Boolean) {
    var elapsed = 0f
    var last = withFrameNanos { it }
    while (true) {
        val now = withFrameNanos { it }
        val delta = (now - last) / 1e9f
        // Slow movements look just as smooth at half the refresh rate and need half the energy.
        if (delta < MIN_FRAME_SECONDS) continue
        last = now
        elapsed += delta

        val speed = if (settle) 1 - (elapsed - SETTLE_AFTER) / SETTLE_DURATION else 1f
        if (speed <= 0f) return
        // the cap prevents a jump after a dropped frame
        clock.time += delta.coerceAtMost(0.1f) * speed.coerceAtMost(1f)
        clock.tilt += (tiltSensor.tilt - clock.tilt) * 0.12f
    }
}

private const val MIN_FRAME_SECONDS = 1 / 40f
private const val SETTLE_AFTER = 10f
private const val SETTLE_DURATION = 4f

/** Reports the tilt relative to the position in which the device was held when the scene appeared. */
private class TiltSensor(context: Context) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val sensor = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var origin: Offset? = null

    var tilt = Offset.Zero
        private set

    fun start() {
        sensor?.let { manager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stop() {
        manager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val current = Offset(event.values[0], event.values[1]) / SensorManager.GRAVITY_EARTH
        val base = origin ?: current.also { origin = it }
        val difference = current - base
        tilt = Offset(difference.x.coerceIn(-1f, 1f), difference.y.coerceIn(-1f, 1f))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
