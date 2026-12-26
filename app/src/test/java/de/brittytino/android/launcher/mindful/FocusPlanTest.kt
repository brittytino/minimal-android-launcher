package de.brittytino.android.launcher.mindful

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class FocusPlanTest {
    // a Monday
    private fun monday(hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 3, 2, hour, minute)

    @Test
    fun `days survive being stored`() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)
        assertEquals(days, FocusPlan.toDays(FocusPlan.toMask(days)))
        assertEquals(emptySet<DayOfWeek>(), FocusPlan.toDays(0))
    }

    @Test
    fun `finds the next start`() {
        val plan = FocusPlan(setOf(DayOfWeek.MONDAY), 9 * 60, 60)
        assertEquals(monday(9), plan.nextStart(monday(8)))
        assertEquals(monday(9).plusWeeks(1), plan.nextStart(monday(9)))
        assertNull(FocusPlan(emptySet(), 9 * 60, 60).nextStart(monday(8)))
    }

    @Test
    fun `runs from start to end`() {
        val plan = FocusPlan(setOf(DayOfWeek.MONDAY), 9 * 60, 60)
        assertNull(plan.currentStart(monday(8, 59)))
        assertEquals(monday(9), plan.currentStart(monday(9)))
        assertEquals(monday(9), plan.currentStart(monday(9, 59)))
        assertNull(plan.currentStart(monday(10)))
        assertNull(plan.currentStart(monday(9).plusDays(1)))
    }

    @Test
    fun `continues after midnight`() {
        val plan = FocusPlan(setOf(DayOfWeek.MONDAY), 23 * 60 + 30, 90)
        assertEquals(monday(23, 30), plan.currentStart(monday(0, 30).plusDays(1)))
        assertNull(plan.currentStart(monday(0, 30)))
    }
}
