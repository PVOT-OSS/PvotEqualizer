package org.prauga.equalizer.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.motion.PvotDurations
import com.prauga.pvot.designsystem.theme.PvotShapes
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.R
import org.prauga.equalizer.common.EqCurve
import org.prauga.equalizer.common.EqDimens
import org.prauga.equalizer.common.EqSlider
import org.prauga.equalizer.common.ValuePill
import org.prauga.equalizer.common.dbLabel
import org.prauga.equalizer.common.formatDb
import org.prauga.equalizer.common.frequencyLabel
import org.prauga.equalizer.core.model.EqProfile

/** The curve, and a way out when its peak would clip. */
@Composable
internal fun CurveCard(
    state: EqualizerState,
    curveHeight: Dp,
    onEvent: (EqualizerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    PvotCard(modifier = modifier, shape = PvotShapes.Card) {
        EqCurve(
            profile = state.profile,
            selectedBandId = state.selectedBand.id,
            onSelectBand = { onEvent(EqualizerEvent.SelectBand(it)) },
            onTargetGain = { id, db -> onEvent(EqualizerEvent.SetBandGain(id, db)) },
            onResetBand = { onEvent(EqualizerEvent.ResetBand(it)) },
            height = curveHeight,
            modifier = Modifier.padding(horizontal = PvotSpacing.XS, vertical = PvotSpacing.M),
        )
        ClippingRow(state.clippingDb, onEvent)
    }
}

/**
 * How far the curve clips and a way to fix it, expanding in and out as clipping comes and goes.
 * While it collapses it keeps showing the last amount rather than reading +0.0 dB.
 */
@Composable
private fun ClippingRow(
    clippingDb: Double,
    onEvent: (EqualizerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipping = clippingDb > CLIPPING_SHOWN_DB
    val shown = remember { LastShown() }
    if (clipping) shown.db = clippingDb
    AnimatedVisibility(
        visible = clipping,
        modifier = modifier,
        enter = expandVertically(tween(PvotDurations.Short)) + fadeIn(tween(PvotDurations.Short)),
        exit = shrinkVertically(tween(PvotDurations.Short)) + fadeOut(tween(PvotDurations.Short)),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = PvotSpacing.L)
                    .padding(bottom = PvotSpacing.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.eq_clipping, formatDb(shown.db)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onEvent(EqualizerEvent.FixClipping) }) {
                Text(
                    text = stringResource(R.string.eq_auto_preamp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Not state: it only has to be right when the row recomposes for another reason. */
private class LastShown(var db: Double = 0.0)

/** Opens the preset picker, naming where the curve came from. */
@Composable
internal fun PresetDropdown(
    label: EqualizerState.PresetLabel?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = PvotShapes.Card,
        color = colors.onSurface.copy(alpha = DROPDOWN_ALPHA),
        contentColor = colors.onSurface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(PvotSpacing.L),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_presets),
                contentDescription = null,
                modifier = Modifier.size(EqDimens.IconSize),
                tint = colors.onSurfaceVariant,
            )
            Text(
                text =
                    when (label) {
                        is EqualizerState.PresetLabel.BuiltIn -> stringResource(label.curve.nameRes)
                        is EqualizerState.PresetLabel.Saved -> label.name
                        null -> stringResource(R.string.eq_preset_custom)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                modifier = Modifier.padding(start = PvotSpacing.M).weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                modifier = Modifier.size(EqDimens.IconSize),
                tint = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun PreampCard(
    preampDb: Double,
    onEvent: (EqualizerEvent) -> Unit,
    onEnterValue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = OUTLINE_ALPHA)
    PvotCard(
        modifier = modifier,
        shape = PvotShapes.Card,
        border = BorderStroke(EqDimens.CardBorder, outline),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(PvotSpacing.L, PvotSpacing.M)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.eq_preamp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                ValuePill(text = dbLabel(preampDb), onClick = onEnterValue)
                TextButton(
                    onClick = { onEvent(EqualizerEvent.SetPreamp(0.0)) },
                    modifier = Modifier.padding(start = PvotSpacing.XS),
                ) {
                    Text(
                        text = stringResource(R.string.eq_reset),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            EqSlider(
                value = preampDb.toFloat(),
                onValueChange = { onEvent(EqualizerEvent.SetPreamp(it.toDouble())) },
                label = stringResource(R.string.value_entry_preamp),
                valueText = dbLabel(preampDb),
                valueRange = EqProfile.MIN_PREAMP_DB.toFloat()..EqProfile.MAX_PREAMP_DB.toFloat(),
            )
        }
    }
}

/**
 * The selected band's own controls: exact entry, and the slider a screen reader uses once the
 * curve's accessibility actions have picked a band.
 */
@Composable
internal fun BandCard(
    state: EqualizerState,
    onEvent: (EqualizerEvent) -> Unit,
    onEnterValue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val band = state.selectedBand
    val bandName = frequencyLabel(band.frequencyHz)
    PvotCard(
        modifier = modifier,
        shape = PvotShapes.Card,
        colors = CardDefaults.cardColors(containerColor = primary.copy(alpha = TINT_ALPHA)),
        border = BorderStroke(EqDimens.CardBorder, primary.copy(alpha = BORDER_ALPHA)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(PvotSpacing.L, PvotSpacing.M)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(EqDimens.BandDotSize).background(primary, CircleShape))
                Text(
                    text = bandName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = PvotSpacing.M).weight(1f),
                )
                ValuePill(text = dbLabel(state.heardDb), onClick = onEnterValue)
            }
            EqSlider(
                value = state.heardDb.toFloat(),
                onValueChange = { onEvent(EqualizerEvent.SetBandGain(band.id, it.toDouble())) },
                label = stringResource(R.string.value_entry_band, bandName),
                valueText = dbLabel(state.heardDb),
                valueRange =
                    state.heardRange.start.toFloat()..state.heardRange.endInclusive.toFloat(),
            )
        }
    }
}

/** Below this the peak is rounding noise, not clipping anyone could hear. */
private const val CLIPPING_SHOWN_DB = 0.05
private const val DROPDOWN_ALPHA = 0.06f
private const val OUTLINE_ALPHA = 0.16f
private const val TINT_ALPHA = 0.07f
private const val BORDER_ALPHA = 0.25f
