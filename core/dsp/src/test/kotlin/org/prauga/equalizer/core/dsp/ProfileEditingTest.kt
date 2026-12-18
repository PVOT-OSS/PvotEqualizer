package org.prauga.equalizer.core.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.prauga.equalizer.core.model.EqBands
import org.prauga.equalizer.core.model.EqMode
import org.prauga.equalizer.core.model.EqProfile

class ProfileEditingTest {

    private val flat = EqBands.profile(EqMode.ADVANCED)

    private fun heard(profile: EqProfile, bandId: Int): Double =
        ProfileResponse(profile, DEFAULT_SAMPLE_RATE_HZ)
            .dbAt(profile.bands.first { it.id == bandId }.frequencyHz)

    @Test
    fun `the band's frequency then sounds at the target`() {
        val edited = flat.withTargetGain(bandId = 4, targetDb = 6.0)
        assertEquals(6.0, heard(edited, 4), 0.01)
    }

    @Test
    fun `the neighbours' overlap is subtracted from the stored gain`() {
        val lifted = flat.withTargetGain(bandId = 3, targetDb = 6.0)
        val edited = lifted.withTargetGain(bandId = 4, targetDb = 6.0)
        assertEquals(6.0, heard(edited, 4), 0.01)
        assertTrue(edited.bands.first { it.id == 4 }.gainDb < 6.0)
    }

    @Test
    fun `the stored gain is clamped to the editor's range`() {
        val edited = flat.withTargetGain(bandId = 4, targetDb = 40.0)
        assertEquals(EqProfile.MAX_GAIN_DB, edited.bands.first { it.id == 4 }.gainDb, 0.0)
    }

    @Test
    fun `an unknown band leaves the profile alone`() {
        assertSame(flat, flat.withTargetGain(bandId = 99, targetDb = 6.0))
    }
}
