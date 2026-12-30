package org.prauga.equalizer.common

import org.junit.Assert.assertEquals
import org.junit.Test

class CurveGeometryTest {

    @Test
    fun `anything one band can do keeps the usual plot`() {
        assertEquals(13.5, CurveGeometry.displayRangeFor(0.0), 0.0)
        assertEquals(13.5, CurveGeometry.displayRangeFor(12.0), 0.0)
        assertEquals(listOf(9.0, 6.0, 3.0, 0.0, -3.0, -6.0, -9.0), CurveGeometry.dbLines(13.5))
    }

    @Test
    fun `a curve past one band's reach widens the plot to the next 6 dB step`() {
        assertEquals(19.5, CurveGeometry.displayRangeFor(17.1), 0.0)
        assertEquals(listOf(18.0, 12.0, 6.0, 0.0, -6.0, -12.0, -18.0), CurveGeometry.dbLines(19.5))
    }

    @Test
    fun `the plot stops widening at what a band and the preamp can reach together`() {
        assertEquals(25.5, CurveGeometry.displayRangeFor(40.0), 0.0)
    }
}
