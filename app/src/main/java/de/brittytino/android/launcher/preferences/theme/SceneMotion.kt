package de.brittytino.android.launcher.preferences.theme

/**
 * How lively the 3D scenes are.
 *
 * Changes here must also be added to @array/settings_scene_motion_values
 */
@Suppress("unused")
enum class SceneMotion {
    /** always moving */
    FULL,

    /** moves when the user arrives, then comes to rest */
    SETTLE,

    /** still image */
    OFF
}
