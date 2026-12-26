package de.brittytino.android.launcher.ui.settings.delay

import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.data.AppLaunchDelayEntity
import de.brittytino.android.launcher.ui.components.AppIcon
import de.brittytino.android.launcher.ui.components.Chips
import de.brittytino.android.launcher.ui.components.FoxActivity
import de.brittytino.android.launcher.ui.components.FoxListScreen
import de.brittytino.android.launcher.ui.components.SearchField
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.components.listCard
import de.brittytino.android.launcher.ui.list.NothingFound
import de.brittytino.android.launcher.viewmodel.AppLaunchDelayViewModel

private const val DEFAULT_SECONDS = 10

/** More than a few minutes isn't a pause anymore, that is what the focus mode is for. */
private val SECONDS = listOf(5, 10, 20, 30, 60, 180, 300)

class AppLaunchDelayActivity : FoxActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen { AppLaunchDelayScreen { finish() } }
    }
}

@Composable
fun AppLaunchDelayScreen(viewModel: AppLaunchDelayViewModel = viewModel(), onBack: () -> Unit) {
    val context = LocalContext.current
    val installed by (context.applicationContext as Application).apps.observeAsState(emptyList())
    val delays by viewModel.delays.collectAsStateWithLifecycle(null)
    val loaded = delays ?: return
    // Delays apply to packages. The same package may be listed several times (work profile),
    // pinned shortcuts don't have one.
    val apps = remember(installed) {
        installed.filter { it.getRawInfo() is AppInfo }.distinctBy { (it.getRawInfo() as AppInfo).packageName }
    }
    DelayList(apps, loaded, viewModel::updateDelay, onBack)
}

@Composable
fun DelayList(
    apps: List<AbstractDetailedAppInfo>,
    delays: List<AppLaunchDelayEntity>,
    onChange: (packageName: String, seconds: Int, enabled: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val byPackage = remember(delays) { delays.associateBy { it.packageName } }
    // Apps with a delay come first, but nothing jumps away while it is changed.
    val initial = remember { delays.filter { it.enabled }.map { it.packageName }.toSet() }
    val found = remember(apps, query) {
        apps.filter { it.getCustomLabel(context).contains(query.trim(), ignoreCase = true) }
            .sortedBy { (it.getRawInfo() as AppInfo).packageName !in initial }
    }
    FoxListScreen(
        stringResource(R.string.delay_title), onBack, stringResource(R.string.fox_delay),
        header = { SearchField(query, { query = it }, stringResource(R.string.delay_search)) }
    ) {
        itemsIndexed(found, key = { _, app -> (app.getRawInfo() as AppInfo).packageName }) { index, app ->
            val packageName = (app.getRawInfo() as AppInfo).packageName
            val delay = byPackage[packageName]
            val seconds = delay?.delaySeconds?.takeIf { it > 0 } ?: DEFAULT_SECONDS
            val enabled = delay?.enabled == true
            Column(Modifier.listCard(index, found.size)) {
                SwitchRow(
                    app.getCustomLabel(context), enabled,
                    if (enabled) stringResource(R.string.delay_waits, delayText(seconds)) else null,
                    leading = { AppIcon(app) }
                ) { onChange(packageName, seconds, it) }
                if (enabled) Box(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp)) {
                    // a value from an older version stays available
                    Chips((SECONDS + seconds).distinct().sorted().map { it to delayText(it) }, { it == seconds }) {
                        onChange(packageName, it, true)
                    }
                }
            }
        }
        if (found.isEmpty() && apps.isNotEmpty()) item { NothingFound() }
    }
}

@Composable
private fun delayText(seconds: Int) =
    if (seconds >= 60 && seconds % 60 == 0) stringResource(R.string.delay_minutes, seconds / 60)
    else stringResource(R.string.delay_seconds, seconds)
