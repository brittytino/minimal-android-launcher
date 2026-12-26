package de.brittytino.android.launcher.ui.mascot

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.withStyledAttributes
import androidx.core.view.isVisible
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.databinding.ViewFoxHintBinding

/**
 * The companion explains a screen. For everything which is made of views, see [FoxHint] for Compose.
 *
 * It is a picture, a list which is scrolled shouldn't have to share the GPU with a 3D scene.
 */
class FoxHintView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private val binding = ViewFoxHintBinding.inflate(LayoutInflater.from(context), this)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        clipChildren = false
        isVisible = isVisible && resources.getBoolean(R.bool.fox_hint_visible)
        context.withStyledAttributes(attrs, R.styleable.FoxHintView) {
            binding.foxHintText.text = getText(R.styleable.FoxHintView_foxText)
            binding.foxHintImage.setImageResource(
                getResourceId(R.styleable.FoxHintView_foxPose, R.drawable.mascot_idle)
            )
        }
    }

    fun say(@StringRes text: Int, @DrawableRes pose: Int = R.drawable.mascot_idle) {
        val newText = context.getString(text)
        if (newText == binding.foxHintText.text.toString()) return
        binding.foxHintText.text = newText
        binding.foxHintImage.setImageResource(pose)
        if (isAttachedToWindow) hop()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        hop()
    }

    /** Doesn't move if animations are turned off in the system settings. */
    private fun hop() {
        binding.foxHintImage.apply {
            animate().cancel()
            translationY = 14 * resources.displayMetrics.density
            animate().translationY(0f).setDuration(420)
                .setInterpolator(OvershootInterpolator(3f)).start()
        }
    }
}
