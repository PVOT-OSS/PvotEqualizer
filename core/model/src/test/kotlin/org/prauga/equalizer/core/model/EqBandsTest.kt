package org.prauga.equalizer.core.model

import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqBandsTest {

    @Test
    fun `each mode offers its own grid`() {
        assertEquals(EqBands.SIMPLE, EqBands.profile(EqMode.SIMPLE).bands.map { it.frequencyHz })
        assertEquals(EqBands.ALL, EqBands.profile(EqMode.ADVANCED).bands.map { it.frequencyHz })
    }

    @Test
    fun `octave-spaced bands get the octave-wide Q`() {
        // Band edges at the geometric means of octave neighbours span one octave: Q = sqrt(2).
        assertEquals(sqrt(2.0), EqBands.qFor(EqBands.ALL, 4), 0.001)
    }

    @Test
    fun `an edge band mirrors its only neighbour`() {
        assertEquals(sqrt(2.0), EqBands.qFor(EqBands.ALL, 0), 0.001)
        assertEquals(sqrt(2.0), EqBands.qFor(EqBands.ALL, EqBands.ALL.lastIndex), 0.001)
    }

    @Test
    fun `Q stays inside the editor's range`() {
        val crowded = listOf(1_000.0, 1_001.0, 1_002.0)
        assertTrue(EqBands.qFor(crowded, 1) <= EqProfile.MAX_Q)
    }

    @Test
    fun `a new profile is flat at the given preamp`() {
        val profile = EqBands.profile(EqMode.SIMPLE, preampDb = -3.0)
        assertEquals(-3.0, profile.preampDb, 0.0)
        assertTrue(profile.bands.all { it.gainDb == 0.0 })
    }
}
