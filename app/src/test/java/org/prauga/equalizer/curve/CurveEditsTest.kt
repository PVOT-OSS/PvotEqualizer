package org.prauga.equalizer.curve

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.prauga.equalizer.core.model.EqBands
import org.prauga.equalizer.core.model.EqMode
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.Preset

class CurveEditsTest {

    private val state =
        CurveState(
            mode = EqMode.SIMPLE,
            profiles = EqMode.entries.associateWith { EqBands.profile(it) },
            presets = emptyList(),
        )

    private fun preset(id: String, name: String, mode: EqMode = EqMode.SIMPLE) =
        Preset(id = id, name = name, mode = mode, preampDb = -1.0, gains = mapOf(31.5 to 3.0))

    @Test
    fun `a hand edit forgets where the curve came from`() {
        val applied = state.after(CurveEdit.ApplyBuiltIn(BuiltInCurve.BASS))
        assertEquals(CurveSource.BuiltIn(BuiltInCurve.BASS), applied.source)
        assertNull(applied.after(CurveEdit.BandGain(bandId = 0, targetDb = 2.0)).source)
    }

    @Test
    fun `applying a preset from the other grid switches grids and keeps its name there only`() {
        val advanced = preset("a", "Ten", EqMode.ADVANCED)
        val applied = state.after(CurveEdit.ApplyPreset(advanced))
        assertEquals(EqMode.ADVANCED, applied.mode)
        assertEquals(CurveSource.Saved("a"), applied.source)
        assertNull(applied.copy(mode = EqMode.SIMPLE).source)
        assertEquals(state.profiles[EqMode.SIMPLE], applied.profiles[EqMode.SIMPLE])
    }

    @Test
    fun `the preamp is clamped`() {
        val loud = state.after(CurveEdit.Preamp(40.0))
        assertEquals(EqProfile.MAX_PREAMP_DB, loud.profile.preampDb, 0.0)
    }

    @Test
    fun `saving names the curve after the new preset`() {
        val saved = state.after(CurveEdit.SavePreset("  Mine "))
        val preset = saved.presets.single()
        assertEquals("Mine", preset.name)
        assertEquals(CurveSource.Saved(preset.id), saved.source)
    }

    @Test
    fun `a blank name saves or renames nothing`() {
        assertSame(state, state.after(CurveEdit.SavePreset("   ")))
        val withOne = state.copy(presets = listOf(preset("a", "One")))
        assertSame(withOne, withOne.after(CurveEdit.RenamePreset("a", " ")))
    }

    @Test
    fun `deleting the applied preset leaves the curve as custom`() {
        val withOne = state.copy(presets = listOf(preset("a", "One")))
        val applied = withOne.after(CurveEdit.ApplyPreset(withOne.presets.single()))
        val deleted = applied.after(CurveEdit.DeletePreset("a"))
        assertEquals(emptyList<Preset>(), deleted.presets)
        assertNull(deleted.source)
    }

    @Test
    fun `importing the same preset twice keeps both apart`() {
        val once = state.after(CurveEdit.Import(preset("a", "Shared")))
        val twice = once.after(CurveEdit.Import(preset("a", "Shared")))
        assertEquals(listOf("Shared", "Shared 2"), twice.presets.map { it.name })
        assertNotEquals(twice.presets[0].id, twice.presets[1].id)
    }

    @Test
    fun `unique names take the first free number`() {
        val taken = state.copy(presets = listOf(preset("a", "X"), preset("b", "X 2")))
        assertEquals("X 3", taken.uniqueName("X"))
        assertEquals("Y", taken.uniqueName("Y"))
    }

    @Test
    fun `editing a preset's curve leaves the live curve alone`() {
        val withOne = state.copy(presets = listOf(preset("a", "One")))
        val flat = EqBands.profile(EqMode.SIMPLE)
        val edited =
            withOne.after(
                CurveEdit.UpdatePresetCurve(
                    "a",
                    flat.copy(preampDb = -4.0, bands = flat.bands.map { it.copy(gainDb = 1.0) }),
                )
            )
        assertEquals(-4.0, edited.presets.single().preampDb, 0.0)
        assertEquals(EqBands.SIMPLE.associateWith { 1.0 }, edited.presets.single().gains)
        assertEquals(withOne.profile, edited.profile)
    }

    @Test
    fun `a built-in curve keeps its gains inside the editor's range`() {
        val bass = state.after(CurveEdit.ApplyBuiltIn(BuiltInCurve.BASS))
        assertEquals(6.0, bass.profile.bands.first().gainDb, 0.0)
        assertEquals(BuiltInCurve.BASS.preampDb, bass.profile.preampDb, 0.0)
    }
}
