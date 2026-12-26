package de.brittytino.android.launcher.ui.list.apps

import android.app.Activity
import android.view.View
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.data.AppDatabase
import de.brittytino.android.launcher.data.AppLaunchDelayEntity
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.components.AppIcon
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxTextField
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.RowIcon
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.components.showFoxDialog
import kotlinx.coroutines.launch

private const val DEFAULT_DELAY = 10

private enum class MenuPage { MENU, RENAME, UNINSTALL }

/** Everything which can be done with an app, shown after a long press. */
fun showAppMenu(activity: Activity, root: View, app: AbstractDetailedAppInfo) = showFoxDialog(activity) { close ->
    var page by remember { mutableStateOf(MenuPage.MENU) }
    val info = app.getRawInfo()
    when (page) {
        MenuPage.MENU -> AppMenu(
            app, close,
            onInfo = { close(); (info as? AppInfo)?.openSettings(activity) },
            onFavorite = { close(); info.toggleFavorite() },
            onHide = { close(); info.toggleHidden(root) },
            onRename = { page = MenuPage.RENAME },
            onUninstall = { page = MenuPage.UNINSTALL }
        )

        MenuPage.RENAME -> RenameDialog(app, close)
        // Android asks before it uninstalls an app, but a shortcut is gone at once
        MenuPage.UNINSTALL -> FoxDialog(
            stringResource(R.string.uninstall_title, app.getCustomLabel(LocalContext.current)), close,
            stringResource(if (info is AppInfo) R.string.uninstall_text else R.string.uninstall_shortcut_text),
            pose = R.drawable.mascot_wave, danger = true, confirm = stringResource(R.string.list_app_delete),
            onConfirm = {
                close()
                info.uninstall(activity)
            }
        )
    }
}

@Composable
private fun AppMenu(
    app: AbstractDetailedAppInfo,
    onDismiss: () -> Unit,
    onInfo: () -> Unit,
    onFavorite: () -> Unit,
    onHide: () -> Unit,
    onRename: () -> Unit,
    onUninstall: () -> Unit
) {
    val context = LocalContext.current
    val info = app.getRawInfo()
    val favorite = remember { LauncherPreferences.apps().favorites()?.contains(info) == true }
    val hidden = remember { LauncherPreferences.apps().hidden()?.contains(info) == true }
    FoxDialog(app.getCustomLabel(context), onDismiss, fox = false, confirm = null) {
        AppIcon(app, Modifier.padding(bottom = 4.dp), 64.dp)
        FoxCard {
            LinkRow(
                stringResource(if (favorite) R.string.list_app_favorite_remove else R.string.list_app_favorite_add),
                icon = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, onClick = onFavorite
            )
            if (info is AppInfo) {
                RowDivider()
                DelaySwitch(info.packageName)
            }
            RowDivider()
            LinkRow(stringResource(R.string.app_menu_rename), icon = Icons.Rounded.Edit, onClick = onRename)
            RowDivider()
            LinkRow(
                stringResource(if (hidden) R.string.list_app_hidden_remove else R.string.list_app_hidden_add),
                icon = if (hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, onClick = onHide
            )
            if (info is AppInfo) {
                RowDivider()
                LinkRow(stringResource(R.string.list_app_info), icon = Icons.Rounded.Info, onClick = onInfo)
            }
            if (app.isRemovable()) {
                RowDivider()
                LinkRow(
                    stringResource(R.string.list_app_delete), icon = Icons.Rounded.Delete,
                    iconColor = MaterialTheme.colorScheme.error, onClick = onUninstall
                )
            }
        }
    }
}

@Composable
private fun DelaySwitch(packageName: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { AppDatabase.getDatabase(context).appLaunchDelayDao() }
    var delay by remember { mutableStateOf<AppLaunchDelayEntity?>(null) }
    LaunchedEffect(packageName) { delay = dao.getDelayForApp(packageName) }
    SwitchRow(
        stringResource(R.string.app_menu_delay), delay?.enabled == true,
        leading = { RowIcon(Icons.Rounded.HourglassTop) }
    ) {
        val changed = AppLaunchDelayEntity(packageName, delay?.delaySeconds?.takeIf { s -> s > 0 } ?: DEFAULT_DELAY, it)
        delay = changed
        scope.launch { dao.insertOrUpdate(changed) }
    }
}

@Composable
private fun RenameDialog(app: AbstractDetailedAppInfo, onClose: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(app.getCustomLabel(context)) }
    FoxDialog(
        stringResource(R.string.dialog_rename_title, app.getLabel()), onClose, stringResource(R.string.rename_text),
        onConfirm = {
            app.setCustomLabel(name.trim())
            onClose()
        }
    ) { FoxTextField(name, { name = it }, placeholder = app.getLabel()) }
}
