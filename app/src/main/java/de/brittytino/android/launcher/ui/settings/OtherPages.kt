package de.brittytino.android.launcher.ui.settings

import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.actions.openAppsList
import de.brittytino.android.launcher.apps.isPrivateSpaceSupported
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.list.AppNameFormat
import de.brittytino.android.launcher.preferences.list.ListLayout
import de.brittytino.android.launcher.preferences.theme.Background
import de.brittytino.android.launcher.preferences.theme.ColorTheme
import de.brittytino.android.launcher.ui.components.ChoiceRow
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.SectionTitle
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.components.preference

@Composable
internal fun DrawerPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val list = LauncherPreferences.list()
    val apps = LauncherPreferences.apps()
    val search = LauncherPreferences.functionality()
    val theme = LauncherPreferences.theme()
    FoxScrollScreen(stringResource(R.string.settings_page_drawer), onBack, stringResource(R.string.fox_settings_drawer)) {
        SectionTitle(stringResource(R.string.drawer_section_list))
        FoxCard {
            val layout by preference { list.layout() }
            ChoiceRow(
                stringResource(R.string.settings_list_layout),
                listOf(
                    ListLayout.DEFAULT to stringResource(R.string.settings_list_layout_item_default),
                    ListLayout.TEXT to stringResource(R.string.settings_list_layout_item_text),
                    ListLayout.GRID to stringResource(R.string.settings_list_layout_item_grid),
                    ListLayout.GRID_ONLY_ICONS to stringResource(R.string.settings_list_layout_item_grid_only_icons)
                ), layout
            ) { list.layout(it) }
            RowDivider()
            val format by preference { list.appNameFormat() }
            ChoiceRow(
                stringResource(R.string.settings_list_app_name_format),
                listOf(
                    AppNameFormat.DEFAULT to stringResource(R.string.settings_list_app_name_format_item_default),
                    AppNameFormat.UPPERCASE to stringResource(R.string.settings_list_app_name_format_item_uppercase),
                    AppNameFormat.LOWERCASE to stringResource(R.string.settings_list_app_name_format_item_lowercase)
                ), format
            ) { list.appNameFormat(it) }
            RowDivider()
            val reverse by preference { list.reverseLayout() }
            SwitchRow(stringResource(R.string.settings_list_reverse_layout), reverse) { list.reverseLayout(it) }
            val light by preference { theme.colorTheme() }
            if (light != ColorTheme.LIGHT) {
                RowDivider()
                val background by preference { theme.background() }
                ChoiceRow(
                    stringResource(R.string.drawer_background),
                    listOf(
                        Background.SOLID to stringResource(R.string.settings_theme_background_item_solid),
                        Background.TRANSPARENT to stringResource(R.string.settings_theme_background_item_transparent),
                        Background.DIM to stringResource(R.string.settings_theme_background_item_dim),
                        Background.BLUR to stringResource(R.string.settings_theme_background_item_blur)
                    ), background
                ) { theme.background(it) }
            }
        }

        SectionTitle(stringResource(R.string.drawer_section_search))
        FoxCard {
            val launch by preference { search.searchAutoLaunch() }
            val web by preference { search.searchWeb() }
            val open by preference { search.searchAutoOpenKeyboard() }
            val close by preference { search.searchAutoCloseKeyboard() }
            SwitchRow(stringResource(R.string.settings_functionality_auto_launch), launch, stringResource(R.string.settings_functionality_auto_launch_summary)) {
                search.searchAutoLaunch(it)
            }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_functionality_search_web), web, stringResource(R.string.settings_functionality_search_web_summary)) {
                search.searchWeb(it)
            }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_functionality_auto_keyboard), open) { search.searchAutoOpenKeyboard(it) }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_functionality_auto_close_keyboard), close) { search.searchAutoCloseKeyboard(it) }
        }

        SectionTitle(stringResource(R.string.drawer_section_hidden))
        FoxCard {
            LinkRow(stringResource(R.string.settings_apps_hidden), stringResource(R.string.drawer_hidden_summary), Icons.Rounded.VisibilityOff) {
                openAppsList(context, favorite = false, hidden = true)
            }
            RowDivider()
            val bound by preference { apps.hideBoundApps() }
            SwitchRow(stringResource(R.string.settings_apps_hide_bound_apps), bound) { apps.hideBoundApps(it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                RowDivider()
                val paused by preference { apps.hidePausedApps() }
                SwitchRow(stringResource(R.string.settings_apps_hide_paused_apps), paused) { apps.hidePausedApps(it) }
            }
            if (isPrivateSpaceSupported()) {
                RowDivider()
                val private by preference { apps.hidePrivateSpaceApps() }
                SwitchRow(stringResource(R.string.settings_apps_hide_private_space_apps), private) { apps.hidePrivateSpaceApps(it) }
            }
        }
    }
}

