package org.prauga.equalizer.common

import android.content.res.Resources
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.prauga.pvot.designsystem.motion.PvotDurations
import com.prauga.pvot.designsystem.motion.PvotMotion
import org.prauga.equalizer.R
import org.prauga.equalizer.core.dsp.DEFAULT_SAMPLE_RATE_HZ
import org.prauga.equalizer.core.dsp.ProfileResponse
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.ParametricBand

/**
 * The equalizer as one control: the curve and its faders are the same drawing.
 *
 * Each band is a vertical track at its fixed frequency, with a handle on the curve and its gain
 * printed above. Dragging a handle moves only its band's gain, so there is nothing else to get
 * wrong while dragging. Holding a handle resets its band. A screen reader gets the same through
 * custom actions: select each band, and reset the selected one.
 *
 * @param onTargetGain Called continuously while a handle is dragged
 * @param height How tall the plot is; the screen decides so it fits the device
 */
@Composable
fun EqCurve(
    profile: EqProfile,
    selectedBandId: Int?,
    onSelectBand: (Int) -> Unit,
    onTargetGain: (id: Int, gainDb: Double) -> Unit,
    onResetBand: (Int) -> Unit,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val style = rememberCurveStyle()
    val resources = LocalResources.current
    val response = remember(profile) { ProfileResponse(profile, DEFAULT_SAMPLE_RATE_HZ) }
    val scale = rememberCurveScale(response)
    val bands = curveBands(profile, response, selectedBandId, resources)
    val selected = profile.bands[bands.selected]

    // Keys must stay stable: touching a handle selects a band, which recomposes the control, and a
    // restarted gesture handler would cancel the drag that just began.
    val liveBands by rememberUpdatedState(profile.bands)
    val selectBand by rememberUpdatedState(onSelectBand)
    val changeGain by rememberUpdatedState(onTargetGain)
    val resetBand by rememberUpdatedState(onResetBand)

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                // Built only when an accessibility service reads the tree, not on every frame of
                // a drag.
                .semantics {
                    val labels =
                        curveAccessibility(resources, profile.bands, bands.heardDb, selected)
                    contentDescription = labels.description
                    customActions =
                        profile.bands.mapIndexed { index, band ->
                            CustomAccessibilityAction(labels.selectLabels[index]) {
                                selectBand(band.id)
                                true
                            }
                        } +
                            CustomAccessibilityAction(labels.resetLabel) {
                                resetBand(selected.id)
                                true
                            }
                }
                .pointerInput(Unit) {
                    bandGestures(
                        bands = { liveBands },
                        displayDb = { scale.displayDb.value.toDouble() },
                        select = { selectBand(it) },
                        change = { id, db -> changeGain(id, db) },
                        reset = { resetBand(it) },
                    )
                }
    ) {
        drawCurve(
            response,
            bands,
            CurveGrid(scale.lines, scale.labels, scale.displayDb.value.toDouble()),
            style,
        )
    }
}

@Composable
private fun curveBands(
    profile: EqProfile,
    response: ProfileResponse,
    selectedBandId: Int?,
    resources: Resources,
): CurveBands {
    val heard = remember(response) { profile.bands.map { response.dbAt(it.frequencyHz) } }
    val frequencies = profile.bands.map { it.frequencyHz }
    val frequencyLabels =
        remember(frequencies, resources) { frequencies.map(resources::axisFrequencyLabel) }
    return CurveBands(
        frequencies = frequencies,
        heardDb = heard,
        gainLabels = heard.map { formatDecimal(it) },
        frequencyLabels = frequencyLabels,
        selected = profile.bands.indexOfFirst { it.id == selectedBandId }.coerceAtLeast(0),
    )
}

/**
 * How far the plot reaches either side of 0 dB, animated as the curve grows past it or back, and
 * the lines labelled at that reach. Read [displayDb] in the draw and gesture phases only, so a
 * rescale redraws without recomposing.
 */
private class CurveScale(
    val displayDb: State<Float>,
    val lines: List<Double>,
    val labels: List<String>,
)

@Composable
private fun rememberCurveScale(response: ProfileResponse): CurveScale {
    val target =
        remember(response) {
            val extent = response.rangeDb()
            CurveGeometry.displayRangeFor(maxOf(-extent.start, extent.endInclusive))
        }
    val displayDb =
        animateFloatAsState(
            targetValue = target.toFloat(),
            animationSpec = tween(PvotDurations.Medium, easing = PvotMotion.Settle),
            label = "curveRange",
        )
    return remember(target, displayDb) {
        val lines = CurveGeometry.dbLines(target)
        CurveScale(
            displayDb,
            lines,
            lines.map { if (it > 0) "+${it.toInt()}" else "${it.toInt()}" },
        )
    }
}

private class CurveAccessibility(
    val description: String,
    val selectLabels: List<String>,
    val resetLabel: String,
)

@Composable
private fun rememberCurveStyle(): CurveStyle {
    val colors = MaterialTheme.colorScheme
    // Room for every label on a ten-band curve, so a drag re-lays out only the gains that change.
    val measurer = rememberTextMeasurer(cacheSize = TEXT_LAYOUT_CACHE)
    val labelStyle = MaterialTheme.typography.labelSmall
    return remember(colors, measurer, labelStyle) {
        CurveStyle(
            colors = colors,
            measurer = measurer,
            label = labelStyle.copy(color = colors.onSurfaceVariant),
            selectedLabel = labelStyle.copy(color = colors.primary),
        )
    }
}

private fun curveAccessibility(
    resources: Resources,
    bands: List<ParametricBand>,
    heard: List<Double>,
    selected: ParametricBand,
): CurveAccessibility {
    val summaries = bands.mapIndexed { index, band ->
        resources.getString(
            R.string.cd_curve_band,
            resources.frequencyLabel(band.frequencyHz),
            formatDb(heard[index]),
        )
    }
    return CurveAccessibility(
        description =
            resources.getString(
                R.string.cd_curve,
                resources.frequencyLabel(selected.frequencyHz),
                summaries.joinToString(),
            ),
        selectLabels =
            bands.map {
                resources.getString(
                    R.string.action_select_band,
                    resources.frequencyLabel(it.frequencyHz),
                )
            },
        resetLabel =
            resources.getString(
                R.string.action_reset_band,
                resources.frequencyLabel(selected.frequencyHz),
            ),
    )
}

/** Touching a band selects it; holding still resets it, moving drags its gain. */
private suspend fun PointerInputScope.bandGestures(
    bands: () -> List<ParametricBand>,
    displayDb: () -> Double,
    select: (Int) -> Unit,
    change: (Int, Double) -> Unit,
    reset: (Int) -> Unit,
) {
    awaitEachGesture {
        // Read the size at use time, not when the handler is installed: layout may not have run
        // then, and a stale size shifts every drag off the finger.
        val geometry = CurveGeometry(size.width.toFloat(), size.height.toFloat(), this, displayDb())
        val down = awaitFirstDown(requireUnconsumed = false)
        val band = geometry.bandAt(down.position.x, bands()) ?: return@awaitEachGesture
        select(band.id)
        down.consume()

        val held = awaitLongPressOrCancellation(down.id)
        if (held != null) {
            reset(band.id)
            held.consume()
            return@awaitEachGesture
        }

        var pointer = currentEvent.changes.firstOrNull { it.id == down.id }
        while (pointer != null && !pointer.changedToUpIgnoreConsumed()) {
            if (pointer.positionChanged()) {
                change(band.id, geometry.dbAt(pointer.position.y))
                pointer.consume()
            }
            pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
        }
    }
}

private const val TEXT_LAYOUT_CACHE = 48
