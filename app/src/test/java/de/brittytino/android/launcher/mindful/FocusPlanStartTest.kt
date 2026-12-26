package de.brittytino.android.launcher.mindful

import androidx.test.core.app.ApplicationProvider
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.data.FocusModeRepository.FocusState
import de.brittytino.android.launcher.preferences.LauncherPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class FocusPlanStartTest {
    private fun monday(hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 3, 2, hour, minute)

    @Test
    fun `starts once and only for the time which is left`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        LauncherPreferences.mindful().run {
            planDays(FocusPlan.toMask(setOf(DayOfWeek.MONDAY)))
            planStart(9 * 60)
            planMinutes(60)
        }
        val repository = app.focusController.repository
        assertNull("disabled", FocusPlan.startIfDue(app, monday(9)))

        LauncherPreferences.mindful().planEnabled(true)
        assertEquals(50, FocusPlan.startIfDue(app, monday(9, 10)))
        assertEquals(FocusState.ACTIVE, repository.focusState)

        app.focusController.stop()
        assertNull("the user has ended it", FocusPlan.startIfDue(app, monday(9, 20)))
        assertEquals(FocusState.INACTIVE, repository.focusState)
    }
}
