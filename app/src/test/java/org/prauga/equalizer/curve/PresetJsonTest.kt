package org.prauga.equalizer.curve

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.prauga.equalizer.core.model.EqMode
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.Preset

class PresetJsonTest {

    private val preset =
        Preset(
            id = "a1",
            name = "Warm",
            mode = EqMode.ADVANCED,
            preampDb = -3.0,
            gains = mapOf(63.0 to 4.0, 8_000.0 to -2.5),
        )

    @Test
    fun `a preset survives a round trip`() {
        assertEquals(preset, PresetJson.decodeFromString(PresetJson.encodeToString(preset)))
    }

    @Test
    fun `text that is not JSON is refused`() {
        assertNull(PresetJson.decodeFromString("Preamp: -6 dB"))
    }

    @Test
    fun `a preset without a name is refused`() {
        assertNull(PresetJson.decodeFromString("""{"name":"  ","gains":{}}"""))
    }

    @Test
    fun `another app's file is refused`() {
        assertNull(PresetJson.decodeFromString("""{"kind":"other","name":"X"}"""))
    }

    @Test
    fun `a file from a newer version is refused rather than misread`() {
        assertNull(PresetJson.decodeFromString("""{"kind":"pvot-preset","version":2,"name":"X"}"""))
    }

    @Test
    fun `missing fields fall back to defaults`() {
        val decoded = requireNotNull(PresetJson.decodeFromString("""{"name":"Bare"}"""))
        assertEquals(EqMode.SIMPLE, decoded.mode)
        assertEquals(0.0, decoded.preampDb, 0.0)
        assertEquals(emptyMap<Double, Double>(), decoded.gains)
    }

    @Test
    fun `out-of-range values are clamped and nonsense dropped`() {
        val decoded =
            requireNotNull(
                PresetJson.decodeFromString(
                    """{"name":"Loud","preamp":99,"gains":{"100":40,"-5":3,"abc":1,"200":"x"}}"""
                )
            )
        assertEquals(EqProfile.MAX_PREAMP_DB, decoded.preampDb, 0.0)
        assertEquals(mapOf(100.0 to EqProfile.MAX_GAIN_DB, 200.0 to 0.0), decoded.gains)
    }

    @Test
    fun `a long name is cut to the limit`() {
        val name = "n".repeat(Preset.MAX_NAME_LENGTH + 10)
        val decoded = requireNotNull(PresetJson.decodeFromString("""{"name":"$name"}"""))
        assertEquals(Preset.MAX_NAME_LENGTH, decoded.name.length)
    }
}
