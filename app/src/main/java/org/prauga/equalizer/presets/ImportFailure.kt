package org.prauga.equalizer.presets

import androidx.annotation.StringRes
import org.prauga.equalizer.R

enum class ImportFailure(@StringRes val messageRes: Int) {
    UNREADABLE(R.string.presets_import_unreadable),
    TOO_LARGE(R.string.presets_import_too_large),
    NOT_A_PRESET(R.string.presets_import_failed_message),
}
