package org.prauga.equalizer.core.dsp

import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.equalizer.core.model.EqBands
import org.prauga.equalizer.core.model.EqMode

class ProfileResponseTest {

    @Test
    fun `a flat profile peaks at its preamp`() {
        val profile = EqBands.profile(EqMode.SIMPLE, preampDb = -4.0)
        assertEquals(-4.0, ProfileResponse(profile, DEFAULT_SAMPLE_RATE_HZ).peakDb(), 0.001)
    }

    @Test
    fun `a boost shows up in the peak`() {
        val flat = EqBands.profile(EqMode.ADVANCED, preampDb = -2.0)
        val boosted =
            flat.copy(bands = flat.bands.map { if (it.id == 5) it.copy(gainDb = 6.0) else it })
        assertEquals(4.0, ProfileResponse(boosted, DEFAULT_SAMPLE_RATE_HZ).peakDb(), 0.1)
    }

    @Test
    fun `the range spans the deepest cut and the highest boost`() {
        val flat = EqBands.profile(EqMode.ADVANCED)
        val shaped =
            flat.copy(
                bands =
                    flat.bands.map {
                        when (it.id) {
                            2 -> it.copy(gainDb = 6.0)
                            7 -> it.copy(gainDb = -9.0)
                            else -> it
                        }
                    }
            )
        val range = ProfileResponse(shaped, DEFAULT_SAMPLE_RATE_HZ).rangeDb()
        assertEquals(-9.0, range.start, 0.2)
        assertEquals(6.0, range.endInclusive, 0.2)
    }
}
