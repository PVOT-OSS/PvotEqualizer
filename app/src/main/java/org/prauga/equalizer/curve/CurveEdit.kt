package org.prauga.equalizer.curve

import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.Preset

/** A change to [CurveState]; see [after] for what each one does. */
sealed interface CurveEdit {
    /** The undo bar entry this change offers, if it is one the user may not have meant. */
    val undoAction: UndoAction?
        get() = null

    /** Sets what is heard at a band's frequency, which is where its handle sits. */
    data class BandGain(val bandId: Int, val targetDb: Double) : CurveEdit

    data class ResetBand(val bandId: Int) : CurveEdit {
        override val undoAction = UndoAction.BAND_RESET
    }

    data class Preamp(val preampDb: Double) : CurveEdit

    data class ApplyBuiltIn(val curve: BuiltInCurve) : CurveEdit {
        override val undoAction = UndoAction.PRESET_APPLIED
    }

    /** Applies a preset on its own grid, switching to that grid if needed. */
    data class ApplyPreset(val preset: Preset) : CurveEdit {
        override val undoAction = UndoAction.PRESET_APPLIED
    }

    /** Saves the current curve as a new preset; a blank name changes nothing. */
    data class SavePreset(val name: String) : CurveEdit

    /** A blank name changes nothing. */
    data class RenamePreset(val id: String, val name: String) : CurveEdit

    data class DeletePreset(val id: String) : CurveEdit {
        override val undoAction = UndoAction.PRESET_DELETED
    }

    /** Replaces a preset's curve with an edited copy, leaving the live curve alone. */
    data class UpdatePresetCurve(val id: String, val profile: EqProfile) : CurveEdit

    /**
     * Adds an imported preset. One imported twice gets a fresh id, so editing one copy never
     * touches the other, and a numbered name, so the two can be told apart.
     */
    data class Import(val preset: Preset) : CurveEdit
}
