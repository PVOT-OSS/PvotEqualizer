package org.prauga.equalizer.core.model

import java.util.UUID
import kotlin.math.abs

/**
 * A saved curve: a name, a preamp, and the gain of each frequency the user set.
 *
 * Gains are keyed by frequency rather than by band index, so a preset survives a change of mode and
 * can be applied to whichever band grid is current.
 */
data class Preset(
    val id: String,
    val name: String,
    val mode: EqMode,
    val preampDb: Double,
    val gains: Map<Double, Double>,
) {

    /** This preset as an editable profile on its own band grid. */
    fun toProfile(): EqProfile =
        EqBands.profile(
                mode,
                preampDb.coerceIn(EqProfile.MIN_PREAMP_DB, EqProfile.MAX_PREAMP_DB),
            )
            .let { flat ->
                flat.copy(
                    bands =
                        flat.bands.map { band ->
                            band.copy(gainDb = gainFor(band.frequencyHz))
                        }
                )
            }

    /** The gain this preset wants for [frequencyHz], taking the nearest saved frequency. */
    fun gainFor(frequencyHz: Double): Double =
        gains[frequencyHz]
            ?: gains
                .minByOrNull { abs(it.key - frequencyHz) }
                ?.takeIf { it.key / frequencyHz in MIN_NEAR_RATIO..MAX_NEAR_RATIO }
                ?.value
            ?: 0.0

    companion object {
        /** The longest name a preset keeps; longer names are cut, not refused. */
        const val MAX_NAME_LENGTH: Int = 40

        private const val MIN_NEAR_RATIO = 0.8
        private const val MAX_NEAR_RATIO = 1.25

        fun from(name: String, profile: EqProfile, mode: EqMode): Preset =
            Preset(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                mode = mode,
                preampDb = profile.preampDb,
                gains =
                    profile.bands
                        .filter { it.gainDb != 0.0 }
                        .associate { it.frequencyHz to it.gainDb },
            )
    }
}
