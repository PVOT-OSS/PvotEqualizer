package org.prauga.equalizer.core.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import org.prauga.equalizer.core.model.BandType
import org.prauga.equalizer.core.model.ParametricBand

/**
 * Normalized biquad coefficients, with `a0` already divided out.
 *
 * Apply as `y = b0*x + b1*x1 + b2*x2 - a1*y1 - a2*y2`. The coefficients come from the RBJ audio EQ
 * cookbook, which is the same family of filters `DynamicsProcessing` implements internally, so a
 * parametric curve drawn from these is the curve the engine is asked to reproduce.
 */
data class BiquadCoefficients(
    val b0: Double,
    val b1: Double,
    val b2: Double,
    val a1: Double,
    val a2: Double,
)

/**
 * Turns a [ParametricBand] into biquad coefficients and evaluates its magnitude response.
 *
 * Pure maths, no Android: this is what the curve is drawn from and what the engine band fit is
 * measured against.
 */
object Biquad {

    /**
     * The coefficients of [band] at [sampleRateHz].
     *
     * The frequency is held inside `(0, sampleRate/2)` and the Q at or above 0.05 so that an
     * out-of-range value from the UI degrades instead of producing NaN coefficients.
     */
    fun of(band: ParametricBand, sampleRateHz: Double): BiquadCoefficients {
        val fs = sampleRateHz.coerceAtLeast(MIN_SAMPLE_RATE_HZ)
        val f0 = band.frequencyHz.coerceIn(1.0, fs * NYQUIST_MARGIN)
        val w0 = 2.0 * PI * f0 / fs
        val design =
            Design(
                cosW = cos(w0),
                sinW = sin(w0),
                // alpha for a bell or a cut; shelves use their own, with slope S = 1.
                alpha = sin(w0) / (2.0 * band.q.coerceAtLeast(MIN_Q)),
                amp = 10.0.pow(band.gainDb / AMPLITUDE_DB_DIVISOR),
            )
        return when (band.type) {
            BandType.PEAK -> design.peak()
            BandType.LOW_SHELF -> design.lowShelf()
            BandType.HIGH_SHELF -> design.highShelf()
            // The cookbook names cuts by what they pass: a low cut is its high-pass.
            BandType.LOW_CUT -> design.highPass()
            BandType.HIGH_CUT -> design.lowPass()
        }
    }

    private class Design(val cosW: Double, val sinW: Double, val alpha: Double, val amp: Double) {
        private val shelfAlpha = sinW / 2.0 * sqrt(2.0)
        private val rootA = sqrt(amp)

        fun peak(): BiquadCoefficients {
            val a0 = 1.0 + alpha / amp
            return BiquadCoefficients(
                b0 = (1.0 + alpha * amp) / a0,
                b1 = (-2.0 * cosW) / a0,
                b2 = (1.0 - alpha * amp) / a0,
                a1 = (-2.0 * cosW) / a0,
                a2 = (1.0 - alpha / amp) / a0,
            )
        }

        fun lowShelf(): BiquadCoefficients {
            val a0 = (amp + 1.0) + (amp - 1.0) * cosW + 2.0 * rootA * shelfAlpha
            return BiquadCoefficients(
                b0 = amp * ((amp + 1.0) - (amp - 1.0) * cosW + 2.0 * rootA * shelfAlpha) / a0,
                b1 = 2.0 * amp * ((amp - 1.0) - (amp + 1.0) * cosW) / a0,
                b2 = amp * ((amp + 1.0) - (amp - 1.0) * cosW - 2.0 * rootA * shelfAlpha) / a0,
                a1 = -2.0 * ((amp - 1.0) + (amp + 1.0) * cosW) / a0,
                a2 = ((amp + 1.0) + (amp - 1.0) * cosW - 2.0 * rootA * shelfAlpha) / a0,
            )
        }

