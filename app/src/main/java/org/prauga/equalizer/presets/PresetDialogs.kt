package org.prauga.equalizer.presets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.components.PvotBottomSheet
import com.prauga.pvot.designsystem.components.PvotDialog
import com.prauga.pvot.designsystem.components.PvotDialogAction
import com.prauga.pvot.designsystem.components.PvotDialogActionStyle
import com.prauga.pvot.designsystem.components.PvotSheetItem
import com.prauga.pvot.designsystem.components.textfield.PvotTextField
import org.prauga.equalizer.R
import org.prauga.equalizer.core.model.Preset

/** Save stays disabled until there is a name, so the dialog never closes without saving. */
@Composable
internal fun NameDialog(target: NameTarget, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember(target) { mutableStateOf(target.initial) }
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title =
            stringResource(
                if (target.presetId == null) R.string.presets_dialog_save_title
                else R.string.presets_dialog_rename_title
            ),
        content = {
            PvotTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.presets_name_label),
                singleLine = true,
                maxLength = Preset.MAX_NAME_LENGTH,
            )
        },
    ) {
        PvotDialogAction(
            label = stringResource(R.string.presets_action_cancel),
            onClick = onDismiss,
        )
        PvotDialogAction(
            label = stringResource(R.string.presets_action_save),
            onClick = { onConfirm(name) },
            style = PvotDialogActionStyle.Primary,
            enabled = name.isNotBlank(),
        )
    }
}

@Composable
internal fun ImportSheet(onDismiss: () -> Unit, onFile: () -> Unit, onPaste: () -> Unit) {
    PvotBottomSheet(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.presets_import_sheet_title),
    ) {
        PvotSheetItem(
            title = stringResource(R.string.presets_import_from_file),
            subtitle = stringResource(R.string.presets_import_from_file_subtitle),
            onClick = {
                onDismiss()
                onFile()
            },
        )
        PvotSheetItem(
            title = stringResource(R.string.presets_import_paste),
            subtitle = stringResource(R.string.presets_import_paste_subtitle),
            onClick = {
                onDismiss()
                onPaste()
            },
        )
    }
}

@Composable
internal fun PasteDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.presets_paste_title),
        content = {
            PvotTextField(
                value = text,
                onValueChange = { text = it },
                label = stringResource(R.string.presets_paste_label),
                placeholder = stringResource(R.string.presets_paste_hint),
                singleLine = false,
                minLines = PASTE_MIN_LINES,
                maxLines = PASTE_MAX_LINES,
            )
        },
    ) {
        PvotDialogAction(
            label = stringResource(R.string.presets_action_cancel),
            onClick = onDismiss,
        )
        PvotDialogAction(
            label = stringResource(R.string.presets_import_action),
            onClick = {
                onDismiss()
                onImport(text)
            },
            style = PvotDialogActionStyle.Primary,
            enabled = text.isNotBlank(),
        )
    }
}

@Composable
internal fun ImportFailedDialog(reason: ImportFailure, onDismiss: () -> Unit) {
    PvotDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.presets_import_failed_title),
        message = stringResource(reason.messageRes),
    ) {
        PvotDialogAction(
            label = stringResource(R.string.presets_action_ok),
            onClick = onDismiss,
            style = PvotDialogActionStyle.Primary,
        )
    }
}

@Composable
internal fun PresetActionsSheet(
    preset: Preset,
    onEvent: (PresetsEvent) -> Unit,
    onRename: () -> Unit,
    onDismiss: () -> Unit,
) {
    PvotBottomSheet(visible = true, onDismissRequest = onDismiss, title = preset.name) {
        PvotSheetItem(
            title = stringResource(R.string.presets_edit_curve),
            subtitle = stringResource(R.string.presets_edit_curve_subtitle),
            onClick = {
                onEvent(PresetsEvent.EditCurve(preset))
                onDismiss()
            },
        )
        PvotSheetItem(
            title = stringResource(R.string.presets_action_rename),
            onClick = {
                onRename()
                onDismiss()
            },
        )
        PvotSheetItem(
            title = stringResource(R.string.presets_share),
            onClick = {
                onEvent(PresetsEvent.Share(preset))
                onDismiss()
            },
        )
        PvotSheetItem(
            title = stringResource(R.string.presets_action_delete),
            onClick = {
                onEvent(PresetsEvent.Delete(preset.id))
                onDismiss()
            },
            destructive = true,
        )
    }
}

private const val PASTE_MIN_LINES = 5
private const val PASTE_MAX_LINES = 8
