package org.prauga.equalizer.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import org.prauga.equalizer.audio.EqController
import org.prauga.equalizer.common.asUiState

@HiltViewModel
class SettingsViewModel
@Inject
constructor(private val settings: SettingsRepository, equalizer: EqController) : ViewModel() {

    val state: StateFlow<UiState<SettingsState>> =
        combine(settings.settings.filterNotNull(), equalizer.status, ::SettingsState)
            .asUiState(viewModelScope)

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetGlobalMode -> settings.setGlobalMode(event.enabled)
            is SettingsEvent.SetAdvancedMode -> settings.setAdvancedMode(event.enabled)
            is SettingsEvent.SetGlassIntensity -> settings.setGlassIntensity(event.intensity)
        }
    }
}
