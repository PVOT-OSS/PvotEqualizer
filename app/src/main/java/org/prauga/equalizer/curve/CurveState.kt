package org.prauga.equalizer.curve

import org.prauga.equalizer.core.model.EqMode
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.Preset

/**
 * Everything the user has shaped: a curve per band grid, the saved presets, and where each grid's
 * curve came from.
 *
 * @param mode The grid in use
 * @param profiles The curve for each grid; each keeps its own, so switching back restores it
 * @param presets Saved presets, in the order they were added
 * @param sources Where each grid's curve came from, until it is edited by hand
 */
data class CurveState(
    val mode: EqMode,
    val profiles: Map<EqMode, EqProfile>,
    val presets: List<Preset>,
    val sources: Map<EqMode, CurveSource> = emptyMap(),
) {
    init {
        require(mode in profiles) { "no curve for $mode" }
    }

    val profile: EqProfile
        get() = profiles.getValue(mode)

    val source: CurveSource?
        get() = sources[mode]
}
