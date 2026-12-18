package org.prauga.equalizer.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PresetTest {

    private fun preset(gains: Map<Double, Double>, preampDb: Double = 0.0) =
        Preset(id = "id", name = "name", mode = EqMode.SIMPLE, preampDb = preampDb, gains = gains)

    @Test
    fun `an exact frequency gives its own gain`() {
        assertEquals(4.0, preset(mapOf(110.0 to 4.0)).gainFor(110.0), 0.0)
    }

    @Test
    fun `a nearby frequency takes the nearest saved gain`() {
        assertEquals(4.0, preset(mapOf(125.0 to 4.0)).gainFor(110.0), 0.0)
    }

    @Test
    fun `a distant frequency stays flat`() {
        assertEquals(0.0, preset(mapOf(1_000.0 to 4.0)).gainFor(110.0), 0.0)
    }

    @Test
    fun `an empty preset is flat everywhere`() {
        assertEquals(0.0, preset(emptyMap()).gainFor(110.0), 0.0)
    }

    @Test
    fun `a preset carried across grids keeps the gains that line up`() {
        val profile = preset(mapOf(31.5 to 3.0, 16_000.0 to -2.0)).toProfile()
        assertEquals(3.0, profile.bands.first().gainDb, 0.0)
        assertEquals(-2.0, profile.bands.last().gainDb, 0.0)
    }

    @Test
    fun `an out-of-range preamp is clamped`() {
        assertEquals(
            EqProfile.MIN_PREAMP_DB,
            preset(emptyMap(), preampDb = -40.0).toProfile().preampDb,
            0.0,
        )
    }

    @Test
    fun `saving a profile keeps only the bands that are not flat`() {
        val flat = EqBands.profile(EqMode.ADVANCED)
        val profile =
            flat.copy(bands = flat.bands.map { if (it.id == 2) it.copy(gainDb = 5.0) else it })
        val saved = Preset.from("  Mine  ", profile, EqMode.ADVANCED)
        assertEquals("Mine", saved.name)
        assertEquals(mapOf(EqBands.ALL[2] to 5.0), saved.gains)
    }
}
