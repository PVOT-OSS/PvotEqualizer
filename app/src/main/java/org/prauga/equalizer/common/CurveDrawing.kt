package org.prauga.equalizer.common

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.prauga.equalizer.core.dsp.ProfileResponse

internal class CurveStyle(
    val colors: ColorScheme,
    val measurer: TextMeasurer,
    val label: TextStyle,
    val selectedLabel: TextStyle,
)

/**
 * What to draw for each band, by band index.
 *
 * @param frequencies Band centres in Hz
 * @param heardDb What is heard at each centre, which is where its handle sits
 * @param gainLabels Printed above each track
 * @param frequencyLabels Printed below each track
 * @param selected The index of the selected band
 */
internal class CurveBands(
    val frequencies: List<Double>,
    val heardDb: List<Double>,
    val gainLabels: List<String>,
    val frequencyLabels: List<String>,
    val selected: Int,
)

/** The plot's horizontal lines and their labels, and how far it reaches either side of 0 dB. */
internal class CurveGrid(val lines: List<Double>, val labels: List<String>, val displayDb: Double)

internal fun DrawScope.drawCurve(
    response: ProfileResponse,
    bands: CurveBands,
    grid: CurveGrid,
    style: CurveStyle,
) {
    val geometry = CurveGeometry(size.width, size.height, this, grid.displayDb)
    val curve = Path()
    for (index in 0..CurveGeometry.SAMPLES) {
        val frequency = geometry.sampleHz(index)
        val point = Offset(geometry.x(frequency), geometry.y(response.dbAt(frequency)))
        if (index == 0) curve.moveTo(point.x, point.y) else curve.lineTo(point.x, point.y)
    }
    drawArea(curve, geometry, style.colors)
    drawGrid(geometry, grid, style)
    drawTracks(geometry, bands, style.colors)
    drawPath(curve, style.colors.primary, style = Stroke(width = CurveStroke.toPx()))
    drawHandles(geometry, bands, style.colors)
    drawBandLabels(geometry, bands, style)
}

/**
 * The area between the curve and the floor of the plot, fading out as it descends: it reads as the
 * curve's own shadow, not as a band tied to 0 dB.
 */
private fun DrawScope.drawArea(curve: Path, geometry: CurveGeometry, colors: ColorScheme) {
    val area =
        Path().apply {
            addPath(curve)
            lineTo(size.width, geometry.bottom)
            lineTo(geometry.left, geometry.bottom)
            close()
        }
    drawPath(
        path = area,
        brush =
            Brush.verticalGradient(
                0f to colors.primary.copy(alpha = AREA_ALPHA),
                1f to Color.Transparent,
                startY = geometry.top,
                endY = geometry.bottom,
            ),
    )
}

private fun DrawScope.drawGrid(geometry: CurveGeometry, grid: CurveGrid, style: CurveStyle) {
    grid.lines.forEachIndexed { index, db ->
        val y = geometry.y(db)
        drawLine(
            color =
                style.colors.outlineVariant.copy(
                    alpha = if (db == 0.0) ZERO_LINE_ALPHA else GRID_ALPHA
                ),
            start = Offset(geometry.left, y),
            end = Offset(size.width, y),
            strokeWidth = GridStroke.toPx(),
        )
        val measured = style.measurer.measure(grid.labels[index], style.label)
        drawText(measured, topLeft = Offset(0f, y - measured.size.height / 2f))
    }
    for (frequency in CurveGeometry.GRID_HZ) {
        val x = geometry.x(frequency)
        drawLine(
            color = style.colors.outlineVariant.copy(alpha = FREQUENCY_GRID_ALPHA),
            start = Offset(x, geometry.top),
            end = Offset(x, geometry.bottom),
            strokeWidth = GridStroke.toPx(),
        )
    }
}

