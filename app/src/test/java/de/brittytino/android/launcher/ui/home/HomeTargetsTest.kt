package de.brittytino.android.launcher.ui.home

import android.os.Looper
import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class HomeTargetsTest {
    private val clicked = mutableListOf<HomeTarget>()
    private val targets = HomeTargets(View(RuntimeEnvironment.getApplication())) { clicked += it }
        .apply { place(HomeTarget.FOCUS, Rect(0f, 0f, 200f, 200f)) }

    private fun touch(vararg events: Triple<Int, Float, Long>) {
        events.forEach { (action, y, time) ->
            val event = MotionEvent.obtain(1000, 1000 + time, action, 100f, y, 0)
            targets.onTouchEvent(event)
            event.recycle()
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
    }

    @Test
    fun `tap hits the target`() {
        touch(Triple(MotionEvent.ACTION_DOWN, 100f, 0), Triple(MotionEvent.ACTION_UP, 100f, 40))
        assertEquals(listOf(HomeTarget.FOCUS), clicked)
    }

    @Test
    fun `tap next to the target does nothing`() {
        touch(Triple(MotionEvent.ACTION_DOWN, 400f, 0), Triple(MotionEvent.ACTION_UP, 400f, 40))
        assertEquals(emptyList<HomeTarget>(), clicked)
    }

    @Test
    fun `swipe is not a tap, even without a movement in between`() {
        touch(Triple(MotionEvent.ACTION_DOWN, 150f, 0), Triple(MotionEvent.ACTION_UP, 20f, 200))
        assertEquals(emptyList<HomeTarget>(), clicked)
    }
}
