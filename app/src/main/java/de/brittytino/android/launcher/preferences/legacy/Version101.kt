package de.brittytino.android.launcher.preferences.legacy

import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.widgets.ClockWidget
import de.brittytino.android.launcher.widgets.WidgetPanel
import de.brittytino.android.launcher.widgets.WidgetPosition
import de.brittytino.android.launcher.widgets.updateWidget

/**
 * The home screen got a scene, which needs some space below the clock.
 * Moves the clock out of the way, but only if the user never arranged any widgets.
 */
fun migratePreferencesFromVersion101() {
    assert(LauncherPreferences.internal().versionCode() == 101)

    val clock = (LauncherPreferences.widgets().widgets() ?: setOf())
        .filter { it.panelId == WidgetPanel.HOME.id }
        .singleOrNull() as? ClockWidget
    if (clock != null && clock.position == WidgetPosition(1, 3, 10, 4)) {
        clock.position = WidgetPosition(1, 1, 10, 3)
        updateWidget(clock)
    }
    LauncherPreferences.internal().versionCode(102)
}
