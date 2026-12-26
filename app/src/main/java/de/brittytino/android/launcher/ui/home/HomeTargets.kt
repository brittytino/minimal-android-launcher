package de.brittytino.android.launcher.ui.home

import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

enum class HomeTarget { COMPANION, FOCUS }

/**
 * Taps on the elements of [HomeScene].
 *
 * The home screen belongs to the gestures: a swipe has to work no matter where it starts. Elements
 * which handle touch events themselves would swallow swipes, so the scene only reports where its
 * elements are and the activity checks whether a tap hit one of them.
 */
class HomeTargets(private val view: View, private val onClick: (HomeTarget) -> Unit) {
    private val bounds = HashMap<HomeTarget, Rect>()

    /** The element which is currently touched. */
    var pressed: HomeTarget? by mutableStateOf(null)
        private set

    private val touchSlop = ViewConfiguration.get(view.context).scaledTouchSlop
    private var down = Offset.Zero

    private val detector = GestureDetector(
        view.context,
        object : GestureDetector.SimpleOnGestureListener() {
            // A double click may be bound to an action, so wait whether there is a second tap.
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                click(targetAt(e) ?: return false)
                return true
            }
        }
    )

    fun place(target: HomeTarget, rect: Rect) {
        bounds[target] = rect
    }

    fun remove(target: HomeTarget) {
        bounds.remove(target)
    }

    fun click(target: HomeTarget) = onClick(target)

    fun onTouchEvent(event: MotionEvent) {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) down = Offset(event.x, event.y)
        if (event.actionMasked == MotionEvent.ACTION_UP &&
            (Offset(event.x, event.y) - down).getDistance() > touchSlop
        ) {
            // When the device is busy a swipe may arrive without any movement between down and up,
            // which the detector mistakes for a tap.
            val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
            detector.onTouchEvent(cancel)
            cancel.recycle()
        } else {
            detector.onTouchEvent(event)
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> pressed = targetAt(event)
            MotionEvent.ACTION_MOVE -> if (pressed != null && targetAt(event) != pressed) pressed = null
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> pressed = null
        }
    }

    private fun targetAt(event: MotionEvent): HomeTarget? {
        val origin = IntArray(2).also(view::getLocationInWindow)
        val position = Offset(event.x - origin[0], event.y - origin[1])
        return bounds.entries.firstOrNull { position in it.value }?.key
    }
}
