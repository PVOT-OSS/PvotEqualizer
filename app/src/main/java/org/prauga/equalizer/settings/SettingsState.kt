package org.prauga.equalizer.settings

import org.prauga.equalizer.audio.EngineStatus

data class SettingsState(val settings: AppSettings, val engine: EngineStatus)
