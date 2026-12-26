package de.brittytino.android.launcher.data

import androidx.test.core.app.ApplicationProvider
import de.brittytino.android.launcher.data.FocusModeRepository.FocusState
import de.brittytino.android.launcher.game.FocusSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class FocusSessionControllerTest {
    // 1970-01-11, 08:30 UTC
    private var now = 10 * DAY + 8 * HOUR + 30 * MINUTE
    private val finished = mutableListOf<FocusSessionEntity>()
    private lateinit var controller: FocusSessionController
    private val state get() = controller.repository.focusState

    @Before
    fun setUp() {
        controller = newController()
    }

    private fun newController() = FocusSessionController(
        FocusModeRepository(ApplicationProvider.getApplicationContext()),
        onSessionFinished = { finished += it },
        clock = { now },
        zone = { ZoneOffset.UTC }
    )

    @Test
    fun `a timed session ends on its own`() {
        controller.start(25)
        now += 24 * MINUTE
        controller.tick()
        assertEquals(FocusState.ACTIVE, state)
        assertEquals(MINUTE, controller.remainingMillis())

        // noticed much later
        now += 5 * HOUR
        controller.tick()
        assertEquals(FocusState.INACTIVE, state)
        val session = finished.single()
        assertEquals(10L, session.epochDay)
        assertEquals(8 * 60 + 30, session.startMinuteOfDay)
        assertEquals(25, session.focusedMinutes)
        assertTrue(session.completed)
    }

    @Test
    fun `stopping a timed session early does not complete it`() {
        controller.start(25)
        now += 10 * MINUTE
        controller.stop()
        assertEquals(10, finished.single().focusedMinutes)
        assertFalse(finished.single().completed)
    }

    @Test
    fun `an open-ended session is completed whenever it is stopped`() {
        controller.start(0)
        now += 3 * HOUR
        controller.tick()
        assertEquals(FocusState.ACTIVE, state)
        assertNull(controller.remainingMillis())
        controller.stop()
        assertEquals(180, finished.single().focusedMinutes)
        assertTrue(finished.single().completed)
    }

    @Test
    fun `sessions below a minute are not recorded`() {
        controller.start(25)
        now += MINUTE - 1
        controller.stop()
        assertTrue(finished.isEmpty())
    }

    @Test
    fun `pauses extend a timed session`() {
        controller.start(25)
        now += 10 * MINUTE
        assertTrue(controller.pause())
        now += MINUTE
        controller.resume()
        assertEquals(FocusState.ACTIVE, state)
        assertEquals(10 * MINUTE, controller.focusedMillis())
        now += 14 * MINUTE
        controller.tick()
        assertEquals(FocusState.ACTIVE, state)
        now += MINUTE
        controller.tick()
        assertEquals(FocusState.INACTIVE, state)
    }

    @Test
    fun `a pause ends after two minutes even if nobody is watching`() {
        controller.start(0)
        controller.pause()
        now += 10 * MINUTE
        controller.tick()
        assertEquals(FocusState.ACTIVE, state)
        assertEquals(8 * MINUTE, controller.focusedMillis())
    }

    @Test
    fun `pauses have a cooldown`() {
        controller.start(0)
        controller.pause()
        controller.resume()
        assertFalse(controller.pause())
        now += FocusSessionController.PAUSE_COOLDOWN_MS
        assertTrue(controller.pause())
    }

    @Test
    fun `cancelling an unlock returns to the previous state`() {
        controller.start(0)
        controller.requestUnlock()
        assertEquals(FocusState.UNLOCK_PENDING, state)
        controller.cancelUnlock()
        assertEquals(FocusState.ACTIVE, state)

        controller.pause()
        controller.requestUnlock()
        now += MINUTE
        controller.cancelUnlock()
        assertEquals(FocusState.PAUSED, state)

        controller.requestUnlock()
        now += 5 * MINUTE
        controller.cancelUnlock()
        assertEquals("the pause expired in the meantime", FocusState.ACTIVE, state)
    }

    @Test
    fun `the session survives a restart of the process`() {
        controller.start(25)
        now += 10 * MINUTE
        controller = newController()
        assertEquals(15 * MINUTE, controller.remainingMillis())
    }

    private companion object {
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR
    }
}
