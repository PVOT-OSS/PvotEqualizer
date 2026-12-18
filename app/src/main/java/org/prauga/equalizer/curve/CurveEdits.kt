package org.prauga.equalizer.curve

import java.util.UUID
import org.prauga.equalizer.core.dsp.withTargetGain
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.Preset

/** This state with [edit] applied. */
fun CurveState.after(edit: CurveEdit): CurveState =
    when (edit) {
        is CurveEdit.BandGain -> edited(profile.withTargetGain(edit.bandId, edit.targetDb))
        is CurveEdit.ResetBand -> edited(profile.withTargetGain(edit.bandId, 0.0))
        is CurveEdit.Preamp -> edited(profile.copy(preampDb = edit.preampDb.coerceIn(PREAMP)))
        is CurveEdit.ApplyBuiltIn -> withBuiltIn(edit.curve)
        is CurveEdit.ApplyPreset ->
            copy(
                mode = edit.preset.mode,
                profiles = profiles + (edit.preset.mode to edit.preset.toProfile()),
                sources = sources + (edit.preset.mode to CurveSource.Saved(edit.preset.id)),
            )
        is CurveEdit.SavePreset -> withNewPreset(edit.name)
        is CurveEdit.RenamePreset -> withRenamedPreset(edit.id, edit.name)
        is CurveEdit.DeletePreset ->
            copy(
                presets = presets.filterNot { it.id == edit.id },
                sources = sources.filterValues { it != CurveSource.Saved(edit.id) },
            )
        is CurveEdit.UpdatePresetCurve -> withPresetCurve(edit.id, edit.profile)
        is CurveEdit.Import -> withImported(edit.preset)
    }

/** [base], or [base] with the first free number after it. */
fun CurveState.uniqueName(base: String): String {
    val taken = presets.mapTo(HashSet()) { it.name }
    if (base !in taken) return base
    return generateSequence(2) { it + 1 }.map { "$base $it" }.first { it !in taken }
}

private fun CurveState.withBuiltIn(curve: BuiltInCurve): CurveState =
    copy(
        profiles =
            profiles +
                (mode to
                    profile.copy(
                        preampDb = curve.preampDb.coerceIn(PREAMP),
                        bands =
                            profile.bands.map {
                                it.copy(gainDb = curve.gainAt(it.frequencyHz).coerceIn(GAIN))
                            },
                    )),
        sources = sources + (mode to CurveSource.BuiltIn(curve)),
    )

private fun CurveState.withNewPreset(name: String): CurveState {
    val trimmed = name.trim().take(Preset.MAX_NAME_LENGTH)
    if (trimmed.isEmpty()) return this
    val preset = Preset.from(uniqueName(trimmed), profile, mode)
    return copy(
        presets = presets + preset,
        sources = sources + (mode to CurveSource.Saved(preset.id)),
    )
}

private fun CurveState.withRenamedPreset(id: String, name: String): CurveState {
    val trimmed = name.trim().take(Preset.MAX_NAME_LENGTH)
    if (trimmed.isEmpty()) return this
    return copy(presets = presets.map { if (it.id == id) it.copy(name = trimmed) else it })
}

private fun CurveState.withPresetCurve(id: String, edited: EqProfile): CurveState =
    copy(
        presets =
            presets.map { preset ->
                if (preset.id != id) {
                    preset
                } else {
                    preset.copy(
                        preampDb = edited.preampDb,
                        gains =
                            edited.bands
                                .filter { it.gainDb != 0.0 }
                                .associate { it.frequencyHz to it.gainDb },
                    )
                }
            }
    )

private fun CurveState.withImported(preset: Preset): CurveState {
    val id = if (presets.any { it.id == preset.id }) UUID.randomUUID().toString() else preset.id
    return copy(presets = presets + preset.copy(id = id, name = uniqueName(preset.name)))
}

/** The curve no longer matches where it came from once edited by hand. */
private fun CurveState.edited(edited: EqProfile): CurveState =
    copy(profiles = profiles + (mode to edited), sources = sources - mode)

private val GAIN = EqProfile.MIN_GAIN_DB..EqProfile.MAX_GAIN_DB
private val PREAMP = EqProfile.MIN_PREAMP_DB..EqProfile.MAX_PREAMP_DB
