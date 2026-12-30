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
 * @param heardRange What the selected band can make heard there: its own gain range, shifted by
 *   what its neighbours and the preamp add at that frequency
 * @param clippingDb How far the curve peaks above full scale; 0 when it does not
 * @param preset The preset the curve came from, until it is edited by hand
 * @param musicPlaying Whether any app is playing music, shared or not; checked only while the
 *   equalizer is on
 * @param attachedApps The names of the apps whose sessions the engine is attached to
 * @param notificationsShown Whether the service's notification can be seen
 */
data class EqualizerState(
    val engine: EngineStatus,
    val profile: EqProfile,
    val selectedBand: ParametricBand,
    val heardDb: Double,
    val heardRange: ClosedFloatingPointRange<Double>,
    val clippingDb: Double,
    val preset: PresetLabel?,
    val presets: List<Preset>,
    val undo: UndoAction?,
    val outputRoute: OutputRoute,
    val musicPlaying: Boolean,
    val attachedApps: List<String>,
    val notificationsShown: Boolean,
    val previewPlaying: Boolean,
    val showIntro: Boolean,
) {
    sealed interface PresetLabel {
        data class BuiltIn(val curve: BuiltInCurve) : PresetLabel

        data class Saved(val name: String) : PresetLabel
    }
}
