package de.brittytino.android.launcher.ui.components

import android.content.Context
import android.util.AttributeSet
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.AbstractComposeView
import de.brittytino.android.launcher.ui.settings.SettingsTheme

/** The [FoxTopBar] for screens which are made of views. */
class FoxHeaderView(context: Context, attrs: AttributeSet?) : AbstractComposeView(context, attrs) {
    var title by mutableStateOf("")
    var onBack by mutableStateOf<(() -> Unit)?>(null)
    var actions by mutableStateOf<@Composable RowScope.() -> Unit>({})

    @Composable
    override fun Content() = SettingsTheme { FoxTopBar(title, onBack, actions = actions) }
}
