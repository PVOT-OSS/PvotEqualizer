package org.prauga.equalizer.audio

import androidx.annotation.StringRes
import org.prauga.equalizer.R

/** Why the engine is not doing what was asked. The exception behind it goes to the log. */
enum class EngineFailure(@StringRes val messageRes: Int) {
    /** The device refused an effect on this output or session. */
    ATTACH(R.string.engine_failure_attach),

    /** An attached effect refused the new curve. */
    CURVE(R.string.engine_failure_curve),

    /** An attached effect refused to be bypassed or resumed. */
    BYPASS(R.string.engine_failure_bypass),
}
