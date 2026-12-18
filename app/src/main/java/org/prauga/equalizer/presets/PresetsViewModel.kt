package org.prauga.equalizer.presets

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.prauga.equalizer.common.asUiState
import org.prauga.equalizer.core.dsp.withTargetGain
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.curve.CurveEdit
import org.prauga.equalizer.curve.CurveRepository
import org.prauga.equalizer.curve.PresetFileSource
import org.prauga.equalizer.curve.PresetJson

@HiltViewModel
class PresetsViewModel
@Inject
constructor(private val curves: CurveRepository, private val files: PresetFileSource) :
    ViewModel() {

    private val editor = MutableStateFlow<PresetEditorState?>(null)
    private val importing = MutableStateFlow(false)
    private val _effects = Channel<PresetsEffect>(Channel.BUFFERED)
    val effects: Flow<PresetsEffect> = _effects.receiveAsFlow()

    val state: StateFlow<UiState<PresetsState>> =
        combine(curves.state.filterNotNull(), curves.undo, editor, importing) {
                curve,
                undo,
                editing,
                busy ->
                PresetsState(curve.presets, undo, editing, busy)
            }
            .asUiState(viewModelScope)

    fun onEvent(event: PresetsEvent) {
        when (event) {
            is PresetsEvent.ApplyBuiltIn -> curves.apply(CurveEdit.ApplyBuiltIn(event.curve))
            is PresetsEvent.Apply -> curves.apply(CurveEdit.ApplyPreset(event.preset))
            is PresetsEvent.Save -> curves.apply(CurveEdit.SavePreset(event.name))
            is PresetsEvent.Rename -> curves.apply(CurveEdit.RenamePreset(event.id, event.name))
            is PresetsEvent.Delete -> curves.apply(CurveEdit.DeletePreset(event.id))
            PresetsEvent.Undo -> curves.undo()
            is PresetsEvent.ImportFile -> importFile(event.uri, event.fallbackName)
            is PresetsEvent.ImportText ->
                viewModelScope.launch { importText(event.text, event.fallbackName) }
            is PresetsEvent.Share ->
                _effects.trySend(
                    PresetsEffect.Share(event.preset.name, PresetJson.encodeToString(event.preset))
                )
            is PresetsEvent.EditCurve -> {
                val profile = event.preset.toProfile()
                editor.value =
                    PresetEditorState(
                        event.preset.id,
                        event.preset.name,
                        profile,
                        profile.bands.first().id,
                    )
            }
            is PresetsEvent.Editor -> onEditorEvent(event)
        }
    }

    private fun onEditorEvent(event: PresetsEvent.Editor) {
        val current = editor.value ?: return
        editor.value =
            when (event) {
                is PresetsEvent.Editor.SelectBand -> current.copy(selectedBandId = event.bandId)
                is PresetsEvent.Editor.SetBandGain ->
                    current.copy(
                        profile = current.profile.withTargetGain(event.bandId, event.targetDb)
                    )
                is PresetsEvent.Editor.ResetBand ->
                    current.copy(profile = current.profile.withTargetGain(event.bandId, 0.0))
                is PresetsEvent.Editor.SetPreamp ->
                    current.copy(
                        profile =
                            current.profile.copy(
                                preampDb =
                                    event.preampDb.coerceIn(
                                        EqProfile.MIN_PREAMP_DB,
                                        EqProfile.MAX_PREAMP_DB,
                                    )
                            )
                    )
                PresetsEvent.Editor.Save -> {
                    curves.apply(CurveEdit.UpdatePresetCurve(current.presetId, current.profile))
                    null
                }
                PresetsEvent.Editor.Cancel -> null
            }
    }

    private fun importFile(uri: Uri, fallbackName: String) {
        viewModelScope.launch {
            importing.value = true
            try {
                when (val read = files.read(uri)) {
                    is PresetFileSource.Result.Text -> importText(read.text, fallbackName)
                    PresetFileSource.Result.Unreadable -> fail(ImportFailure.UNREADABLE)
                    PresetFileSource.Result.TooLarge -> fail(ImportFailure.TOO_LARGE)
                }
            } finally {
                importing.value = false
            }
        }
    }

    private suspend fun importText(text: String, fallbackName: String) {
        if (!curves.importPreset(text, fallbackName)) fail(ImportFailure.NOT_A_PRESET)
    }

    private suspend fun fail(reason: ImportFailure) {
        _effects.send(PresetsEffect.ImportFailed(reason))
    }
}
