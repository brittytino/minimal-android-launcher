package de.brittytino.android.launcher.ui

import android.content.pm.LauncherApps
import android.content.pm.LauncherApps.PinItemRequest
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.actions.Action
import de.brittytino.android.launcher.actions.Gesture
import de.brittytino.android.launcher.actions.ShortcutAction
import de.brittytino.android.launcher.apps.DetailedPinnedShortcutInfo
import de.brittytino.android.launcher.apps.PinnedShortcutInfo
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.components.AppIcon
import de.brittytino.android.launcher.ui.components.FoxActivity
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxRow
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.QuietButton
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.settings.GESTURE_GROUPS
import de.brittytino.android.launcher.ui.settings.TactileButton

/** An app wants to add a shortcut. Nothing is stored before the user agrees. */
class PinShortcutActivity : FoxActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            finish()
            return
        }
        val request = (getSystemService(LAUNCHER_APPS_SERVICE) as LauncherApps).getPinItemRequest(intent)
        val shortcut = request?.takeIf { it.requestType == PinItemRequest.REQUEST_TYPE_SHORTCUT }?.shortcutInfo
        if (shortcut == null) {
            Log.w("Launcher", "unsupported request")
            finish()
            return
        }
        val info = DetailedPinnedShortcutInfo(this, shortcut)
        setScreen {
            PinShortcutScreen(info, shortcut.shortLabel?.toString() ?: "?", ::finish) { gesture, visible ->
                add(request, PinnedShortcutInfo(shortcut), gesture, visible)
                finish()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun add(request: PinItemRequest, shortcut: PinnedShortcutInfo, gesture: Gesture?, visible: Boolean) {
        if (gesture == null && !visible) return
        if (!request.isValid || !request.accept()) return
        gesture?.let { Action.setActionForGesture(it, ShortcutAction(shortcut)) }
        if (visible) {
            val shortcuts = LauncherPreferences.apps().pinnedShortcuts() ?: mutableSetOf()
            shortcuts.add(shortcut)
            LauncherPreferences.apps().pinnedShortcuts(shortcuts)
        }
    }
}

@Composable
private fun PinShortcutScreen(
    info: DetailedPinnedShortcutInfo, label: String, onCancel: () -> Unit, onAdd: (Gesture?, visible: Boolean) -> Unit
) {
    val context = LocalContext.current
    var visible by rememberSaveable { mutableStateOf(true) }
    var gesture by rememberSaveable { mutableStateOf<Gesture?>(null) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    FoxScrollScreen(
        stringResource(R.string.pin_shortcut_title), onCancel, stringResource(R.string.fox_pin_shortcut),
        bottom = {
            TactileButton({ onAdd(gesture, visible) }, Modifier.fillMaxWidth(), enabled = visible || gesture != null) {
                Text(stringResource(R.string.pin_shortcut_add))
            }
            QuietButton(stringResource(android.R.string.cancel), onClick = onCancel)
        }
    ) {
        FoxCard {
            FoxRow(label, leading = { AppIcon(info) })
            RowDivider()
            SwitchRow(stringResource(R.string.pin_shortcut_switch_visible), visible) { visible = it }
            RowDivider()
            LinkRow(
                stringResource(R.string.pin_shortcut_button_bind),
                gesture?.getDescription(context) ?: stringResource(R.string.gestures_nothing), Icons.Rounded.Swipe
            ) { choosing = true }
        }
    }
    if (choosing) FoxDialog(
        stringResource(R.string.pin_shortcut_button_bind), { choosing = false }, fox = false, confirm = null
    ) {
        FoxCard {
            GESTURE_GROUPS.flatMap { it.second }.filter { it.isEnabled() }.forEach {
                val current = Action.forGesture(it)
                LinkRow(it.getDescription(context), current?.getIconAndContentDescription(context)?.second) {
                    gesture = it
                    choosing = false
                }
            }
        }
    }
}
