package de.brittytino.android.launcher.preferences.legacy

import androidx.core.content.edit
import de.brittytino.android.launcher.preferences.LauncherPreferences

/**
 * The launcher used to replace the wallpaper of the device every day. It doesn't anymore, and it
 * shows the wallpaper which was chosen by the user until they pick one of the fox wallpapers.
 */
fun migratePreferencesFromVersion102() {
    assert(LauncherPreferences.internal().versionCode() == 102)
    LauncherPreferences.getSharedPreferences().edit {
        remove("wallpaper_rotation_date")
        remove("wallpaper_rotation_index")
        remove("scene.backdrop")
    }
    LauncherPreferences.internal().versionCode(103)
}
