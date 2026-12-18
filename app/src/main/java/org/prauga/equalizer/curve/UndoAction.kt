package org.prauga.equalizer.curve

import androidx.annotation.StringRes
import org.prauga.equalizer.R

/** The last change that can be taken back, named in the undo bar. */
enum class UndoAction(@StringRes val messageRes: Int) {
    PRESET_DELETED(R.string.undo_preset_deleted),
    PRESET_APPLIED(R.string.undo_preset_applied),
    BAND_RESET(R.string.undo_band_reset),
}
