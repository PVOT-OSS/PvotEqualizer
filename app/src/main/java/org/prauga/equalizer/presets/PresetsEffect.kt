package org.prauga.equalizer.presets

sealed interface PresetsEffect {
    data class ImportFailed(val reason: ImportFailure) : PresetsEffect

    /** Hand [text] to the system share sheet. */
    data class Share(val name: String, val text: String) : PresetsEffect
}
