package org.prauga.equalizer.common

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun `gains carry an explicit sign`() {
        assertEquals("+3.0", formatDb(3.0, Locale.US))
        assertEquals("-1.5", formatDb(-1.5, Locale.US))
    }

    @Test
    fun `a gain a rounding error from zero reads as zero`() {
        assertEquals("+0.0", formatDb(-0.04, Locale.US))
    }

    @Test
    fun `numbers follow the locale's decimal separator`() {
        assertEquals("+2,5", formatDb(2.5, Locale.GERMANY))
        assertEquals("2,5", frequencyNumber(2_500.0, Locale.GERMANY))
    }

    @Test
    fun `whole frequencies stay whole`() {
        assertEquals("63", frequencyNumber(63.0, Locale.US))
        assertEquals("16", frequencyNumber(16_000.0, Locale.US))
        assertEquals("31.5", frequencyNumber(31.5, Locale.US))
    }
}
