package de.brittytino.android.launcher.mindful

import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchGuardTest {
    @Test
    fun `the delay grows with every visit up to a limit`() {
        assertEquals(10, LaunchGuard.escalate(10, opensToday = 0))
        assertEquals(16, LaunchGuard.escalate(10, opensToday = 3))
        assertEquals(40, LaunchGuard.escalate(10, opensToday = 15))
        assertEquals(40, LaunchGuard.escalate(10, opensToday = 1000))
    }
}
