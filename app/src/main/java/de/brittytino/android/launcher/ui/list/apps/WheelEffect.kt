package de.brittytino.android.launcher.ui.list.apps

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import de.brittytino.android.launcher.ui.scene3d.isReducedMotion
import kotlin.math.abs

/**
 * Makes a list look as if it was wrapped around a wheel:
 * rows turn away from the viewer as they approach the upper or lower edge.
 */
class WheelEffect private constructor(private val list: RecyclerView) :
    RecyclerView.OnScrollListener(),
    View.OnLayoutChangeListener,
    RecyclerView.OnChildAttachStateChangeListener {

    override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = update()

    override fun onLayoutChange(
        v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int
    ) = update()

    override fun onChildViewAttachedToWindow(view: View) = Unit

    override fun onChildViewDetachedFromWindow(view: View) {
        // Rows are recycled, don't leave a transformation behind.
        view.rotationX = 0f
        view.scaleX = 1f
        view.scaleY = 1f
        view.alpha = 1f
    }

    private fun update() {
        val half = list.height / 2f
        if (half <= 0) return
        for (i in 0 until list.childCount) {
            val row = list.getChildAt(i)
            // -1 at the upper edge, 0 in the center, 1 at the lower edge
            val position = ((row.top + row.bottom) / 2f - half) / half
            val turn = turnAt(position)
            row.cameraDistance = CAMERA_DISTANCE * row.resources.displayMetrics.density
            row.rotationX = -turn * MAX_DEGREES
            row.scaleX = 1 - 0.08f * abs(turn)
            row.scaleY = row.scaleX
            row.alpha = 1 - 0.45f * abs(turn)
        }
    }

    companion object {
        private const val MAX_DEGREES = 42f
        private const val CAMERA_DISTANCE = 6000f

        /** Everything between is flat, which keeps most of the list easy to read. */
        private const val FLAT_UNTIL = 0.55f

        /** @return how far a row is turned: 0 in the middle of the list, ±1 at its edges */
        internal fun turnAt(position: Float): Float {
            val distance = abs(position)
            if (distance <= FLAT_UNTIL) return 0f
            val t = ((distance - FLAT_UNTIL) / (1 - FLAT_UNTIL)).coerceAtMost(1f)
            return if (position < 0) -t * t else t * t
        }

        fun attachTo(list: RecyclerView) {
            if (isReducedMotion(list.context) || list.tag is WheelEffect) return
            val effect = WheelEffect(list)
            list.tag = effect
            list.addOnScrollListener(effect)
            list.addOnLayoutChangeListener(effect)
            list.addOnChildAttachStateChangeListener(effect)
        }
    }
}
