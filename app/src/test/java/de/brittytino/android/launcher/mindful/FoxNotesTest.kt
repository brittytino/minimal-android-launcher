package de.brittytino.android.launcher.mindful

import de.brittytino.android.launcher.game.PlayerState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class FoxNotesTest {
    @Test
    fun `the note fits the day`() {
        assertEquals(EveningNote.TOGETHER, EveningNote.choose(PlayerState(todayMinutes = 25, todayResisted = 2)))
        assertEquals(EveningNote.STRONG, EveningNote.choose(PlayerState(todayResisted = 2)))
        assertEquals(EveningNote.TOMORROW, EveningNote.choose(PlayerState(todayOpens = 200)))
    }

    @Test
    fun `one note each evening`() {
        val zone = ZoneId.of("Europe/Berlin")
        val noon = ZonedDateTime.of(2026, 3, 28, 12, 0, 0, 0, zone)
        val first = FoxNotes.nextEvening(noon)
        assertEquals(noon.withHour(20).withMinute(30), first)
        // also when the clocks change in between
        assertEquals(first.plusDays(1), FoxNotes.nextEvening(first))
        assertEquals(20, FoxNotes.nextEvening(first).hour)
    }
}
