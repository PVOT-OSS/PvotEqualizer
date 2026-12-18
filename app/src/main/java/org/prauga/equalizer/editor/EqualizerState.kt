package org.prauga.equalizer.editor

import org.prauga.equalizer.audio.EngineStatus
import org.prauga.equalizer.audio.OutputRoute
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.ParametricBand
import org.prauga.equalizer.core.model.Preset
import org.prauga.equalizer.curve.BuiltInCurve
import org.prauga.equalizer.curve.UndoAction

/**
 * @param heardDb What is heard at the selected band's frequency, which is where its handle sits
 * @param clippingDb How far the curve peaks above full scale; 0 when it does not
 * @param preset The preset the curve came from, until it is edited by hand
 * @param unsharedPlayback Music is playing but no app has shared a session to attach to
 * @param notificationsShown Whether the service's notification can be seen
 */
data class EqualizerState(
    val engine: EngineStatus,
    val profile: EqProfile,
    val selectedBand: ParametricBand,
    val heardDb: Double,
    val clippingDb: Double,
    val preset: PresetLabel?,
    val presets: List<Preset>,
    val undo: UndoAction?,
    val outputRoute: OutputRoute,
    val unsharedPlayback: Boolean,
    val notificationsShown: Boolean,
    val previewPlaying: Boolean,
    val showIntro: Boolean,
) {
    sealed interface PresetLabel {
        data class BuiltIn(val curve: BuiltInCurve) : PresetLabel

        data class Saved(val name: String) : PresetLabel
    }
}
