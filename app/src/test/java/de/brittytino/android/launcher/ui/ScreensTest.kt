package de.brittytino.android.launcher.ui

import androidx.compose.ui.platform.LocalContext
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.data.FocusKind
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.graphics.createBitmap
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import de.brittytino.android.launcher.data.FocusModeRepository
import de.brittytino.android.launcher.game.DayActivity
import de.brittytino.android.launcher.game.FocusSessionEntity
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.game.Progression
import de.brittytino.android.launcher.mindful.TimeUpScreen
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.theme.ColorTheme
import de.brittytino.android.launcher.preferences.theme.FoxWallpaper
import de.brittytino.android.launcher.ui.focus.FocusActiveScreen
import de.brittytino.android.launcher.ui.focus.FocusModeDashboard
import de.brittytino.android.launcher.ui.home.HomeScene
import de.brittytino.android.launcher.ui.home.HomeTargets
import de.brittytino.android.launcher.ui.hub.CommandCenterScreen
import de.brittytino.android.launcher.ui.settings.SceneTheme
import de.brittytino.android.launcher.ui.settings.SettingsTheme
import de.brittytino.android.launcher.ui.settings.delay.DelayOverlayScreen
import de.brittytino.android.launcher.viewmodel.FocusModeViewModel
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * Composes every screen in the sizes and themes it is made for.
 * The images are written to `app/build/outputs/screens`, to look at them after changing the design.
 */
@RunWith(RobolectricTestRunner::class)
class ScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.now().toEpochDay()

    private val player: PlayerState = Progression.compute(
        today,
        listOf(50, 25, 90, 45, 0, 75, 60, 25, 50, 25, 30, 25).mapIndexed { daysAgo, minutes ->
            FocusSessionEntity(0, today - daysAgo, 9 * 60, minutes, minutes, true)
        },
        listOf(DayActivity(today, 14, 3), DayActivity(today - 1, 31, 6))
    )

    @Before
    fun setUp() {
        if (!preferencesInitialized) {
            val context = ApplicationProvider.getApplicationContext<Application>()
            LauncherPreferences.init(
                PreferenceManager.getDefaultSharedPreferences(context), context.resources
            )
            preferencesInitialized = true
        }
        LauncherPreferences.theme().colorTheme(ColorTheme.DEFAULT)
    }

    private fun render(name: String, content: @Composable () -> Unit) {
        // the scenes never become idle
        compose.mainClock.autoAdvance = false
        lateinit var view: View
        compose.setContent {
            view = LocalView.current
            content()
        }
        compose.mainClock.advanceTimeBy(2500)
        val bitmap = compose.runOnUiThread {
            createBitmap(view.width, view.height).also { view.draw(Canvas(it)) }
        }
        val file = File("build/outputs/screens/$name.png").also { it.parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Home(player: PlayerState, wallpaper: FoxWallpaper = FoxWallpaper.MEADOW) = SceneTheme {
        HomeScene(
            player, rows = 4..11, wallpaper = wallpaper,
            targets = HomeTargets(LocalView.current) {},
            speech = LocalContext.current.resources.getStringArray(R.array.fox_evening)[2]
        )
    }

    @Composable
    private fun CommandCenter() = SettingsTheme {
        CommandCenterScreen(
            player, listOf("Feed" to 6, "Videos" to 4, "Mail" to 2), false, {}, {}, {}
        )
    }

    @Composable
    private fun Focus(state: FocusModeRepository.FocusState) = SettingsTheme {
        val active = state != FocusModeRepository.FocusState.INACTIVE
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            FocusModeDashboard(
                FocusModeViewModel.FocusStateModel(
                    isActive = active, state = state, focusApps = emptySet(),
                    lockType = FocusModeRepository.LockType.RANDOM_STRING,
                    isQuietMode = false, customPassword = null,
                    pauseTimeRemaining = 80_000, lastPauseTimestamp = 0,
                    plannedMinutes = 25,
                    kind = FocusKind.READ,
                    focusedMillis = if (active) 16 * 60_000L else 0,
                    remainingMillis = if (active) 9 * 60_000L else null
                ),
                player.rank, 4, {}, {}, {}, {}, {}, {}, {}, {}
            )
        }
    }

    @Composable
    private fun Gate() = SettingsTheme {
        DelayOverlayScreen(
            "Feed", { Box(Modifier.fillMaxSize().background(Color(0xFF7A5CFF), CircleShape)) },
            visitsToday = 6, delaySeconds = 22, askForLimit = true, {}, {}
        )
    }

    @Test @Config(qualifiers = PHONE) fun homeSunset() = render("home_sunset") { Home(player, FoxWallpaper.SUNSET) }
    @Test @Config(qualifiers = PHONE) fun homeMoonlight() = render("home_moonlight") { Home(player, FoxWallpaper.MOONLIGHT) }
    @Test @Config(qualifiers = PHONE) fun homeAutumn() = render("home_autumn") { Home(player, FoxWallpaper.AUTUMN) }
    @Test @Config(qualifiers = PHONE) fun homeSnow() = render("home_snow") { Home(player, FoxWallpaper.SNOW) }
    @Test @Config(qualifiers = PHONE) fun homeNew() = render("home_new") { Home(PlayerState()) }
    @Test @Config(qualifiers = LANDSCAPE) fun homeLandscape() = render("home_landscape") { Home(player) }
    @Test @Config(qualifiers = TABLET) fun homeTablet() = render("home_tablet") { Home(player, FoxWallpaper.MOONLIGHT) }

    @Test @Config(qualifiers = SMALL, fontScale = 1.5f)
    fun homeLargeText() = render("home_large_text") { Home(player) }

    @Test @Config(qualifiers = TALL) fun commandCenter() = render("command_center") { CommandCenter() }
    @Test @Config(qualifiers = TABLET) fun commandCenterTablet() = render("command_center_tablet") { CommandCenter() }

    @Test @Config(qualifiers = TALL)
    fun commandCenterLight() {
        LauncherPreferences.theme().colorTheme(ColorTheme.LIGHT)
        render("command_center_light") { CommandCenter() }
    }

    @Test @Config(qualifiers = TALL)
    fun focus() = render("focus") { Focus(FocusModeRepository.FocusState.INACTIVE) }

    @Test @Config(qualifiers = PHONE)
    fun focusRunning() = render("focus_running") { Focus(FocusModeRepository.FocusState.ACTIVE) }

    @Test @Config(qualifiers = TABLET)
    fun focusTablet() = render("focus_tablet") { Focus(FocusModeRepository.FocusState.INACTIVE) }

    @Test @Config(qualifiers = PHONE)
    fun focusBlocked() = render("focus_blocked") {
        SettingsTheme {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) { FocusActiveScreen(0.6f, {}, {}) }
        }
    }

    @Test @Config(qualifiers = PHONE) fun gate() = render("gate") { Gate() }
    @Test @Config(qualifiers = LANDSCAPE) fun gateLandscape() = render("gate_landscape") { Gate() }

    @Test @Config(qualifiers = PHONE)
    fun timeUp() = render("time_up") { SettingsTheme { TimeUpScreen(5, {}, {}) } }

    private companion object {
        /** The preferences are a singleton which outlives the individual tests. */
        var preferencesInitialized = false

        const val PHONE = "w393dp-h852dp-xhdpi"
        const val SMALL = "w360dp-h640dp-xhdpi"
        const val TALL = "w393dp-h1700dp-xhdpi"
        const val LANDSCAPE = "w852dp-h393dp-land-xhdpi"
        const val TABLET = "w1280dp-h800dp-land-hdpi"
    }
}
