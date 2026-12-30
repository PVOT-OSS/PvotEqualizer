package org.prauga.equalizer.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.prauga.equalizer.audio.AppLabels
import org.prauga.equalizer.audio.EngineStatus
import org.prauga.equalizer.audio.EqController
import org.prauga.equalizer.audio.NotificationAccess
import org.prauga.equalizer.audio.OutputRoute
import org.prauga.equalizer.audio.OutputRouteSource
import org.prauga.equalizer.audio.PlaybackActivitySource
import org.prauga.equalizer.audio.PreviewPlayer
import org.prauga.equalizer.common.asUiState
import org.prauga.equalizer.core.dsp.DEFAULT_SAMPLE_RATE_HZ
import org.prauga.equalizer.core.dsp.ProfileResponse
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.curve.CurveEdit
import org.prauga.equalizer.curve.CurveRepository
import org.prauga.equalizer.curve.CurveSource
import org.prauga.equalizer.curve.CurveState
import org.prauga.equalizer.curve.UndoAction
import org.prauga.equalizer.settings.AppSettings
import org.prauga.equalizer.settings.SettingsRepository

@HiltViewModel
class EqualizerViewModel
@Inject
constructor(
    private val curves: CurveRepository,
    private val settings: SettingsRepository,
    private val equalizer: EqController,
    private val preview: PreviewPlayer,
    private val notifications: NotificationAccess,
    routes: OutputRouteSource,
    playback: PlaybackActivitySource,
    labels: AppLabels,
) : ViewModel() {

    private val selectedBandId = MutableStateFlow<Int?>(null)
    private val notificationsShown = MutableStateFlow(true)
    private val _effects = Channel<EqualizerEffect>(Channel.BUFFERED)
    val effects: Flow<EqualizerEffect> = _effects.receiveAsFlow()

    private val editing: Flow<Editing> =
        combine(curves.state.filterNotNull(), curves.undo, selectedBandId, ::Editing)

    private val surroundings: Flow<Surroundings> =
        combine(
            routes.route(),
            musicPlaying(playback),
            equalizer.status.map { it.attachedPackages }.distinctUntilChanged().map(labels::of),
            notificationsShown,
            preview.playing,
            ::Surroundings,
        )

    val state: StateFlow<UiState<EqualizerState>> =
        combine(editing, settings.settings.filterNotNull(), equalizer.status, surroundings, ::build)
            .asUiState(viewModelScope)

    init {
        refreshNotifications()
        // Ask only once the switch has actually changed. Prompting from inside the toggle gesture
        // can have the dialog steal the tap, and the release land back on the switch.
        viewModelScope.launch {
            equalizer.status
                .map { it.enabled }
                .distinctUntilChanged()
                .filter { it }
                .collect {
                    if (notifications.needsPermission()) {
                        _effects.send(EqualizerEffect.RequestNotificationPermission)
                    }
                    refreshNotifications()
                }
        }
    }

    fun onEvent(event: EqualizerEvent) {
        when (event) {
            is EqualizerEvent.SetPower -> equalizer.setEnabled(event.on)
            EqualizerEvent.TogglePreview -> preview.toggle()
            EqualizerEvent.StopPreview -> preview.stop()
            is EqualizerEvent.SelectBand -> selectedBandId.value = event.bandId
            is EqualizerEvent.SetBandGain ->
                curves.apply(CurveEdit.BandGain(event.bandId, event.targetDb))
            is EqualizerEvent.ResetBand -> curves.apply(CurveEdit.ResetBand(event.bandId))
            is EqualizerEvent.SetPreamp -> curves.apply(CurveEdit.Preamp(event.preampDb))
            EqualizerEvent.FixClipping -> fixClipping()
            is EqualizerEvent.ApplyBuiltIn -> curves.apply(CurveEdit.ApplyBuiltIn(event.curve))
            is EqualizerEvent.ApplyPreset -> curves.apply(CurveEdit.ApplyPreset(event.preset))
            EqualizerEvent.Undo -> curves.undo()
            EqualizerEvent.DismissIntro -> settings.markIntroSeen()
            EqualizerEvent.TryAllApps -> settings.setGlobalMode(true)
            EqualizerEvent.Resumed -> refreshNotifications()
        }
    }

    override fun onCleared() {
        preview.stop()
    }

    private fun fixClipping() {
        val profile = curves.state.value?.profile ?: return
        val peak = ProfileResponse(profile, DEFAULT_SAMPLE_RATE_HZ).peakDb()
        curves.apply(CurveEdit.Preamp(profile.preampDb - peak.coerceAtLeast(0.0)))
    }

    private fun refreshNotifications() {
        viewModelScope.launch { notificationsShown.value = notifications.shown() }
    }

    /**
     * Whether music is playing at all, which no app has to tell us: it tells an app that never
     * shared its session apart from silence, and a session we are attached to apart from one whose
     * player has gone. Polled only while the equalizer is on.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun musicPlaying(playback: PlaybackActivitySource): Flow<Boolean> =
        equalizer.status
            .map { it.enabled && !it.bypassed && !it.global }
            .distinctUntilChanged()
            .flatMapLatest { on -> if (on) playback.musicActive() else flowOf(false) }

    private fun build(
        editing: Editing,
        settings: AppSettings,
        engine: EngineStatus,
        surroundings: Surroundings,
    ): EqualizerState {
        val curve = editing.curve
        val profile = curve.profile
        val selected =
            profile.bands.firstOrNull { it.id == editing.selectedBandId } ?: profile.bands.first()
        val response = ProfileResponse(profile, DEFAULT_SAMPLE_RATE_HZ)
        val heard = response.dbAt(selected.frequencyHz)
        return EqualizerState(
            engine = engine,
            profile = profile,
            selectedBand = selected,
            heardDb = heard,
            heardRange =
                (EqProfile.MIN_GAIN_DB + heard - selected.gainDb)..(EqProfile.MAX_GAIN_DB + heard -
                        selected.gainDb),
            clippingDb = response.peakDb().coerceAtLeast(0.0),
            preset = presetLabel(curve),
            presets = curve.presets,
            undo = editing.undo,
            outputRoute = surroundings.route,
            musicPlaying = surroundings.musicPlaying,
            attachedApps = surroundings.attachedApps,
            notificationsShown = surroundings.notificationsShown,
            previewPlaying = surroundings.previewPlaying,
            showIntro = !settings.introSeen,
        )
    }

    private fun presetLabel(curve: CurveState): EqualizerState.PresetLabel? =
        when (val source = curve.source) {
            is CurveSource.BuiltIn -> EqualizerState.PresetLabel.BuiltIn(source.curve)
            is CurveSource.Saved ->
                curve.presets
                    .firstOrNull { it.id == source.presetId }
                    ?.let { EqualizerState.PresetLabel.Saved(it.name) }
            null -> null
        }

    private class Editing(val curve: CurveState, val undo: UndoAction?, val selectedBandId: Int?)

    private class Surroundings(
        val route: OutputRoute,
        val musicPlaying: Boolean,
        val attachedApps: List<String>,
        val notificationsShown: Boolean,
        val previewPlaying: Boolean,
    )
}
