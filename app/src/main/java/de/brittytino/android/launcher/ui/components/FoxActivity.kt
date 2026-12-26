package de.brittytino.android.launcher.ui.components

import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import de.brittytino.android.launcher.ui.UIObjectActivity
import de.brittytino.android.launcher.ui.settings.SettingsTheme

/** A screen which is made with Compose, usually of a [FoxScreen]. */
abstract class FoxActivity : UIObjectActivity() {
    protected fun setScreen(content: @Composable () -> Unit) {
        enableEdgeToEdge()
        setContent { SettingsTheme(content = content) }
    }
}
