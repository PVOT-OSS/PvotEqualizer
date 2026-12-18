package org.prauga.equalizer.presets

import android.net.Uri
import org.prauga.equalizer.core.model.Preset
import org.prauga.equalizer.curve.BuiltInCurve

sealed interface PresetsEvent {
    data class ApplyBuiltIn(val curve: BuiltInCurve) : PresetsEvent

    data class Apply(val preset: Preset) : PresetsEvent

    /** Saves the live curve as a new preset. */
    data class Save(val name: String) : PresetsEvent

    data class Rename(val id: String, val name: String) : PresetsEvent

    data class Delete(val id: String) : PresetsEvent

    data object Undo : PresetsEvent

    /** @param fallbackName What to call a curve whose file carries no name */
    data class ImportFile(val uri: Uri, val fallbackName: String) : PresetsEvent

    /** @param fallbackName What to call a curve whose text carries no name */
    data class ImportText(val text: String, val fallbackName: String) : PresetsEvent

    data class Share(val preset: Preset) : PresetsEvent

    data class EditCurve(val preset: Preset) : PresetsEvent

    /** Events from the preset curve editor. */
    sealed interface Editor : PresetsEvent {
        data class SelectBand(val bandId: Int) : Editor

        data class SetBandGain(val bandId: Int, val targetDb: Double) : Editor

        data class ResetBand(val bandId: Int) : Editor

        data class SetPreamp(val preampDb: Double) : Editor

        data object Save : Editor

        data object Cancel : Editor
    }
}
