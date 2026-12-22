package org.prauga.equalizer.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.slider.PvotSliderDefaults

/**
 * The gain slider used under the curve.
 *
 * It keeps PvotSlider's measurements but fills from the zero mark outward, marks where zero is, and
 * gives the thumb the same dot-and-ring shape as the handles on the curve, so the two controls read
 * as one instrument rather than a chart above a settings row.
 *
 * @param valueRange Allowed range; [zeroValue] is where the fill starts
 * @param onValueChange Called with the value under the finger
 * @param label What the slider controls, read out by a screen reader
 * @param valueText The current value as it should be read out, with its unit
 */
@Composable
fun EqSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    zeroValue: Float = 0f,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    // The gesture handlers outlive a single composition, so they read the live value and callback
    // through state: a stale callback would keep editing the band selected when they started.
    val liveValue by rememberUpdatedState(value)
    val changeValue by rememberUpdatedState(onValueChange)

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(MIN_SPAN)

    fun emit(target: Float) {
        val clamped = target.coerceIn(valueRange.start, valueRange.endInclusive)
        if ((liveValue >= zeroValue) != (clamped >= zeroValue)) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        changeValue(clamped)
    }

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(PvotSliderDefaults.TouchHeight)
                .semantics {
                    contentDescription = label
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, 0)
                    setProgress { target ->
                        emit(target)
                        true
                    }
                }
                .pointerInput(valueRange, zeroValue) {
                    detectTapGestures { offset ->
                        emit(valueRange.start + (offset.x / size.width).coerceIn(0f, 1f) * span)
                    }
                }
                .pointerInput(valueRange, zeroValue) {
                    detectHorizontalDragGestures(
                        onDragStart = { pressed = true },
                        onDragEnd = { pressed = false },
                        onDragCancel = { pressed = false },
                    ) { change, _ ->
                        change.consume()
                        emit(
                            valueRange.start +
                                (change.position.x / size.width).coerceIn(0f, 1f) * span
                        )
                    }
                }
    ) {
        drawSlider(
            valueFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f),
            zeroFraction = ((zeroValue - valueRange.start) / span).coerceIn(0f, 1f),
            pressed = pressed,
            colors = colors,
        )
    }
}

private fun DrawScope.drawSlider(
    valueFraction: Float,
    zeroFraction: Float,
    pressed: Boolean,
    colors: ColorScheme,
) {
    val trackHeight = PvotSliderDefaults.TrackHeight.toPx()
    val baseThumb = PvotSliderDefaults.ThumbSize.toPx() / 2f
    val thumbRadius = baseThumb * (if (pressed) PvotSliderDefaults.PressedThumbScale else 1f)
    val inset = baseThumb + TrackInset.toPx()
    val usable = (size.width - inset * 2f).coerceAtLeast(1f)
    val centerY = size.height / 2f
    val thumbX = inset + valueFraction * usable
    val zeroX = inset + zeroFraction * usable
    val trackRadius = CornerRadius(trackHeight / 2f)

    drawRoundRect(
        color = colors.onSurface.copy(alpha = TRACK_ALPHA),
        topLeft = Offset(inset, centerY - trackHeight / 2f),
        size = Size(usable, trackHeight),
        cornerRadius = trackRadius,
    )
    val fillLeft = minOf(zeroX, thumbX)
    val fillRight = maxOf(zeroX, thumbX)
    if (fillRight - fillLeft > MIN_FILL_PX) {
        drawRoundRect(
            color = colors.primary,
            topLeft = Offset(fillLeft, centerY - trackHeight / 2f),
            size = Size(fillRight - fillLeft, trackHeight),
            cornerRadius = trackRadius,
        )
    }
    // The zero mark: gain moves either side of it, so it has to be findable by eye.
    val tickHalf = ZeroTickHalf.toPx()
    drawLine(
        color = colors.onSurface.copy(alpha = TICK_ALPHA),
        start = Offset(zeroX, centerY - tickHalf),
        end = Offset(zeroX, centerY + tickHalf),
        strokeWidth = ZeroTickWidth.toPx(),
        cap = StrokeCap.Round,
    )
    val thumb = Offset(thumbX, centerY)
    drawCircle(colors.primary.copy(alpha = HALO_ALPHA), thumbRadius + HaloWidth.toPx(), thumb)
    drawCircle(colors.onSurface, thumbRadius, thumb)
    drawCircle(colors.primary, thumbRadius - RingWidth.toPx(), thumb)
}

private val TrackInset = 4.dp
private val ZeroTickHalf = 6.dp
private val ZeroTickWidth = 1.5.dp
private val HaloWidth = 6.dp
private val RingWidth = 1.5.dp
private const val MIN_SPAN = 0.0001f
private const val MIN_FILL_PX = 0.5f
private const val TRACK_ALPHA = 0.34f
private const val TICK_ALPHA = 0.45f
private const val HALO_ALPHA = 0.28f
