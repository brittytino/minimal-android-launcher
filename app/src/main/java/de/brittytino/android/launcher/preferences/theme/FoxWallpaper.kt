package de.brittytino.android.launcher.preferences.theme

import androidx.annotation.StringRes
import de.brittytino.android.launcher.R

/**
 * What is behind the home screen.
 *
 * The fox wallpapers are drawn by the launcher itself. The wallpaper of the device belongs to the
 * user, the launcher shows it but never changes it.
 */
enum class FoxWallpaper(@StringRes val label: Int) {
    /** the wallpaper of the device */
    PHONE(R.string.wallpaper_phone),
    MEADOW(R.string.wallpaper_meadow),
    SUNSET(R.string.wallpaper_sunset),
    MOONLIGHT(R.string.wallpaper_moonlight),
    AUTUMN(R.string.wallpaper_autumn),
    SNOW(R.string.wallpaper_snow)
}
