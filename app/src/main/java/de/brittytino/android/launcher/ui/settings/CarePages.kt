package de.brittytino.android.launcher.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.brittytino.android.launcher.BuildConfig
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.actions.lock.LauncherDeviceAdmin
import de.brittytino.android.launcher.copyToClipboard
import de.brittytino.android.launcher.data.Backup
import de.brittytino.android.launcher.getDeviceInfo
import de.brittytino.android.launcher.openInBrowser
import de.brittytino.android.launcher.openTutorial
import de.brittytino.android.launcher.preferences.resetPreferences
import de.brittytino.android.launcher.ui.LegalInfoActivity
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.QuietButton
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.SectionTitle
import de.brittytino.android.launcher.update.UpdateChecker
import kotlinx.coroutines.launch
import java.io.IOException

private const val TAG = "Settings"
private val CARD_PADDING = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)

private fun Context.toast(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

/** @return shows the file picker of the system and writes a backup */
@Composable
internal fun rememberSaveBackup(): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Backup.MIME_TYPE)) { uri ->
        if (uri != null) scope.launch {
            try {
                Backup.write(context, uri)
                context.toast(R.string.backup_saved)
            } catch (e: IOException) {
                Log.w(TAG, "Unable to write the backup", e)
                context.toast(R.string.backup_failed)
            } catch (e: SecurityException) {
                Log.w(TAG, "Unable to write the backup", e)
                context.toast(R.string.backup_failed)
            }
        }
    }
    return {
        try {
            launcher.launch(Backup.FILE_NAME)
        } catch (_: ActivityNotFoundException) {
            context.toast(R.string.toast_not_available)
        }
    }
}

/** @return shows the file picker of the system and restores a backup */
@Composable
internal fun rememberRestoreBackup(onRestored: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                Backup.read(context, uri)
                context.toast(R.string.backup_restored)
                onRestored()
            } catch (e: IOException) {
                Log.w(TAG, "Unable to read the backup", e)
                context.toast(R.string.backup_invalid)
            } catch (e: SecurityException) {
                Log.w(TAG, "Unable to read the backup", e)
                context.toast(R.string.backup_invalid)
            }
        }
    }
    return {
        try {
            // some file managers don't know the type of json files
            launcher.launch(arrayOf(Backup.MIME_TYPE, "text/plain", "application/octet-stream"))
        } catch (_: ActivityNotFoundException) {
            context.toast(R.string.toast_not_available)
        }
    }
}

@Composable
internal fun BackupPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var restoring by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    val save = rememberSaveBackup()
    val restore = rememberRestoreBackup {}
    FoxScrollScreen(stringResource(R.string.backup_title), onBack, stringResource(R.string.fox_backup)) {
        FoxCard {
            LinkRow(stringResource(R.string.backup_save), stringResource(R.string.backup_save_summary), Icons.Rounded.Upload, onClick = save)
            RowDivider()
            LinkRow(stringResource(R.string.backup_restore), stringResource(R.string.backup_restore_summary), Icons.Rounded.Download) { restoring = true }
        }
        SectionTitle(stringResource(R.string.backup_section_fresh))
        FoxCard {
            LinkRow(
                stringResource(R.string.settings_meta_reset), stringResource(R.string.reset_summary),
                Icons.Rounded.Refresh, MaterialTheme.colorScheme.error
            ) { resetting = true }
        }
    }
    if (restoring) FoxDialog(
        stringResource(R.string.backup_restore), { restoring = false }, stringResource(R.string.backup_restore_confirm),
        confirm = stringResource(R.string.backup_restore_choose),
        onConfirm = {
            restoring = false
            restore()
        }
    )
    if (resetting) FoxDialog(
        stringResource(R.string.settings_meta_reset), { resetting = false }, stringResource(R.string.settings_meta_reset_confirm),
        pose = R.drawable.mascot_worried, danger = true, confirm = stringResource(R.string.settings_meta_reset),
        onConfirm = {
            resetting = false
            resetPreferences(context)
            openTutorial(context)
        }
    )
}

