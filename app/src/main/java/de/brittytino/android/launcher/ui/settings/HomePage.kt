package de.brittytino.android.launcher.ui.settings

import android.content.Context
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.theme.Font
import de.brittytino.android.launcher.preferences.theme.SceneMotion
import de.brittytino.android.launcher.ui.components.ChoiceRow
import de.brittytino.android.launcher.ui.components.ColorRow
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.SectionTitle
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.components.WallpaperPicker
import de.brittytino.android.launcher.ui.components.preference

/** The user chooses the wallpaper of the device in the app of the system. */
internal fun Context.openWallpaperPicker() = openSystem(
    // https://github.com/LineageOS/android_packages_apps_Trebuchet/blob/6caab89b21b2b91f0a439e1fd8c4510dcb255819/src/com/android/launcher3/views/OptionsPopupView.java#L271
    Intent(Intent.ACTION_SET_WALLPAPER)
        .putExtra("com.android.wallpaper.LAUNCH_SOURCE", "app_launched_launcher")
        .putExtra("com.android.launcher3.WALLPAPER_FLAVOR", "focus_wallpaper")
)

@Composable
internal fun HomePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scene = LauncherPreferences.scene()
    val clock = LauncherPreferences.clock()
    FoxScrollScreen(stringResource(R.string.settings_page_home), onBack, stringResource(R.string.fox_settings_home)) {
        SectionTitle(stringResource(R.string.wallpaper_title))
        val wallpaper by preference { scene.wallpaper() }
        WallpaperPicker(wallpaper) { scene.wallpaper(it) }
        FoxCard {
            LinkRow(
                stringResource(R.string.wallpaper_choose_phone), stringResource(R.string.wallpaper_choose_phone_summary),
                Icons.Rounded.Wallpaper
            ) { context.openWallpaperPicker() }
        }

        SectionTitle(stringResource(R.string.settings_scene_section))
        FoxCard {
            val enabled by preference { scene.enabled() }
            SwitchRow(stringResource(R.string.settings_scene_enabled), enabled, stringResource(R.string.settings_scene_enabled_summary)) {
                scene.enabled(it)
            }
            RowDivider()
            val motion by preference { scene.motion() }
            ChoiceRow(
                stringResource(R.string.settings_scene_motion),
                listOf(
                    SceneMotion.FULL to stringResource(R.string.settings_scene_motion_item_full),
                    SceneMotion.SETTLE to stringResource(R.string.settings_scene_motion_item_settle),
                    SceneMotion.OFF to stringResource(R.string.settings_scene_motion_item_off)
                ), motion
            ) { scene.motion(it) }
        }

        SectionTitle(stringResource(R.string.settings_launcher_section_date_time))
        FoxCard {
            val time by preference { clock.timeVisible() }
            val date by preference { clock.dateVisible() }
            val seconds by preference { clock.showSeconds() }
            val localized by preference { clock.localized() }
            val flipped by preference { clock.flipDateTime() }
            val font by preference { clock.font() }
            val color by preference { clock.color() }
            SwitchRow(stringResource(R.string.settings_clock_time_visible), time) { clock.timeVisible(it) }
            RowDivider()
            if (time) {
                SwitchRow(stringResource(R.string.settings_clock_show_seconds), seconds) { clock.showSeconds(it) }
                RowDivider()
            }
            SwitchRow(stringResource(R.string.settings_clock_date_visible), date) { clock.dateVisible(it) }
            RowDivider()
            if (date) {
                SwitchRow(stringResource(R.string.settings_clock_localized), localized) { clock.localized(it) }
                RowDivider()
            }
            if (time && date) {
                SwitchRow(stringResource(R.string.settings_clock_flip_date_time), flipped) { clock.flipDateTime(it) }
                RowDivider()
            }
            ChoiceRow(stringResource(R.string.settings_theme_font), fonts(), font) { clock.font(it) }
            RowDivider()
            ColorRow(stringResource(R.string.settings_clock_color), color) { clock.color(it) }
        }
    }
}

@Composable
internal fun fonts(): List<Pair<Font, String>> = listOf(
    Font.FOX to R.string.settings_theme_font_item_fox,
    Font.SYSTEM_DEFAULT to R.string.settings_theme_font_item_system_default,
    Font.INTER to R.string.settings_theme_font_item_inter,
    Font.MANROPE to R.string.settings_theme_font_item_manrope,
    Font.MONTSERRAT to R.string.settings_theme_font_item_montserrat,
    Font.LATO to R.string.settings_theme_font_item_lato,
    Font.POPPINS to R.string.settings_theme_font_item_poppins,
    Font.NUNITO to R.string.settings_theme_font_item_nunito,
    Font.SOURCE_SANS_3 to R.string.settings_theme_font_item_source_sans_3,
    Font.PROXIMA_NOVA to R.string.settings_theme_font_item_proxima_nova,
    Font.NOTO_SANS to R.string.settings_theme_font_item_noto_sans,
    Font.SERIF to R.string.settings_theme_font_item_serif,
    Font.MONOSPACE to R.string.settings_theme_font_item_monospace
).map { (font, label) -> font to stringResource(label) }
