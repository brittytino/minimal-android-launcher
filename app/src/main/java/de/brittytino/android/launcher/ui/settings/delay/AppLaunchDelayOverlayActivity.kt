package de.brittytino.android.launcher.ui.settings.delay

import android.app.Service
import de.brittytino.android.launcher.ui.components.FoxChip
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Bundle
import android.os.UserHandle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import de.brittytino.android.launcher.ui.mascot.Mascot
import de.brittytino.android.launcher.ui.mascot.MascotMood
import de.brittytino.android.launcher.ui.settings.ProgressBar
import de.brittytino.android.launcher.ui.settings.TactileButton
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.mindful.InterruptionLayout
import de.brittytino.android.launcher.mindful.LaunchGuard
import de.brittytino.android.launcher.mindful.VisitTimer
import de.brittytino.android.launcher.mindful.rememberInhaling
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.UIObjectActivity
import de.brittytino.android.launcher.ui.settings.SettingsTheme
import kotlinx.coroutines.delay

/**
 * The gate in front of delayed apps: wait, breathe and decide whether the app is really needed.
 */
class AppLaunchDelayOverlayActivity : UIObjectActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Full screen setup
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        
        val packageName = intent.getStringExtra("EXTRA_PACKAGE_NAME")
        val delaySeconds = intent.getIntExtra("EXTRA_DELAY_SECONDS", 0)
        val userHandle = intent.getParcelableExtra<UserHandle>("EXTRA_USER_HANDLE")
        val componentName = intent.getParcelableExtra<ComponentName>("EXTRA_COMPONENT_NAME")
        val sourceRect = intent.getParcelableExtra<Rect>("EXTRA_SOURCE_RECT")

        if (packageName == null || delaySeconds <= 0) {
            finish()
            return
        }

        val app = application as Application
        setContent {
            SettingsTheme {
                val appInfo = remember {
                    app.apps.value?.find { (it.getRawInfo() as? AppInfo)?.packageName == packageName }
                }
                val visits by produceState<Int?>(null) {
                    value = app.progressRepository.opensToday(packageName)
                }
                DelayOverlayScreen(
                    label = appInfo?.getCustomLabel(this) ?: packageName,
                    icon = {
                        appInfo?.let {
                            Image(
                                bitmap = remember { it.getIcon(this).toBitmap().asImageBitmap() },
                                contentDescription = null,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    },
                    visitsToday = visits,
                    delaySeconds = delaySeconds,
                    askForLimit = LauncherPreferences.mindful().visitTimer(),
                    onCancel = {
                        LaunchGuard.onAppResisted(this, packageName)
                        finish()
                    },
                    onOpen = { limit ->
                        if (launchApp(packageName, userHandle, componentName, sourceRect)) {
                            LaunchGuard.onAppOpened(this, packageName)
                            if (limit > 0) VisitTimer.start(this, packageName, limit)
                        }
                        finish()
                    }
                )
            }
        }
    }

    private fun launchApp(
        packageName: String,
        user: UserHandle?,
        component: ComponentName?,
        rect: Rect?
    ): Boolean {
        try {
            if (user != null && component != null) {
                (getSystemService(Service.LAUNCHER_APPS_SERVICE) as LauncherApps)
                    .startMainActivity(component, user, rect, null)
                return true
            }
            packageManager.getLaunchIntentForPackage(packageName)?.let {
                startActivity(it.addCategory(Intent.CATEGORY_LAUNCHER))
                return true
            }
        } catch (e: Exception) {
            Log.w("Launcher", "Unable to start $packageName", e)
        }
        Toast.makeText(this, R.string.gate_launch_failed, Toast.LENGTH_SHORT).show()
        return false
    }
}

private val TIME_LIMITS = listOf(5, 10, 20, 0)

/**
 * @param visitsToday null while unknown
 * @param onOpen called with the time limit in minutes, 0 for no limit
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DelayOverlayScreen(
    label: String,
    icon: @Composable () -> Unit,
    visitsToday: Int?,
    delaySeconds: Int,
    askForLimit: Boolean,
    onCancel: () -> Unit,
    onOpen: (Int) -> Unit
) {
    var timeLeft by rememberSaveable { mutableIntStateOf(delaySeconds) }
    var limit by rememberSaveable { mutableIntStateOf(TIME_LIMITS.first()) }
    val inhaling by rememberInhaling()

    LaunchedEffect(Unit) {
        while (timeLeft > 0) {
            delay(1000)
            timeLeft--
        }
    }
    BackHandler(onBack = onCancel)

    InterruptionLayout(
        scene = { modifier ->
            Box(modifier, contentAlignment = Alignment.BottomCenter) {
                Mascot(MascotMood.BREATHING, Modifier.matchParentSize(), mayFallAsleep = false)
                Text(
                    stringResource(
                        if (inhaling) R.string.gate_breathe_in else R.string.gate_breathe_out
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) {
        Spacer(Modifier.height(12.dp))
        ProgressBar(1 - timeLeft / delaySeconds.toFloat(), Modifier.widthIn(max = 220.dp))
        Spacer(Modifier.height(16.dp))
        icon()
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.gate_title, label),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            when (visitsToday) {
                null -> ""
                0 -> stringResource(R.string.gate_first_visit)
                else -> pluralStringResource(R.plurals.gate_visits, visitsToday, visitsToday)
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (askForLimit) {
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.gate_time_limit),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                TIME_LIMITS.forEach { minutes ->
                    FoxChip(
                        text = if (minutes == 0) {
                            stringResource(R.string.gate_no_limit)
                        } else {
                            stringResource(R.string.gate_minutes, minutes)
                        },
                        selected = limit == minutes,
                        onClick = { limit = minutes }
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        // Turning back is the easy choice, it is available immediately.
        TactileButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.gate_not_now))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onOpen(if (askForLimit) limit else 0) },
            enabled = timeLeft == 0,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(
                if (timeLeft > 0) {
                    stringResource(R.string.gate_open_in, timeLeft)
                } else {
                    stringResource(R.string.gate_open)
                }
            )
        }
    }
}
