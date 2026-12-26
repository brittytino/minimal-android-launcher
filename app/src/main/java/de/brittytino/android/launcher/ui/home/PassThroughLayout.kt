package de.brittytino.android.launcher.ui.home

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.FrameLayout

/**
 * Shows its children but lets all touch events pass, so gestures work everywhere on the home screen.
 * See [HomeTargets] for taps.
 */
class PassThroughLayout(context: Context, attrs: AttributeSet?) : FrameLayout(context, attrs) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean = false
}