/** Every band's fader track, filled from 0 dB to its handle. */
private fun DrawScope.drawTracks(geometry: CurveGeometry, bands: CurveBands, colors: ColorScheme) {
    val width = TrackWidth.toPx()
    val radius = CornerRadius(width / 2f)
    val zeroY = geometry.y(0.0)
    bands.frequencies.forEachIndexed { index, frequency ->
        val selected = index == bands.selected
        val x = geometry.x(frequency) - width / 2f
        drawRoundRect(
            color =
                (if (selected) colors.primary else colors.outlineVariant).copy(alpha = TRACK_ALPHA),
            topLeft = Offset(x, geometry.top),
            size = Size(width, geometry.plotHeight),
            cornerRadius = radius,
        )
        val handleY = geometry.y(bands.heardDb[index])
        drawRoundRect(
            color = if (selected) colors.primary else colors.secondary,
            topLeft = Offset(x, minOf(zeroY, handleY)),
            size = Size(width, abs(handleY - zeroY)),
            cornerRadius = radius,
        )
    }
}

private fun DrawScope.drawHandles(geometry: CurveGeometry, bands: CurveBands, colors: ColorScheme) {
    bands.frequencies.forEachIndexed { index, frequency ->
        val selected = index == bands.selected
        val centre = Offset(geometry.x(frequency), geometry.y(bands.heardDb[index]))
        drawCircle(
            color = if (selected) colors.primary else colors.secondary,
            radius = (if (selected) SelectedHandle else Handle).toPx(),
            center = centre,
        )
        drawCircle(
            color = colors.surface,
            radius = (if (selected) SelectedHandleHole else HandleHole).toPx(),
            center = centre,
        )
    }
}

/**
 * Gains above each track, frequencies below. Two rows each, so ten bands can still be read instead
 * of dropping half the labels.
 */
private fun DrawScope.drawBandLabels(
    geometry: CurveGeometry,
    bands: CurveBands,
    style: CurveStyle,
) {
    val centres = bands.frequencies.map(geometry::x)
    val gainTops = listOf(0f, SecondRow.toPx())
    val frequencyTops =
        listOf(geometry.bottom + FirstRowGap.toPx(), geometry.bottom + SecondRowGap.toPx())
    drawLabelRow(bands.gainLabels, centres, gainTops, bands.selected, style)
    drawLabelRow(bands.frequencyLabels, centres, frequencyTops, bands.selected, style)
}

private fun DrawScope.drawLabelRow(
    labels: List<String>,
    centres: List<Float>,
    rowTops: List<Float>,
    selected: Int,
    style: CurveStyle,
) {
    val measured = labels.mapIndexed { index, text ->
        style.measurer.measure(text, if (index == selected) style.selectedLabel else style.label)
    }
    val rows =
        assignLabelRows(
            centres = centres,
            widths = measured.map { it.size.width.toFloat() },
            rows = rowTops.size,
            gap = LabelGap.toPx(),
            keep = selected,
        )
    measured.forEachIndexed { index, text ->
        val row = rows[index] ?: return@forEachIndexed
        val x =
            (centres[index] - text.size.width / 2f).coerceIn(
                0f,
                (size.width - text.size.width).coerceAtLeast(0f),
            )
        drawText(text, topLeft = Offset(x, rowTops[row]))
    }
}

private val TrackWidth = 3.dp
private val CurveStroke = 1.25.dp
private val GridStroke = Dp.Hairline
private val Handle = 3.5.dp
private val HandleHole = 1.75.dp
private val SelectedHandle = 5.dp
private val SelectedHandleHole = 2.75.dp
private val LabelGap = 6.dp
private val SecondRow = 14.dp
private val FirstRowGap = 3.dp
private val SecondRowGap = 18.dp
private const val AREA_ALPHA = 0.34f
private const val ZERO_LINE_ALPHA = 0.9f
private const val GRID_ALPHA = 0.3f
private const val FREQUENCY_GRID_ALPHA = 0.18f
private const val TRACK_ALPHA = 0.55f
