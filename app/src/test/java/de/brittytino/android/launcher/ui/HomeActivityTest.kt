package de.brittytino.android.launcher.ui

import android.view.View
import androidx.test.core.app.ApplicationProvider
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.data.FocusModeRepository.FocusState
import de.brittytino.android.launcher.preferences.LauncherPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import androidx.core.content.edit
import de.brittytino.android.launcher.preferences.legacy.KEY_WALLPAPER_REPLACED
import org.robolectric.shadows.ShadowDialog
import org.robolectric.Shadows.shadowOf
import android.os.Looper
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Starts the real home screen, with everything it consists of. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class HomeActivityTest {
    private val app: Application = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        LauncherPreferences.internal().started(true)
        app.focusController.repository.focusState = FocusState.INACTIVE
    }

    private fun sessionHeader(activity: HomeActivity) =
        activity.findViewById<View>(R.id.focus_clock_layout).visibility

    @Test
    fun `follows the focus session`() {
        // closed again, otherwise its animations keep the other tests from ever becoming idle
        Robolectric.buildActivity(HomeActivity::class.java).use { controller ->
            controller.setup()
            assertEquals(View.GONE, sessionHeader(controller.get()))
            assertNull("only after an update", ShadowDialog.getLatestDialog())

            controller.pause()
            app.focusController.start(25)
            controller.resume()
            assertEquals(View.VISIBLE, sessionHeader(controller.get()))

            controller.pause()
            app.focusController.stop()
            controller.resume()
            assertEquals(View.GONE, sessionHeader(controller.get()))

            controller.pause()
            val preferences = LauncherPreferences.getSharedPreferences()
            preferences.edit { putBoolean(KEY_WALLPAPER_REPLACED, true) }
            controller.resume()
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1))
            assertTrue("offers to choose a wallpaper", ShadowDialog.getLatestDialog().isShowing)
            assertTrue("once", !preferences.contains(KEY_WALLPAPER_REPLACED))
            controller.pause().stop()
        }
    }
}
