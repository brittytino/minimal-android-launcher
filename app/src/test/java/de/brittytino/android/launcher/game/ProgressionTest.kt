package de.brittytino.android.launcher.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    private val today = 20_000L

    private fun session(
        day: Long = today, planned: Int = 25, focused: Int = planned,
        completed: Boolean = true, start: Int = 12 * 60
    ) = FocusSessionEntity(
        epochDay = day, startMinuteOfDay = start,
        plannedMinutes = planned, focusedMinutes = focused, completed = completed
    )

    @Test
    fun `a new player starts at level one without XP`() {
        val state = Progression.compute(today, emptyList(), emptyList())
        assertEquals(0, state.totalXp)
        assertEquals(1, state.level)
        assertEquals(Rank.DRIFTER, state.rank)
        assertEquals(0, state.streak)
        assertEquals(7, state.week.size)
        assertEquals(3, state.missions.size)
    }

    @Test
    fun `opening apps never earns XP`() {
        val state = Progression.compute(today, emptyList(), listOf(DayActivity(today, 500, 0)))
        assertEquals(0, state.totalXp)
        assertEquals(500, state.todayOpens)
    }

    @Test
    fun `completed sessions are worth more than aborted ones`() {
        assertEquals(62, Progression.sessionXp(session()))
        assertEquals(50, Progression.sessionXp(session(planned = 0, focused = 25)))
        assertEquals(20, Progression.sessionXp(session(focused = 20, completed = false)))
    }

    @Test
    fun `a forgotten session is capped`() {
        assertEquals(
            Progression.MAX_REWARDED_SESSION_MINUTES * 2,
            Progression.sessionXp(session(planned = 0, focused = 5000))
        )
    }

    @Test
    fun `resisting can not be farmed`() {
        fun xp(resisted: Int) =
            Progression.compute(today, emptyList(), listOf(DayActivity(today, 0, resisted))).totalXp
        assertEquals(xp(Progression.MAX_REWARDED_RESISTS), xp(1000))
    }

    @Test
    fun `XP is split into levels without loss`() {
        val sessions = List(40) { session(day = today - it) }
        val state = Progression.compute(today, sessions, emptyList())
        val spent = (1 until state.level).sumOf(Progression::xpToAdvance)
        assertEquals(state.totalXp, spent + state.xpIntoLevel)
        assertTrue(state.xpIntoLevel < state.xpForNextLevel)
        assertTrue(state.levelProgress in 0f..1f)
    }

    @Test
    fun `an unfinished day does not break the streak`() {
        val sessions = (1L..3L).map { session(day = today - it) }
        assertEquals(3, Progression.compute(today, sessions, emptyList()).streak)
        assertEquals(4, Progression.compute(today, sessions + session(), emptyList()).streak)
    }

    @Test
    fun `a missed day breaks the streak but not the record`() {
        val sessions = (2L..6L).map { session(day = today - it) }
        val state = Progression.compute(today, sessions, emptyList())
        assertEquals(0, state.streak)
        assertEquals(5, state.bestStreak)
    }

    @Test
    fun `days below the goal do not count towards the streak`() {
        val state = Progression.compute(today, listOf(session(planned = 10)), emptyList())
        assertEquals(0, state.streak)
        assertEquals(10, state.todayMinutes)
    }

    @Test
    fun `missions are stable within a day and completed by progress`() {
        assertEquals(Progression.missionsFor(today), Progression.missionsFor(today))
        val before = Progression.compute(today, emptyList(), emptyList())
        assertFalse(before.missions.any { it.completed })
        val after = Progression.compute(
            today,
            List(3) { session(planned = 60, start = 8 * 60) },
            listOf(DayActivity(today, 0, 5))
        )
        assertEquals(3, after.missionsCompleted)
    }

    @Test
    fun `badges are never reported above their target`() {
        val state = Progression.compute(today, List(100) { session(day = today - it) }, emptyList())
        assertTrue(state.badges.all { it.current <= it.badge.target })
        assertTrue(state.badges.single { it.badge == Badge.STREAK_MONTH }.unlocked)
        assertFalse(state.badges.single { it.badge == Badge.RESIST_FIFTY }.unlocked)
    }
}
