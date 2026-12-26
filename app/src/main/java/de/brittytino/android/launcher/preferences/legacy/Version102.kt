package de.brittytino.android.launcher.preferences.legacy

import androidx.core.content.edit
import de.brittytino.android.launcher.preferences.LauncherPreferences

/** Whether the user should be told that an older version has replaced their wallpaper. */
const val KEY_WALLPAPER_REPLACED = "wallpaper_replaced"

/**
 * The launcher used to replace the wallpaper of the device every day. It doesn't anymore, and it
 * shows the wallpaper which was chosen by the user until they pick one of the fox wallpapers.
 */
fun migratePreferencesFromVersion102() {
    assert(LauncherPreferences.internal().versionCode() == 102)
    val preferences = LauncherPreferences.getSharedPreferences()
    val replaced = preferences.contains("wallpaper_rotation_date")
    preferences.edit {
        // Only the user knows which wallpaper they had, see HomeActivity
        if (replaced) putBoolean(KEY_WALLPAPER_REPLACED, true)
        remove("wallpaper_rotation_date")
        remove("wallpaper_rotation_index")
        remove("scene.backdrop")
    }
    LauncherPreferences.internal().versionCode(103)
}
