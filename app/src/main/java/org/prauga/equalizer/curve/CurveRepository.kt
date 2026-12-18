package org.prauga.equalizer.curve

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.prauga.equalizer.audio.EqController
import org.prauga.equalizer.common.ApplicationScope
import org.prauga.equalizer.common.DefaultDispatcher
import org.prauga.equalizer.core.model.EqMode
import org.prauga.equalizer.settings.SettingsRepository

/**
 * The single source of truth for the curves and presets.
 *
 * Edits apply to [state] at once and reach the engine straight away; they are written to disk
 * shortly after, once a drag has settled. The grid in use follows the advanced-mode setting both
 * ways: changing the setting switches grids, and applying a preset from the other grid changes the
 * setting.
 */
@Singleton
class CurveRepository
@Inject
constructor(
    private val local: EqLocalDataSource,
    private val settings: SettingsRepository,
    private val equalizer: EqController,
    @ApplicationScope private val scope: CoroutineScope,
    @DefaultDispatcher private val compute: CoroutineDispatcher,
) {
    private val lock = Any()
    private val _state = MutableStateFlow<CurveState?>(null)

    /** Null until the saved curves have been read. */
    val state: StateFlow<CurveState?> = _state.asStateFlow()

    private val _undo = MutableStateFlow<UndoAction?>(null)

    /** The last change that can still be taken back. */
    val undo: StateFlow<UndoAction?> = _undo.asStateFlow()
    private var undoSnapshot: CurveState? = null
    private var undoTimeout: Job? = null

    init {
        scope.launch {
            val mode = settings.settings.filterNotNull().first().mode
            _state.value =
                CurveState(
                    mode = mode,
                    profiles = EqMode.entries.associateWith { local.loadProfile(it) },
                    presets = local.loadPresets(),
                )
            keepInSync()
        }
    }

    fun apply(edit: CurveEdit) {
        synchronized(lock) {
            val before = _state.value ?: return
            _state.value = before.after(edit)
            val action = edit.undoAction ?: return
            undoSnapshot = before
            _undo.value = action
            undoTimeout?.cancel()
            undoTimeout = scope.launch {
                delay(UNDO_TIMEOUT_MS)
                synchronized(lock) { clearUndo() }
            }
        }
    }

    /**
     * Imports a preset from shared text: our own JSON, or an AutoEQ parametric or graphic export,
     * named [fallbackName] when the text carries no name. Returns false when the text is none of
     * those.
     */
    suspend fun importPreset(text: String, fallbackName: String): Boolean {
        val mode = _state.value?.mode ?: return false
        val preset =
            withContext(compute) {
                PresetJson.decodeFromString(text) ?: AutoEqImport.toPreset(text, mode, fallbackName)
            }
        preset?.let { apply(CurveEdit.Import(it)) }
        return preset != null
    }

    fun undo() {
        synchronized(lock) {
            val snapshot = undoSnapshot ?: return
            clearUndo()
            _state.value = snapshot
        }
    }

    private fun clearUndo() {
        undoSnapshot = null
        undoTimeout?.cancel()
        _undo.value = null
    }

    @OptIn(FlowPreview::class)
    private fun keepInSync() {
        val loaded = _state.filterNotNull()
        scope.launch {
            loaded.map { it.profile }.distinctUntilChanged().collect(equalizer::setProfile)
        }
        scope.launch {
            loaded.map { it.presets }.distinctUntilChanged().drop(1).collect(local::savePresets)
        }
        // One debounced writer per grid, so switching grids mid-drag cannot drop the other's save.
        for (mode in EqMode.entries) {
            scope.launch {
                loaded
                    .map { it.profiles.getValue(mode) }
                    .distinctUntilChanged()
                    .drop(1)
                    .debounce(SAVE_DEBOUNCE_MS)
                    .collect { local.saveProfile(it, mode) }
            }
        }
        scope.launch {
            settings.settings
                .filterNotNull()
                .map { it.mode }
                .distinctUntilChanged()
                .collect { mode -> _state.update { it?.copy(mode = mode) } }
        }
        scope.launch {
            loaded
                .map { it.mode }
                .distinctUntilChanged()
                .collect { mode ->
                    if (settings.settings.value?.mode != mode) {
                        settings.setAdvancedMode(mode == EqMode.ADVANCED)
                    }
                }
        }
    }

    private companion object {
        const val SAVE_DEBOUNCE_MS = 400L
        const val UNDO_TIMEOUT_MS = 6_000L
    }
}