@Composable
internal fun AboutPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var reporting by remember { mutableStateOf(false) }
    fun browse(url: Int) = openInBrowser(context.getString(url), context)
    FoxScrollScreen(
        stringResource(R.string.settings_page_about), onBack, stringResource(R.string.fox_settings_meta), R.drawable.mascot_wave
    ) {
        SectionTitle(stringResource(R.string.about_section_help))
        FoxCard {
            LinkRow(stringResource(R.string.settings_meta_show_tutorial), icon = Icons.Rounded.Replay) { openTutorial(context) }
            RowDivider()
            LinkRow(stringResource(R.string.settings_meta_view_docs), icon = Icons.AutoMirrored.Rounded.MenuBook) { browse(R.string.settings_meta_link_docs) }
            RowDivider()
            LinkRow(stringResource(R.string.settings_meta_report_bug), icon = Icons.Rounded.BugReport) { reporting = true }
            RowDivider()
            LinkRow(stringResource(R.string.settings_meta_join_chat), icon = Icons.AutoMirrored.Rounded.Chat) { browse(R.string.settings_meta_chat_url) }
            RowDivider()
            LinkRow(stringResource(R.string.settings_meta_fork_contact), icon = Icons.Rounded.Mail) { browse(R.string.settings_meta_fork_contact_url) }
        }
        SectionTitle(stringResource(R.string.about_section_app))
        FoxCard {
            LinkRow(
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME), stringResource(R.string.about_version_summary),
                Icons.Rounded.SystemUpdate
            ) { UpdateChecker.checkForUpdate(context, forceCheck = true) }
            RowDivider()
            LinkRow(stringResource(R.string.settings_meta_donate), icon = Icons.Rounded.Favorite) { browse(R.string.settings_meta_donate_url) }
            RowDivider()
            LinkRow(stringResource(R.string.settings_meta_view_code), icon = Icons.Rounded.Code) { browse(R.string.settings_meta_link_github) }
            RowDivider()
            LinkRow(stringResource(R.string.settings_meta_privacy), icon = Icons.Rounded.PrivacyTip) { browse(R.string.settings_meta_privacy_url) }
            RowDivider()
            LinkRow(stringResource(R.string.settings_meta_licenses), icon = Icons.Rounded.Gavel) { context.open<LegalInfoActivity>() }
        }
    }
    if (reporting) {
        val info = remember { getDeviceInfo() }
        FoxDialog(
            stringResource(R.string.dialog_report_bug_title), { reporting = false }, stringResource(R.string.dialog_report_bug_info),
            pose = R.drawable.mascot_worried, confirm = stringResource(R.string.dialog_report_bug_create_report),
            onConfirm = {
                reporting = false
                browse(R.string.settings_meta_report_bug_link)
            }
        ) {
            FoxCard {
                SelectionContainer {
                    Text(
                        info, Modifier.fillMaxWidth().then(CARD_PADDING), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            QuietButton(stringResource(R.string.dialog_report_bug_button_clipboard), color = MaterialTheme.colorScheme.primary) {
                copyToClipboard(context, info)
            }
            FoxCard {
                LinkRow(
                    stringResource(R.string.dialog_report_bug_button_security), stringResource(R.string.report_security_summary),
                    Icons.Rounded.Shield
                ) { browse(R.string.settings_meta_report_vulnerability_link) }
            }
        }
    }
}

/** Leaving is as easy as moving in. */
@Composable
internal fun GoodbyePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isHome = rememberIsDefaultHome()
    var isAdmin by remember { mutableStateOf(LauncherDeviceAdmin.isDeviceAdmin(context)) }
    LifecycleResumeEffect(Unit) {
        isAdmin = LauncherDeviceAdmin.isDeviceAdmin(context)
        onPauseOrDispose { }
    }
    val save = rememberSaveBackup()
    FoxScrollScreen(
        stringResource(R.string.goodbye_title), onBack, stringResource(R.string.fox_goodbye), R.drawable.mascot_wave,
        bottom = {
            TactileButton(
                {
                    // Android refuses to uninstall a device administrator
                    if (isAdmin) LauncherDeviceAdmin.remove(context)
                    context.openSystem(Intent(Intent.ACTION_DELETE, "package:${context.packageName}".toUri()))
                },
                Modifier.fillMaxWidth(), color = colors.error, contentColor = colors.onError
            ) { Text(stringResource(R.string.goodbye_uninstall)) }
            QuietButton(stringResource(R.string.goodbye_stay), onClick = onBack)
        }
    ) {
        SectionTitle(stringResource(R.string.goodbye_before))
        FoxCard {
            LinkRow(stringResource(R.string.backup_save), stringResource(R.string.goodbye_backup_summary), Icons.Rounded.Save, onClick = save)
            RowDivider()
            LinkRow(
                stringResource(R.string.goodbye_home),
                stringResource(if (isHome) R.string.goodbye_home_summary else R.string.goodbye_home_done), Icons.Rounded.Home
            ) { context.openSystem(Intent(Settings.ACTION_HOME_SETTINGS)) }
            if (isAdmin) {
                RowDivider()
                LinkRow(stringResource(R.string.goodbye_admin), stringResource(R.string.goodbye_admin_summary), Icons.Rounded.Lock) {
                    LauncherDeviceAdmin.remove(context)
                    isAdmin = false
                }
            }
        }
        Text(
            stringResource(R.string.goodbye_text), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            modifier = CARD_PADDING
        )
    }
}
