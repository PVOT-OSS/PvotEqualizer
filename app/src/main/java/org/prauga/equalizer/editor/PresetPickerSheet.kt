package org.prauga.equalizer.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.components.PvotBottomSheet
import com.prauga.pvot.designsystem.components.PvotSheetItem
import org.prauga.equalizer.R
import org.prauga.equalizer.common.formatDb
import org.prauga.equalizer.curve.BuiltInCurve

/** Built-in curves, then saved presets; picking one applies it and closes the sheet. */
@Composable
internal fun PresetPickerSheet(
    state: EqualizerState,
    onEvent: (EqualizerEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    PvotBottomSheet(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.eq_preset),
    ) {
        for (curve in BuiltInCurve.entries) {
            PvotSheetItem(
                title = stringResource(curve.nameRes),
                subtitle = stringResource(R.string.presets_section_builtin),
                onClick = {
                    onEvent(EqualizerEvent.ApplyBuiltIn(curve))
                    onDismiss()
                },
            )
        }
        for (preset in state.presets) {
            PvotSheetItem(
                title = preset.name,
                subtitle = stringResource(R.string.presets_subtitle, formatDb(preset.preampDb)),
                onClick = {
                    onEvent(EqualizerEvent.ApplyPreset(preset))
                    onDismiss()
                },
            )
        }
    }
}
