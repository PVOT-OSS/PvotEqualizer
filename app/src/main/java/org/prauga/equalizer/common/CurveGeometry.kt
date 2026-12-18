package org.prauga.equalizer.common

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import org.prauga.equalizer.core.model.ParametricBand

/**
 * Where things sit on the curve's plot: frequency on a log axis left to right, gain top to bottom,
 * with room for the dB labels on the left and band labels above and below.
 */
internal class CurveGeometry(width: Float, height: Float, density: Density) {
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
            ((DISPLAY_DB - db.coerceIn(-DISPLAY_DB, DISPLAY_DB)) / (2 * DISPLAY_DB) * plotHeight)
                .toFloat()

    fun dbAt(y: Float): Double {
        val fraction = ((y - top) / plotHeight).coerceIn(0f, 1f)
        return DISPLAY_DB - fraction.toDouble() * (2 * DISPLAY_DB)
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
        const val DISPLAY_DB = 13.5
        val GRID_HZ = listOf(100.0, 1_000.0, 10_000.0)
        val DB_LINES = listOf(9.0, 6.0, 3.0, 0.0, -3.0, -6.0, -9.0)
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
