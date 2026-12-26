package de.brittytino.android.launcher.ui.components

import android.app.Activity
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.Lifecycle
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.findViewTreeLifecycleOwner
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.ui.settings.SettingsTheme
import de.brittytino.android.launcher.ui.settings.TactileButton

/**
 * Every dialog of the launcher looks like this: the fox asks, there is one obvious answer and a
 * quiet way out.
 *
 * @param confirm text of the button, null if the [content] contains the answers
 */
@Composable
fun FoxDialog(
    title: String,
    onDismiss: () -> Unit,
    text: String? = null,
    fox: Boolean = true,
    @DrawableRes pose: Int = R.drawable.mascot_idle,
    confirm: String? = stringResource(android.R.string.ok),
    onConfirm: () -> Unit = {},
    confirmEnabled: Boolean = true,
    danger: Boolean = false,
    dismiss: String? = stringResource(android.R.string.cancel),
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        val colors = MaterialTheme.colorScheme
        Column(
            Modifier
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .background(colors.surfaceContainerHigh, RoundedCornerShape(32.dp))
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Everything but the buttons is scrolled, there isn't much space in landscape
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (fox) {
                    Image(painterResource(pose), null, Modifier.size(84.dp).scale(1.25f))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
                if (text != null) {
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                content?.invoke(this)
            }
            if (confirm != null) {
                TactileButton(
                    onConfirm,
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    enabled = confirmEnabled,
                    color = if (danger) colors.error else colors.primary,
                    contentColor = if (danger) colors.onError else colors.onPrimary
                ) { Text(confirm, maxLines = 2, textAlign = TextAlign.Center) }
            }
            if (dismiss != null) QuietButton(dismiss, onClick = onDismiss)
        }
    }
}

/** For everything which is not the obvious answer. */
@Composable
fun QuietButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    TextButton(onClick, modifier.heightIn(min = 48.dp)) {
        Text(text, color = color, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Shows a [FoxDialog] on top of a screen which isn't made with Compose.
 *
 * @param content has to call the function it is given when the dialog is closed
 */
fun showFoxDialog(context: Context, content: @Composable (close: () -> Unit) -> Unit): Boolean {
    val activity = context.findActivity() ?: return false
    if (activity.isFinishing || activity.isDestroyed) return false
    val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return false

    val host = ComposeView(activity)
    // A plain Activity, which is needed for some widgets, can't host Compose on its own.
    val owner = if (activity.window.decorView.findViewTreeLifecycleOwner() == null) DialogOwner() else null
    owner?.let {
        host.setViewTreeLifecycleOwner(it)
        host.setViewTreeSavedStateRegistryOwner(it)
        it.lifecycle.currentState = Lifecycle.State.RESUMED
    }
    host.setContent {
        SettingsTheme {
            content {
                root.post {
                    root.removeView(host)
                    owner?.lifecycle?.currentState = Lifecycle.State.DESTROYED
                }
            }
        }
    }
    root.addView(host, ViewGroup.LayoutParams(0, 0))
    return true
}

private class DialogOwner : SavedStateRegistryOwner {
    private val controller = SavedStateRegistryController.create(this)
    override val lifecycle = LifecycleRegistry(this)
    override val savedStateRegistry get() = controller.savedStateRegistry

    init {
        controller.performRestore(null)
    }
}
