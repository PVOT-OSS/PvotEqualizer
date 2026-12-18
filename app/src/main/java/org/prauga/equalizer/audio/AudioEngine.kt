package org.prauga.equalizer.audio

import kotlinx.coroutines.flow.StateFlow
import org.prauga.equalizer.core.model.EqProfile

/**
 * The boundary between the app and the sound.
 *
 * Everything is fire-and-forget and runs on the engine's own thread: callers are UI and broadcast
 * receivers, both of which must not touch an audio effect directly. [status] is the only thing to
 * read back.
 */
interface AudioEngine {

    val status: StateFlow<EngineStatus>

    /** Off releases every effect instance. */
    fun setEnabled(enabled: Boolean)

    /** Harmless when the engine is off or nothing is attached. */
    fun setProfile(profile: EqProfile)

    /** Attaches to an audio session, if the engine is on. */
    fun attach(sessionId: Int, packageName: String?)

    /**
     * Switches between one effect on the output mix (session 0, which reaches apps that never
     * announce a session but is deprecated and not honoured by every device) and one per announced
     * session. Never both, or announced sessions would be equalized twice.
     */
    fun setGlobal(global: Boolean)

    /**
     * Passes audio through untouched while keeping every effect attached, for an A/B comparison
     * that leaves the curve alone. Turning the equalizer off clears it.
     */
    fun setBypassed(bypassed: Boolean)

    /** Releases the effect for an audio session that has closed. */
    fun detach(sessionId: Int)
}
