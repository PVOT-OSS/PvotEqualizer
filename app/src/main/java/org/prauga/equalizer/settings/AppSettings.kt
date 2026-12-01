package org.prauga.equalizer.settings

import org.prauga.equalizer.core.model.EqMode

/**
 * @param glassIntensity How much glass, one of the Solid, Frosted and Glass stops
 * @param advancedMode Whether the editor offers the ten-band grid instead of six
 * @param globalMode Whether the engine attaches to the whole output mix instead of announced
 *   sessions
 * @param introSeen Whether the first-launch explanation has been dismissed
 */
data class AppSettings(
    val glassIntensity: Float,
    val advancedMode: Boolean,
    val globalMode: Boolean,
    val introSeen: Boolean,
) {
    val mode: EqMode
        get() = if (advancedMode) EqMode.ADVANCED else EqMode.SIMPLE
}
