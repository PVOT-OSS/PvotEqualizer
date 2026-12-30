package org.prauga.equalizer.common

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.ln
import org.prauga.equalizer.core.model.ParametricBand

/**
 * Where things sit on the curve's plot: frequency on a log axis left to right, gain top to bottom,
 * with room for the dB labels on the left and band labels above and below.
 */
internal class CurveGeometry(
    width: Float,
    height: Float,
    density: Density,
    private val displayDb: Double,
) {
    val left: Float = with(density) { LabelWidth.toPx() }
    val top: Float = with(density) { TopBand.toPx() }
    val plotWidth: Float = width - left
    val plotHeight: Float = height - top - with(density) { BottomBand.toPx() }
    val bottom: Float = top + plotHeight
    private val touchSlop = with(density) { TouchSlop.toPx() }

    fun x(frequencyHz: Double): Float =
        left + ((ln(frequencyHz / MIN_HZ) / LOG_SPAN).coerceIn(0.0, 1.0) * plotWidth).toFloat()

    fun y(db: Double): Float =
        top +
            ((displayDb - db.coerceIn(-displayDb, displayDb)) / (2 * displayDb) * plotHeight)
                .toFloat()

    fun dbAt(y: Float): Double {
        val fraction = ((y - top) / plotHeight).coerceIn(0f, 1f)
        return displayDb - fraction.toDouble() * (2 * displayDb)
    }

    /** The frequency of sample [index] of [SAMPLES], spaced evenly on the log axis. */
    fun sampleHz(index: Int): Double = MIN_HZ * exp(LOG_SPAN * index / SAMPLES)

    /**
     * The band whose column contains [x]. Anywhere across the column grabs it, not just the handle:
     * the handles are small targets and the track is what the eye aims at.
     */
    fun bandAt(x: Float, bands: List<ParametricBand>): ParametricBand? {
        val nearest = bands.minByOrNull { abs(x(it.frequencyHz) - x) } ?: return null
        val reach = maxOf(touchSlop, plotWidth / (bands.size * COLUMN_SHARE))
        return nearest.takeIf { abs(x(it.frequencyHz) - x) <= reach }
    }

    companion object {
        const val SAMPLES = 160
        val GRID_HZ = listOf(100.0, 1_000.0, 10_000.0)

        /**
         * How far above and below 0 dB the plot reaches for a curve spanning [extentDb] either way:
         * ±13.5 dB for anything one band can do on its own, else the next 6 dB step up to ±25.5, so
         * a curve the preamp pushes further is drawn where it is rather than pinned to the edge.
         */
        fun displayRangeFor(extentDb: Double): Double =
            if (extentDb <= NARROW_LIMIT_DB) {
                NARROW_LIMIT_DB + MARGIN_DB
            } else {
                ceil(extentDb / WIDE_STEP_DB).coerceAtMost(MAX_WIDE_STEPS) * WIDE_STEP_DB +
                    MARGIN_DB
            }

        /**
         * The labelled lines for a plot reaching [displayDb]: every 3 dB, or every 6 once wider.
         */
        fun dbLines(displayDb: Double): List<Double> {
            val limit = displayDb - MARGIN_DB
            val narrow = limit <= NARROW_LIMIT_DB
            val step = if (narrow) NARROW_STEP_DB else WIDE_STEP_DB
            val top = if (narrow) limit - step else limit
            return generateSequence(top) { it - step }.takeWhile { it > -top - step / 2 }.toList()
        }

        private const val NARROW_LIMIT_DB = 12.0
        private const val NARROW_STEP_DB = 3.0
        private const val WIDE_STEP_DB = 6.0
        private const val MARGIN_DB = 1.5
        private const val MAX_WIDE_STEPS = 4.0
        private const val MIN_HZ = 20.0
        private const val MAX_HZ = 20_000.0
        private val LOG_SPAN = ln(MAX_HZ / MIN_HZ)

        /** A column is a little wider than its share of the plot, so no tap lands between two. */
        private const val COLUMN_SHARE = 1.7f
        private val LabelWidth = 24.dp
        private val TopBand = 30.dp
        private val BottomBand = 34.dp
        private val TouchSlop = 22.dp
    }
}
