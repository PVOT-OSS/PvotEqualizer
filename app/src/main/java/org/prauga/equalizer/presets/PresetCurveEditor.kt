package org.prauga.equalizer.presets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.prauga.pvot.designsystem.components.button.PvotButton
import com.prauga.pvot.designsystem.components.button.PvotButtonStyle
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.R
import org.prauga.equalizer.common.EqCurve
import org.prauga.equalizer.common.EqDimens
import org.prauga.equalizer.common.EqSlider
import org.prauga.equalizer.common.ValuePill
import org.prauga.equalizer.common.dbLabel
import org.prauga.equalizer.core.model.EqProfile

/** A saved preset's curve, full window, at the band count it was saved with. */
@Composable
internal fun PresetCurveEditor(state: PresetEditorState, onEvent: (PresetsEvent) -> Unit) {
    val window = LocalWindowInfo.current.containerSize
    val height =
        with(LocalDensity.current) { (window.height * CURVE_HEIGHT_FRACTION).toDp() }
            .coerceIn(EqDimens.EditorCurveMinHeight, EqDimens.EditorCurveMaxHeight)
    Dialog(
        onDismissRequest = { onEvent(PresetsEvent.Editor.Cancel) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(WindowInsets.statusBars.asPaddingValues())
            ) {
                EditorHeader(state.name, onEvent)
                EqCurve(
                    profile = state.profile,
                    selectedBandId = state.selectedBandId,
                    onSelectBand = { onEvent(PresetsEvent.Editor.SelectBand(it)) },
                    onTargetGain = { id, db -> onEvent(PresetsEvent.Editor.SetBandGain(id, db)) },
                    onResetBand = { onEvent(PresetsEvent.Editor.ResetBand(it)) },
                    height = height,
                    modifier = Modifier.padding(horizontal = PvotSpacing.L),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(PvotSpacing.L, PvotSpacing.M),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.eq_preamp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    ValuePill(dbLabel(state.profile.preampDb))
                }
                EqSlider(
                    value = state.profile.preampDb.toFloat(),
                    onValueChange = { onEvent(PresetsEvent.Editor.SetPreamp(it.toDouble())) },
                    label = stringResource(R.string.value_entry_preamp),
                    valueText = dbLabel(state.profile.preampDb),
                    valueRange =
                        EqProfile.MIN_PREAMP_DB.toFloat()..EqProfile.MAX_PREAMP_DB.toFloat(),
                    modifier = Modifier.padding(horizontal = PvotSpacing.L),
                )
            }
        }
    }
}

@Composable
private fun EditorHeader(
    name: String,
    onEvent: (PresetsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(PvotSpacing.L, PvotSpacing.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.presets_editor_title, name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.presets_editor_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PvotButton(
            text = stringResource(R.string.presets_action_cancel),
            onClick = { onEvent(PresetsEvent.Editor.Cancel) },
            style = PvotButtonStyle.Text,
        )
        PvotButton(
            text = stringResource(R.string.presets_action_save),
            onClick = { onEvent(PresetsEvent.Editor.Save) },
            style = PvotButtonStyle.Text,
        )
    }
}

private const val CURVE_HEIGHT_FRACTION = 0.32f
