package org.prauga.equalizer.editor

import org.prauga.equalizer.core.model.Preset
import org.prauga.equalizer.curve.BuiltInCurve

sealed interface EqualizerEvent {
    data class SetPower(val on: Boolean) : EqualizerEvent

    data object TogglePreview : EqualizerEvent

    data object StopPreview : EqualizerEvent

    data class SelectBand(val bandId: Int) : EqualizerEvent

    /** Sets what is heard at the band's frequency. */
    data class SetBandGain(val bandId: Int, val targetDb: Double) : EqualizerEvent

    data class ResetBand(val bandId: Int) : EqualizerEvent

    data class SetPreamp(val preampDb: Double) : EqualizerEvent

    /** Lowers the preamp just enough that the curve no longer clips. */
    data object FixClipping : EqualizerEvent

    data class ApplyBuiltIn(val curve: BuiltInCurve) : EqualizerEvent

    data class ApplyPreset(val preset: Preset) : EqualizerEvent

    data object Undo : EqualizerEvent

    data object DismissIntro : EqualizerEvent

    /** Switches to the whole-output mode for an app that never shares its session. */
    data object TryAllApps : EqualizerEvent

    /** The screen came back; the user may have changed notification settings meanwhile. */
    data object Resumed : EqualizerEvent
}
