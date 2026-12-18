package org.prauga.equalizer.curve

/** Where the curve on the editor came from, until it is edited by hand. */
sealed interface CurveSource {
    data class BuiltIn(val curve: BuiltInCurve) : CurveSource

    data class Saved(val presetId: String) : CurveSource
}
