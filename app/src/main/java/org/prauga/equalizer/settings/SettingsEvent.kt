package org.prauga.equalizer.settings

sealed interface SettingsEvent {
    data class SetGlobalMode(val enabled: Boolean) : SettingsEvent

    data class SetAdvancedMode(val enabled: Boolean) : SettingsEvent

    data class SetGlassIntensity(val intensity: Float) : SettingsEvent
}
