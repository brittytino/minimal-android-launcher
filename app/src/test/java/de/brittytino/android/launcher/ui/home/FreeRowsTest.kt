package de.brittytino.android.launcher.ui.home

import de.brittytino.android.launcher.widgets.WidgetPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FreeRowsTest {
    private fun widget(y: Int, height: Int) = WidgetPosition(0, y.toShort(), 12, height.toShort())

    @Test
    fun `an empty home screen is completely available`() =
        assertEquals(0..11, freeRows(emptyList()))

    @Test
    fun `the largest gap is used`() {
        assertEquals(4..11, freeRows(listOf(widget(1, 3))))
        assertEquals(3..8, freeRows(listOf(widget(0, 3), widget(9, 3))))
        assertEquals(0..5, freeRows(listOf(widget(6, 6))))
    }

    @Test
    fun `small gaps are left alone`() =
        assertNull(freeRows(listOf(widget(0, 3), widget(7, 2))))
}
