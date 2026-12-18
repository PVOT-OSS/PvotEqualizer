package org.prauga.equalizer.presets

import org.prauga.equalizer.core.model.Preset
import org.prauga.equalizer.curve.UndoAction

/**
 * @param editor The preset open in the curve editor, if any
 * @param importing Whether a picked file is being read
 */
data class PresetsState(
    val presets: List<Preset>,
    val undo: UndoAction?,
    val editor: PresetEditorState?,
    val importing: Boolean,
)
