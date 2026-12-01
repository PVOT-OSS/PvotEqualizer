package org.prauga.equalizer.presets

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.R
import org.prauga.equalizer.common.EqDimens
import org.prauga.equalizer.common.UndoBar
import org.prauga.equalizer.core.model.Preset

/**
 * Saved curves. Tapping one applies it; "Edit curve" opens it in its own editor at the band count
 * it was saved with, rather than shrinking the editor into a sheet.
 */
@Composable
fun PresetsScreen(modifier: Modifier = Modifier, viewModel: PresetsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    var importFailure by remember { mutableStateOf<ImportFailure?>(null) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PresetsEffect.ImportFailed -> importFailure = effect.reason
                is PresetsEffect.Share -> share(context, resources, effect)
            }
        }
    }
    when (val current = state) {
        is UiState.Success -> PresetsContent(current.data, viewModel::onEvent, modifier)
        UiState.Loading,
        is UiState.Error -> Unit
    }
    importFailure?.let { ImportFailedDialog(it, onDismiss = { importFailure = null }) }
}

/** Which sheet or dialog the screen has open; only one at a time. */
@Stable
private class PresetsOverlays {
    var naming by mutableStateOf<NameTarget?>(null)
    var actionsFor by mutableStateOf<Preset?>(null)
    var importSheet by mutableStateOf(false)
    var paste by mutableStateOf(false)
}

@Composable
private fun PresetsContent(
    state: PresetsState,
    onEvent: (PresetsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val overlays = remember { PresetsOverlays() }
    Box(modifier = modifier.fillMaxSize()) {
        PresetList(
            state = state,
            onEvent = onEvent,
            onSave = { overlays.naming = NameTarget(presetId = null, initial = "") },
            onImport = { overlays.importSheet = true },
            onMore = { overlays.actionsFor = it },
        )
        state.undo?.let { action ->
            UndoBar(
                message = stringResource(action.messageRes),
                onUndo = { onEvent(PresetsEvent.Undo) },
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .padding(horizontal = PvotSpacing.L)
                        .navigationBarsPadding()
                        .padding(bottom = EqDimens.UndoBarBottomOffset)
                        .fillMaxWidth(),
            )
        }
    }
    Overlays(overlays, onEvent)
    state.editor?.let { PresetCurveEditor(it, onEvent) }
}

@Composable
private fun Overlays(overlays: PresetsOverlays, onEvent: (PresetsEvent) -> Unit) {
    val fallbackName = stringResource(R.string.presets_imported_name)
    val openPreset =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) onEvent(PresetsEvent.ImportFile(uri, fallbackName))
        }
    overlays.naming?.let { target ->
        NameDialog(
            target = target,
            onDismiss = { overlays.naming = null },
            onConfirm = { name ->
                onEvent(
                    target.presetId?.let { PresetsEvent.Rename(it, name) }
                        ?: PresetsEvent.Save(name)
                )
                overlays.naming = null
            },
        )
    }
    if (overlays.importSheet) {
        ImportSheet(
            onDismiss = { overlays.importSheet = false },
            onFile = { openPreset.launch(IMPORT_MIME_TYPES) },
            onPaste = { overlays.paste = true },
        )
    }
    if (overlays.paste) {
        PasteDialog(
            onDismiss = { overlays.paste = false },
            onImport = { onEvent(PresetsEvent.ImportText(it, fallbackName)) },
        )
    }
    overlays.actionsFor?.let { preset ->
        PresetActionsSheet(
            preset = preset,
            onEvent = onEvent,
            onRename = {
                overlays.naming = NameTarget(presetId = preset.id, initial = preset.name)
            },
            onDismiss = { overlays.actionsFor = null },
        )
    }
}

private fun share(context: Context, resources: Resources, effect: PresetsEffect.Share) {
    val share =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_SUBJECT,
                resources.getString(R.string.presets_share_subject, effect.name),
            )
            putExtra(Intent.EXTRA_TEXT, effect.text)
        }
    context.startActivity(Intent.createChooser(share, resources.getString(R.string.presets_share)))
}

private val IMPORT_MIME_TYPES =
    arrayOf("application/json", "text/plain", "application/octet-stream")
