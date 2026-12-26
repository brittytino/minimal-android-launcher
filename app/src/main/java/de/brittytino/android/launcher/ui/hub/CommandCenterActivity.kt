package de.brittytino.android.launcher.ui.hub

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.data.FocusModeRepository
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.ui.focus.FocusModeActivity
import de.brittytino.android.launcher.ui.settings.SettingsTheme
import de.brittytino.android.launcher.ui.settings.delay.AppLaunchDelayActivity

/**
 * Shows the user's progress: level, missions, streak and what happened today.
 */
class CommandCenterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as Application
        setContent {
            SettingsTheme {
                val player by remember { app.progressRepository.player }
                    .collectAsStateWithLifecycle(PlayerState())
                val mostOpened by remember { app.progressRepository.mostOpenedToday }
                    .collectAsStateWithLifecycle(emptyList())
                val installedApps by app.apps.observeAsState(emptyList())
                val labels = remember(installedApps) {
                    installedApps.associate {
                        (it.getRawInfo() as? AppInfo)?.packageName to it.getCustomLabel(this)
                    }
                }

                CommandCenterScreen(
                    player = player,
                    mostOpened = mostOpened.map { (labels[it.packageName] ?: it.packageName) to it.opens },
                    focusRunning = app.focusController.repository.focusState !=
                            FocusModeRepository.FocusState.INACTIVE,
                    onFocus = { startActivity(Intent(this, FocusModeActivity::class.java)) },
                    onManageDelays = { startActivity(Intent(this, AppLaunchDelayActivity::class.java)) },
                    onClose = ::finish
                )
            }
        }
    }
}
