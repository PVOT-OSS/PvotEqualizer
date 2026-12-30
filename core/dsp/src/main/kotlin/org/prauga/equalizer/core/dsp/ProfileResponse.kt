package org.prauga.equalizer.core.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import org.prauga.equalizer.core.model.EqProfile

/**
 * The analytic response of a whole [EqProfile]: the preamp plus every enabled band.
 *
 * This is what the curve on screen is drawn from. It is deliberately independent of any engine, so
 * the picture does not depend on how well the engine can reproduce it.
 *
 * @param sampleRateHz Sample rate the filters are designed at; the response is a function of it
 */
class ProfileResponse(
    private val profile: EqProfile,
    private val sampleRateHz: Double,
) {

    private val preampDb: Double = profile.preampDb
    private val filters: List<BiquadCoefficients> =
        profile.bands.filter { it.enabled }.map { Biquad.of(it, sampleRateHz) }

    /** The combined response at [frequencyHz], in decibels. */
    fun dbAt(frequencyHz: Double): Double {
        var db = preampDb
        for (coefficients in filters) {
            db += Biquad.dbAt(coefficients, frequencyHz, sampleRateHz)
        }
        return db
    }

    /**
     * The response at every frequency in [frequencies], in decibels.
     *
     * Equivalent to calling [dbAt] in a loop, but the trigonometry is done once per frequency
     * rather than once per band and frequency. Fitting samples the curve on a thousand points, so
     * this is the difference between a refit that keeps up with a drag and one that does not.
     */
    fun curve(frequencies: DoubleArray): DoubleArray {
        val result = DoubleArray(frequencies.size)
        val nyquist = sampleRateHz / 2.0
        for (index in frequencies.indices) {
            val w = 2.0 * PI * frequencies[index].coerceIn(0.0, nyquist) / sampleRateHz
            val cosW = cos(w)
            val sinW = sin(w)
            var db = preampDb
            for (coefficients in filters) {
                db += Biquad.dbAtRotation(coefficients, cosW, sinW)
            }
            result[index] = db
        }
        return result
    }

    /**
     * The loudest point of the response across the audible range, in decibels. The response
     * includes the preamp, so anything above 0 dB here is what would clip.
     */
    fun peakDb(samples: Int = PEAK_SAMPLES): Double = audible(samples).max()

    /** The quietest to the loudest point of the response across the audible range, in decibels. */
    fun rangeDb(samples: Int = PEAK_SAMPLES): ClosedFloatingPointRange<Double> {
        val curve = audible(samples)
        return curve.min()..curve.max()
    }

    private fun audible(samples: Int): DoubleArray {
        val span = ln(AUDIBLE_MAX_HZ / AUDIBLE_MIN_HZ)
        return curve(DoubleArray(samples) { AUDIBLE_MIN_HZ * exp(span * it / (samples - 1)) })
    }
}

/** The sample rate curves are designed, drawn and fitted at. */
const val DEFAULT_SAMPLE_RATE_HZ: Double = 48_000.0

private const val AUDIBLE_MIN_HZ = 20.0
private const val AUDIBLE_MAX_HZ = 20_000.0
private const val PEAK_SAMPLES = 200
