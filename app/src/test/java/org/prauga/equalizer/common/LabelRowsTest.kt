package org.prauga.equalizer.common

import org.junit.Assert.assertEquals
import org.junit.Test

class LabelRowsTest {

    @Test
    fun `labels with room share the first row`() {
        val rows =
            assignLabelRows(
                listOf(10f, 50f, 90f),
                listOf(20f, 20f, 20f),
                rows = 2,
                gap = 5f,
                keep = null,
            )
        assertEquals(listOf(0, 0, 0), rows)
    }

    @Test
    fun `a crowded label drops to the next row`() {
        val rows =
            assignLabelRows(
                listOf(10f, 25f, 40f),
                listOf(20f, 20f, 20f),
                rows = 2,
                gap = 5f,
                keep = null,
            )
        assertEquals(listOf(0, 1, 0), rows)
    }

    @Test
    fun `a label with no room is dropped unless it is kept`() {
        val centres = listOf(10f, 12f, 14f)
        val widths = listOf(20f, 20f, 20f)
        assertEquals(
            listOf(0, 1, null),
            assignLabelRows(centres, widths, rows = 2, gap = 5f, keep = null),
        )
        assertEquals(
            listOf(0, 1, 0),
            assignLabelRows(centres, widths, rows = 2, gap = 5f, keep = 2),
        )
    }

    @Test
    fun `labels are placed left to right whatever their band order`() {
        val rows =
            assignLabelRows(listOf(90f, 10f), listOf(20f, 20f), rows = 1, gap = 5f, keep = null)
        assertEquals(listOf(0, 0), rows)
    }
}