        fun highShelf(): BiquadCoefficients {
            val a0 = (amp + 1.0) - (amp - 1.0) * cosW + 2.0 * rootA * shelfAlpha
            return BiquadCoefficients(
                b0 = amp * ((amp + 1.0) + (amp - 1.0) * cosW + 2.0 * rootA * shelfAlpha) / a0,
                b1 = -2.0 * amp * ((amp - 1.0) + (amp + 1.0) * cosW) / a0,
                b2 = amp * ((amp + 1.0) + (amp - 1.0) * cosW - 2.0 * rootA * shelfAlpha) / a0,
                a1 = 2.0 * ((amp - 1.0) - (amp + 1.0) * cosW) / a0,
                a2 = ((amp + 1.0) - (amp - 1.0) * cosW - 2.0 * rootA * shelfAlpha) / a0,
            )
        }

        fun highPass(): BiquadCoefficients {
            val a0 = 1.0 + alpha
            return BiquadCoefficients(
                b0 = (1.0 + cosW) / 2.0 / a0,
                b1 = -(1.0 + cosW) / a0,
                b2 = (1.0 + cosW) / 2.0 / a0,
                a1 = (-2.0 * cosW) / a0,
                a2 = (1.0 - alpha) / a0,
            )
        }

        fun lowPass(): BiquadCoefficients {
            val a0 = 1.0 + alpha
            return BiquadCoefficients(
                b0 = (1.0 - cosW) / 2.0 / a0,
                b1 = (1.0 - cosW) / a0,
                b2 = (1.0 - cosW) / 2.0 / a0,
                a1 = (-2.0 * cosW) / a0,
                a2 = (1.0 - alpha) / a0,
            )
        }
    }

    /** The magnitude response of [coefficients] at [frequencyHz], in decibels. */
    fun dbAt(coefficients: BiquadCoefficients, frequencyHz: Double, sampleRateHz: Double): Double {
        val fs = sampleRateHz.coerceAtLeast(MIN_SAMPLE_RATE_HZ)
        val w = 2.0 * PI * frequencyHz.coerceIn(0.0, fs / 2.0) / fs
        return dbAtRotation(coefficients, cos(w), sin(w))
    }

    /**
     * The magnitude response from a precomputed rotation, in decibels.
     *
     * A profile has to be evaluated at hundreds of frequencies, and every band turns into the same
     * four trigonometry calls; doing them once per frequency instead of once per band and frequency
     * is what makes a refit fit inside a frame on a phone. The double-angle terms are derived
     * rather than asked for.
     */
    fun dbAtRotation(coefficients: BiquadCoefficients, cosW: Double, sinW: Double): Double {
        val cos2W = cosW * cosW - sinW * sinW
        val sin2W = 2.0 * sinW * cosW

        // H(e^jw) = (b0 + b1 e^-jw + b2 e^-2jw) / (1 + a1 e^-jw + a2 e^-2jw)
        val numeratorReal = coefficients.b0 + coefficients.b1 * cosW + coefficients.b2 * cos2W
        val numeratorImaginary = -(coefficients.b1 * sinW + coefficients.b2 * sin2W)
        val denominatorReal = 1.0 + coefficients.a1 * cosW + coefficients.a2 * cos2W
        val denominatorImaginary = -(coefficients.a1 * sinW + coefficients.a2 * sin2W)

        val numerator =
            sqrt(numeratorReal * numeratorReal + numeratorImaginary * numeratorImaginary)
        val denominator =
            sqrt(denominatorReal * denominatorReal + denominatorImaginary * denominatorImaginary)
        if (denominator == 0.0) return 0.0
        return DB_PER_DECADE * log10(numerator / denominator)
    }
}

private const val MIN_SAMPLE_RATE_HZ = 8_000.0
private const val NYQUIST_MARGIN = 0.49
private const val MIN_Q = 0.05
private const val AMPLITUDE_DB_DIVISOR = 40.0
private const val DB_PER_DECADE = 20.0
