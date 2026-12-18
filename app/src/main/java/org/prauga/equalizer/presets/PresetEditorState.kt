package org.prauga.equalizer.presets

import org.prauga.equalizer.core.model.EqProfile

/** A saved preset open in its own editor; nothing reaches the preset until it is saved. */
data class PresetEditorState(
    val presetId: String,
    val name: String,
    val profile: EqProfile,
    val selectedBandId: Int,
)
