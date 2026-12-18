package org.prauga.equalizer.curve

import java.util.UUID
import kotlin.math.abs
import kotlin.math.ln
import org.prauga.equalizer.core.dsp.Biquad
import org.prauga.equalizer.core.dsp.DEFAULT_SAMPLE_RATE_HZ
import org.prauga.equalizer.core.dsp.ProfileResponse
import org.prauga.equalizer.core.model.BandType
import org.prauga.equalizer.core.model.EqBands
import org.prauga.equalizer.core.model.EqMode
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.ParametricBand
import org.prauga.equalizer.core.model.Preset

/**
 * Reads the two text formats AutoEQ exports, so curves people already have can come across.
 *
 * `ParametricEQ.txt` is a preamp and a list of biquads; `GraphicEQ.txt` is a list of frequency/gain
 * points. Either way the target is a continuous response, and the bands are fitted to it with a few
 * correction passes, because our bands are bells that overlap each other.
 */
object AutoEqImport {

    private const val PASSES = 4

    private val PREAMP = Regex("""Preamp:\s*(-?\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
    private val FILTER =
        Regex(
            """Filter\s+\d+:\s+(ON|OFF)\s+(\w+)\s+Fc\s+([\d.]+)\s*Hz\s+Gain\s+(-?[\d.]+)\s*dB\s+Q\s+([\d.]+)""",
            RegexOption.IGNORE_CASE,
        )
    private val POINT = Regex("""(-?\d+(?:\.\d+)?)\s+(-?\d+(?:\.\d+)?)""")

    /** A target curve, with the preamp it assumes. */
    private class Target(val preampDb: Double, val responseAt: (Double) -> Double)

    /** Returns a preset fitted to [text], or null when the text is not a format we know. */
    fun toPreset(text: String, mode: EqMode, name: String): Preset? {
        val target = parseParametric(text) ?: parseGraphic(text) ?: return null
        val preamp =
            target.preampDb.coerceIn(
                EqProfile.MIN_PREAMP_DB,
                EqProfile.MAX_PREAMP_DB,
            )

        var profile = EqBands.profile(mode, preamp)
        repeat(PASSES) {
            val response = ProfileResponse(profile, DEFAULT_SAMPLE_RATE_HZ)
            profile =
                profile.copy(
                    bands =
                        profile.bands.map { band ->
                            val heard = response.dbAt(band.frequencyHz) - profile.preampDb
                            val wanted = target.responseAt(band.frequencyHz) - profile.preampDb
                            val corrected = band.gainDb + (wanted - heard)
                            band.copy(
                                gainDb =
                                    corrected.coerceIn(
                                        EqProfile.MIN_GAIN_DB,
                                        EqProfile.MAX_GAIN_DB,
                                    )
                            )
                        }
                )
        }

        return Preset(
            id = UUID.randomUUID().toString(),
            name = name,
            mode = mode,
            preampDb = profile.preampDb,
            gains =
                profile.bands.filter { it.gainDb != 0.0 }.associate { it.frequencyHz to it.gainDb },
        )
    }

    private fun parseParametric(text: String): Target? {
        val filters =
            FILTER.findAll(text)
                .filter { it.groupValues[1].equals("ON", ignoreCase = true) }
                .mapNotNull { match ->
                    val type = bandType(match.groupValues[2]) ?: return@mapNotNull null
                    ParametricBand(
                        id = 0,
                        type = type,
                        frequencyHz =
                            match.groupValues[3].toDoubleOrNull() ?: return@mapNotNull null,
                        q = match.groupValues[5].toDoubleOrNull() ?: DEFAULT_Q,
                        gainDb = match.groupValues[4].toDoubleOrNull() ?: 0.0,
                    )
                }
                .toList()
        if (filters.isEmpty()) return null

        val coefficients = filters.map { Biquad.of(it, DEFAULT_SAMPLE_RATE_HZ) }
        val preamp = PREAMP.find(text)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
        return Target(preamp) { frequencyHz ->
            var db = preamp
            for (c in coefficients) db += Biquad.dbAt(c, frequencyHz, DEFAULT_SAMPLE_RATE_HZ)
            db
        }
    }

    private fun parseGraphic(text: String): Target? {
        val body = text.substringAfter("GraphicEQ:", text)
        val points =
            POINT.findAll(body)
                .mapNotNull { match ->
                    val frequency = match.groupValues[1].toDoubleOrNull() ?: return@mapNotNull null
                    val gain = match.groupValues[2].toDoubleOrNull() ?: return@mapNotNull null
                    if (frequency > 0.0) frequency to gain else null
                }
                .sortedBy { it.first }
                .toList()
        if (points.size < MIN_GRAPHIC_POINTS) return null

        // AutoEQ's graphic files already fold the preamp into the values, so it is not applied
        // twice.
        return Target(0.0) { frequencyHz -> interpolate(points, frequencyHz) }
    }

    private fun interpolate(points: List<Pair<Double, Double>>, frequencyHz: Double): Double {
        val upper = points.indexOfFirst { frequencyHz <= it.first }
        return when (upper) {
            0 -> points.first().second
            -1 -> points.last().second
            else -> interpolateLog(points[upper - 1], points[upper], frequencyHz)
        }
    }

    private fun interpolateLog(
        lower: Pair<Double, Double>,
        upper: Pair<Double, Double>,
        frequencyHz: Double,
    ): Double {
        val (lowerHz, lowerGain) = lower
        val (upperHz, upperGain) = upper
        if (abs(upperHz - lowerHz) < SAME_FREQUENCY_HZ) return upperGain
        // Interpolate on a log axis: the points are spaced logarithmically, not linearly.
        val position = ln(frequencyHz / lowerHz) / ln(upperHz / lowerHz)
        return lowerGain + (upperGain - lowerGain) * position
    }

    private fun bandType(token: String): BandType? =
        when (token.uppercase()) {
            "PK",
            "PEAK",
            "BP" -> BandType.PEAK
            "LS",
            "LSC",
            "LSH",
            "LOWSHELF" -> BandType.LOW_SHELF
            "HS",
            "HSC",
            "HSH",
            "HIGHSHELF" -> BandType.HIGH_SHELF
            "LP",
            "LPQ" -> BandType.LOW_CUT
            "HP",
            "HPQ" -> BandType.HIGH_CUT
            else -> null
        }
}

private const val SAME_FREQUENCY_HZ = 0.0001
private const val DEFAULT_Q = 0.7
private const val MIN_GRAPHIC_POINTS = 3
