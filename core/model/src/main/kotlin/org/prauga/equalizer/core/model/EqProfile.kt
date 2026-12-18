package org.prauga.equalizer.core.model

/** The shape of a [ParametricBand]. */
enum class BandType {
    /** A bell: boosts or cuts around [ParametricBand.frequencyHz]. */
    PEAK,

    /** Lifts or drops everything below [ParametricBand.frequencyHz]. */
    LOW_SHELF,

    /** Lifts or drops everything above [ParametricBand.frequencyHz]. */
    HIGH_SHELF,

    /** A high-pass: removes everything below [ParametricBand.frequencyHz]. */
    LOW_CUT,

    /** A low-pass: removes everything above [ParametricBand.frequencyHz]. */
    HIGH_CUT,
}

/**
 * One band of a parametric equalizer.
 *
 * @param id Stable identity for the UI and for animation between edits; not part of the sound
 * @param frequencyHz Centre frequency, or the corner frequency for a shelf or a cut
 * @param q Sharpness. Larger is narrower for a [BandType.PEAK], steeper for a cut or a shelf
 * @param gainDb Boost or cut in decibels; ignored by [BandType.LOW_CUT] and [BandType.HIGH_CUT]
 * @param enabled Whether the band is in the profile sent to the engine and drawn on the curve
 */
data class ParametricBand(
    val id: Int,
    val type: BandType,
    val frequencyHz: Double,
    val q: Double,
    val gainDb: Double,
    val enabled: Boolean = true,
)

/**
 * The complete equalizer setting: a preamp and the bands.
 *
 * This is the single source of truth for the sound. The curve on screen is drawn from it through
 * [org.prauga.equalizer.core.dsp.ProfileResponse] and the engine receives the same profile fitted
 * onto `DynamicsProcessing` bands, so what is drawn and what is heard cannot drift apart.
 *
 * @param preampDb Headroom applied to every band, in decibels
 * @param bands The bands, ascending in frequency
 */
data class EqProfile(
    val preampDb: Double = 0.0,
    val bands: List<ParametricBand> = emptyList(),
) {

    companion object {
        const val MIN_Q: Double = 0.3
        const val MAX_Q: Double = 10.0
        const val MIN_GAIN_DB: Double = -12.0
        const val MAX_GAIN_DB: Double = 12.0
        const val MIN_PREAMP_DB: Double = -12.0
        const val MAX_PREAMP_DB: Double = 12.0

        /** A flat profile at simple mode's fixed frequencies. */
        fun flat(): EqProfile = EqBands.profile(EqMode.SIMPLE)
    }
}
