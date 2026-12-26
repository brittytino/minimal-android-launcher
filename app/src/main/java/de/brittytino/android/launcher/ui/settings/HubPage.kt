package de.brittytino.android.launcher.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.isDefaultHomeScreen
import de.brittytino.android.launcher.leetcode.ui.DeveloperPanelActivity
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.setDefaultHomeScreen
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.SectionTitle
import de.brittytino.android.launcher.ui.components.TopBarButton
import de.brittytino.android.launcher.ui.components.preference
import de.brittytino.android.launcher.ui.focus.FocusModeActivity
import de.brittytino.android.launcher.ui.hub.CommandCenterActivity
import de.brittytino.android.launcher.ui.settings.delay.AppLaunchDelayActivity
import de.brittytino.android.launcher.ui.widgets.manage.ManageWidgetPanelsActivity
import de.brittytino.android.launcher.ui.widgets.manage.ManageWidgetsActivity

internal inline fun <reified T> Context.open() = startActivity(Intent(this, T::class.java))

/** Not every device has every settings screen. */
internal fun Context.openSystem(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.toast_not_available, Toast.LENGTH_LONG).show()
    }
}

/** Updated when the user returns, it can only be changed outside of the launcher. */
@Composable
internal fun rememberIsDefaultHome(): Boolean {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(isDefaultHomeScreen(context)) }
    LifecycleResumeEffect(Unit) {
        isDefault = isDefaultHomeScreen(context)
        onPauseOrDispose { }
    }
    return isDefault
}

@Composable
internal fun HubPage(onOpen: (SettingsPage) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    FoxScrollScreen(
        stringResource(R.string.settings_title), onClose, stringResource(R.string.fox_settings_launcher),
        actions = {
            TopBarButton(Icons.Rounded.Smartphone, stringResource(R.string.settings_phone)) {
                context.openSystem(Intent(Settings.ACTION_SETTINGS))
            }
        }
    ) {
        if (!rememberIsDefaultHome()) {
            FoxCard {
                LinkRow(
                    stringResource(R.string.settings_general_choose_home_screen),
                    stringResource(R.string.settings_default_home_summary),
                    Icons.Rounded.Home, colors.tertiary
                ) { setDefaultHomeScreen(context, checkDefault = true) }
            }
        }

        SectionTitle(stringResource(R.string.settings_section_home))
        FoxCard {
            LinkRow(
                stringResource(R.string.settings_page_home), stringResource(R.string.settings_page_home_summary),
                Icons.Rounded.Wallpaper
            ) { onOpen(SettingsPage.HOME) }
            RowDivider()
            LinkRow(
                stringResource(R.string.settings_page_gestures), stringResource(R.string.settings_page_gestures_summary),
                Icons.Rounded.Swipe
            ) { onOpen(SettingsPage.GESTURES) }
            RowDivider()
            LinkRow(stringResource(R.string.settings_page_drawer), stringResource(R.string.settings_page_drawer_summary), Icons.Rounded.Apps) {
                onOpen(SettingsPage.DRAWER)
            }
            RowDivider()
            LinkRow(stringResource(R.string.settings_page_look), stringResource(R.string.settings_page_look_summary), Icons.Rounded.Palette) {
                onOpen(SettingsPage.LOOK)
            }
        }

        SectionTitle(stringResource(R.string.settings_section_calm))
        FoxCard {
            LinkRow(
                stringResource(R.string.settings_mindful_focus_mode), stringResource(R.string.settings_mindful_focus_mode_summary),
                Icons.Rounded.SelfImprovement, colors.secondary
            ) { context.open<FocusModeActivity>() }
            RowDivider()
            LinkRow(
                stringResource(R.string.plan_title), stringResource(R.string.plan_summary),
                Icons.Rounded.CalendarMonth, colors.secondary
            ) { onOpen(SettingsPage.PLAN) }
            RowDivider()
            LinkRow(
                stringResource(R.string.delay_title), stringResource(R.string.settings_wellbeing_delay_summary),
                Icons.Rounded.HourglassTop, colors.secondary
            ) { context.open<AppLaunchDelayActivity>() }
            RowDivider()
            LinkRow(
                stringResource(R.string.settings_page_helpers), stringResource(R.string.settings_page_helpers_summary),
                Icons.Rounded.AutoAwesome, colors.secondary
            ) { onOpen(SettingsPage.HELPERS) }
            RowDivider()
            LinkRow(
                stringResource(R.string.command_center), stringResource(R.string.settings_mindful_command_center_summary),
                Icons.Rounded.Favorite, colors.secondary
            ) { context.open<CommandCenterActivity>() }
        }

        SectionTitle(stringResource(R.string.settings_launcher_section_widgets))
        FoxCard {
            LinkRow(
                stringResource(R.string.settings_widgets_widgets), stringResource(R.string.settings_widgets_summary),
                Icons.Rounded.Widgets
            ) { context.open<ManageWidgetsActivity>() }
            RowDivider()
            LinkRow(
                stringResource(R.string.settings_widgets_custom_panels), stringResource(R.string.settings_panels_summary),
                Icons.Rounded.Widgets
            ) { context.open<ManageWidgetPanelsActivity>() }
        }

        SectionTitle(stringResource(R.string.settings_section_more))
        FoxCard {
            val developer by preference { LauncherPreferences.leetcode().enabled() }
            if (developer) {
                LinkRow(
                    stringResource(R.string.action_developer_panel), stringResource(R.string.settings_developer_summary),
                    Icons.Rounded.Code, colors.tertiary
                ) { context.open<DeveloperPanelActivity>() }
                RowDivider()
            }
            LinkRow(
                stringResource(R.string.backup_title), stringResource(R.string.backup_summary),
                Icons.Rounded.Save, colors.tertiary
            ) { onOpen(SettingsPage.BACKUP) }
            RowDivider()
            LinkRow(
                stringResource(R.string.settings_page_about), stringResource(R.string.settings_page_about_summary),
                Icons.Rounded.Info, colors.tertiary
            ) { onOpen(SettingsPage.ABOUT) }
            RowDivider()
            LinkRow(
                stringResource(R.string.goodbye_title), stringResource(R.string.goodbye_summary),
                Icons.Rounded.Logout, colors.error
            ) { onOpen(SettingsPage.GOODBYE) }
        }
    }
}
