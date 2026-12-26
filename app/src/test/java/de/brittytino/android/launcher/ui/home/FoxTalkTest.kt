package de.brittytino.android.launcher.ui.home

import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.game.PlayerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FoxTalkTest {
    private val hour = 3_600_000L

    private fun choose(at: Int, battery: Int? = 80, alarmIn: Long? = null, day: Int = 3) =
        FoxTalk.choose(
            LocalDateTime.of(2026, 5, day, at, 0), 0, PlayerState(), battery, alarmIn?.times(hour)
        )

    @Test
    fun `a low battery is the most important`() {
        assertEquals(FoxLine.Battery(9), choose(22, battery = 9, alarmIn = 8))
        assertTrue(choose(12, battery = null) is FoxLine.Greeting)
    }

    @Test
    fun `mentions the alarm only before going to bed`() {
        assertEquals(FoxLine.Alarm(8 * hour), choose(22, alarmIn = 8))
        assertTrue(choose(12, alarmIn = 8) is FoxLine.Greeting)
        assertTrue(choose(22, alarmIn = 40) is FoxLine.Greeting)
    }

    @Test
    fun `greets according to the time of the day`() {
        val greetings = listOf(7, 13, 18, 23, 3).map { (choose(it) as FoxLine.Greeting).greetings }
        assertEquals(
            listOf(
                R.array.fox_morning, R.array.fox_day, R.array.fox_evening,
                R.array.fox_night, R.array.fox_night
            ), greetings
        )
    }

    @Test
    fun `says the same thing all day long`() {
        assertEquals(choose(12), choose(14))
        assertTrue(choose(12) != choose(12, day = 4))
    }
}
