package org.prauga.equalizer.settings

import org.prauga.equalizer.core.model.EqMode

/**
 * @param liquidGlass Full-strength liquid glass when on, the lighter frosted look when off
 * @param advancedMode Whether the editor offers the ten-band grid instead of six
 * @param globalMode Whether the engine attaches to the whole output mix instead of announced
 *   sessions
 * @param introSeen Whether the first-launch explanation has been dismissed
 */
data class AppSettings(
    val liquidGlass: Boolean,
    val advancedMode: Boolean,
    val globalMode: Boolean,
    val introSeen: Boolean,
) {
    val mode: EqMode
        get() = if (advancedMode) EqMode.ADVANCED else EqMode.SIMPLE

    /** The value for `LocalPvotGlassIntensity`. */
    val glassIntensity: Float
        get() = if (liquidGlass) 1f else 0f
}