@Composable
internal fun HelpersPage(onBack: () -> Unit) {
    val mindful = LauncherPreferences.mindful()
    FoxScrollScreen(stringResource(R.string.settings_page_helpers), onBack, stringResource(R.string.fox_settings_helpers)) {
        FoxCard {
            val escalating by preference { mindful.escalatingDelay() }
            val timer by preference { mindful.visitTimer() }
            val note by preference { mindful.eveningNote() }
            SwitchRow(stringResource(R.string.settings_mindful_escalating_delay), escalating, stringResource(R.string.settings_mindful_escalating_delay_summary)) {
                mindful.escalatingDelay(it)
            }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_mindful_visit_timer), timer, stringResource(R.string.settings_mindful_visit_timer_summary)) {
                mindful.visitTimer(it)
            }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_mindful_evening_note), note, stringResource(R.string.settings_mindful_evening_note_summary)) {
                mindful.eveningNote(it)
            }
        }
        SectionTitle(stringResource(R.string.action_developer_panel))
        FoxCard {
            val leetcode = LauncherPreferences.leetcode()
            val developer by preference { leetcode.enabled() }
            SwitchRow(stringResource(R.string.settings_developer_enable), developer, stringResource(R.string.settings_developer_enable_summary)) {
                leetcode.enabled(it)
            }
        }
    }
}

@Composable
internal fun LookPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val theme = LauncherPreferences.theme()
    val display = LauncherPreferences.display()
    FoxScrollScreen(stringResource(R.string.settings_page_look), onBack, stringResource(R.string.fox_settings_look)) {
        SectionTitle(stringResource(R.string.settings_launcher_section_appearance))
        FoxCard {
            val color by preference { theme.colorTheme() }
            val font by preference { theme.font() }
            val gray by preference { theme.monochromeIcons() }
            val shadow by preference { theme.textShadow() }
            ChoiceRow(
                stringResource(R.string.settings_theme_color_theme),
                ColorTheme.entries.filter { it.isAvailable() }.map { it to it.getLabel(context) }, color
            ) { theme.colorTheme(it) }
            RowDivider()
            ChoiceRow(stringResource(R.string.settings_theme_font), fonts(), font) { theme.font(it) }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_theme_monochrome_icons), gray, stringResource(R.string.look_monochrome_summary)) {
                theme.monochromeIcons(it)
            }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_theme_text_shadow), shadow, stringResource(R.string.look_shadow_summary)) {
                theme.textShadow(it)
            }
        }
        SectionTitle(stringResource(R.string.settings_launcher_section_display))
        FoxCard {
            val status by preference { display.hideStatusBar() }
            val navigation by preference { display.hideNavigationBar() }
            val rotate by preference { display.rotateScreen() }
            val on by preference { display.screenTimeoutDisabled() }
            SwitchRow(stringResource(R.string.settings_display_hide_status_bar), status, stringResource(R.string.look_home_only)) {
                display.hideStatusBar(it)
            }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_display_hide_navigation_bar), navigation, stringResource(R.string.look_home_only)) {
                display.hideNavigationBar(it)
            }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_display_rotate_screen), rotate) { display.rotateScreen(it) }
            RowDivider()
            SwitchRow(stringResource(R.string.settings_display_screen_timeout_disabled), on, stringResource(R.string.look_screen_on_summary)) {
                display.screenTimeoutDisabled(it)
            }
        }
    }
}
