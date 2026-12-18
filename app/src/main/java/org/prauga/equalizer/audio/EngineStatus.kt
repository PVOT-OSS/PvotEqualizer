package org.prauga.equalizer.audio

/**
 * What the engine is doing, for the screen to show honestly.
 *
 * @param enabled Whether the user has the equalizer on
 * @param bandCount Engine bands the current profile was fitted onto
 * @param sessions Audio sessions the effect is attached to right now
 * @param attachedPackages Apps whose audio is being equalized, as far as they told us
 * @param failure Why the engine is not doing what was asked, if it is not
 * @param global Whether the effect is on the whole output mix (session 0) instead of per app
 * @param bypassed Whether the effect is attached but passing audio through untouched
 */
data class EngineStatus(
    val enabled: Boolean = false,
    val bandCount: Int = 0,
    val sessions: Int = 0,
    val attachedPackages: List<String> = emptyList(),
    val failure: EngineFailure? = null,
    val global: Boolean = false,
    val bypassed: Boolean = false,
)
