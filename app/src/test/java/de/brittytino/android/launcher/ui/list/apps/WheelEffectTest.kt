package de.brittytino.android.launcher.ui.list.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class WheelEffectTest {
    @Test
    fun `rows are flat in the middle and turned at the edges`() {
        assertEquals(0f, WheelEffect.turnAt(0f), 0f)
        assertEquals(0f, WheelEffect.turnAt(-0.5f), 0f)
        assertEquals(1f, WheelEffect.turnAt(1f), 0f)
        assertEquals(-1f, WheelEffect.turnAt(-1f), 0f)
        assertEquals("rows which are partly outside", 1f, WheelEffect.turnAt(1.4f), 0f)
    }
}
