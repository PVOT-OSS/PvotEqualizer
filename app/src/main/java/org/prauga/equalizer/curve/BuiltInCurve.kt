package org.prauga.equalizer.curve

import androidx.annotation.StringRes
import org.prauga.equalizer.R

/**
 * A curve that ships with the app.
 *
 * Gain is a function of frequency rather than a list of band values, so the same built-in fits the
 * six-band grid and the ten-band grid without being stored twice.
 */
@Suppress("MagicNumber") // Each curve's corner frequencies and gains are its definition.
enum class BuiltInCurve(@StringRes val nameRes: Int, val preampDb: Double) {
    FLAT(R.string.preset_flat, 0.0) {
        override fun gainAt(frequencyHz: Double): Double = 0.0
    },
    BASS(R.string.preset_bass, -3.0) {
        override fun gainAt(frequencyHz: Double): Double =
            when {
                frequencyHz <= 60.0 -> 6.0
                frequencyHz < 300.0 -> 6.0 * (300.0 - frequencyHz) / 240.0
                else -> 0.0
            }
    },
    VOCAL(R.string.preset_vocal, -2.0) {
        override fun gainAt(frequencyHz: Double): Double =
            when {
                frequencyHz < 150.0 -> -3.0
                frequencyHz < 800.0 -> -1.0
                frequencyHz < 3_000.0 -> 4.0
                frequencyHz < 6_000.0 -> 2.0
                frequencyHz < 10_000.0 -> 0.0
                else -> -2.0
            }
    },
    TREBLE(R.string.preset_treble, -2.0) {
        override fun gainAt(frequencyHz: Double): Double =
            when {
                frequencyHz < 2_000.0 -> 0.0
                frequencyHz < 8_000.0 -> 6.0 * (frequencyHz - 2_000.0) / 6_000.0
                else -> 6.0
            }
    };

    abstract fun gainAt(frequencyHz: Double): Double
}
