package org.prauga.equalizer.audio

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.prauga.equalizer.core.dsp.DEFAULT_SAMPLE_RATE_HZ
import org.prauga.equalizer.core.dsp.DpBandFit
import org.prauga.equalizer.core.dsp.DpFit
import org.prauga.equalizer.core.model.EqProfile
import timber.log.Timber

/**
 * The real engine: one `DynamicsProcessing` per audio session, using the pre-EQ stage for the curve
 * and the limiter so a boosted curve cannot push the signal past full scale.
 *
 * Every call is marshalled onto one background thread, because an audio effect must not be
 * configured from the UI thread and the calls would otherwise interleave. The band count is fixed
 * when an effect is created, which is why [DpBandFit] always returns exactly the count it is asked
 * for.
 */
class DynamicsProcessingEngine(
    dispatcher: CoroutineDispatcher,
    private val sampleRateHz: Double = DEFAULT_SAMPLE_RATE_HZ,
) : AudioEngine {

    private val scope = CoroutineScope(SupervisorJob() + dispatcher.limitedParallelism(1))
    private val _status = MutableStateFlow(EngineStatus())
    override val status: StateFlow<EngineStatus> = _status.asStateFlow()

    private val effects = DpEffects()

    /**
     * Sessions we have been told about, whether or not the equalizer was on at the time.
     *
     * A session id stays valid for as long as its track lives, so remembering it lets the equalizer
     * be switched off and on again without the user having to restart playback.
     */
    private val known = LinkedHashSet<Int>()
    private val packages = mutableMapOf<Int, String>()

    private var bandCount = DpBandFit.DEFAULT_BAND_COUNT
    private var profile: EqProfile = EqProfile.flat()
    private var fitted: DpFit? = null
    private var isEnabled = false
    private var isGlobal = false
    private var isBypassed = false
    private var failure: EngineFailure? = null

    override fun setEnabled(enabled: Boolean) = onEngineThread {
        isEnabled = enabled
        failure = null
        if (!enabled) isBypassed = false
        if (enabled) attachAll() else effects.releaseAll()
    }

    override fun setGlobal(global: Boolean) = onEngineThread {
        if (isGlobal != global) {
            isGlobal = global
            failure = null
            effects.releaseAll()
            if (isEnabled) attachAll()
        }
    }

    override fun setBypassed(bypassed: Boolean) = onEngineThread {
        isBypassed = bypassed && isEnabled
        if (!effects.setAllEnabled(!isBypassed)) failure = EngineFailure.BYPASS
    }

    override fun setProfile(profile: EqProfile) = onEngineThread {
        this.profile = profile
        fitted = null
        if (isEnabled && !effects.applyAll(fitNow().bands)) failure = EngineFailure.CURVE
    }

    override fun attach(sessionId: Int, packageName: String?) = onEngineThread {
        if (sessionId > 0) {
            known += sessionId
            if (packageName != null) packages[sessionId] = packageName
            Timber.i("attach session=%d enabled=%b", sessionId, isEnabled)
            if (isEnabled && !isGlobal) attachSession(sessionId, reportFailure = true)
        }
    }

    override fun detach(sessionId: Int) = onEngineThread {
        Timber.i("detach session=%d", sessionId)
        known -= sessionId
        effects.release(sessionId)
    }

    private fun onEngineThread(block: () -> Unit) {
        scope.launch {
            block()
            publish()
        }
    }

    private fun attachAll() {
        if (isGlobal) {
            attachSession(OUTPUT_MIX_SESSION, reportFailure = true)
        } else {
            // Re-attach to the sessions already playing instead of waiting for a broadcast that
            // will never come: the player announced its session once, at the start.
            for (sessionId in known.toList()) {
                if (!attachSession(sessionId, reportFailure = false)) known -= sessionId
            }
        }
    }

    /**
     * @param reportFailure whether a failure is worth telling the user about. A remembered session
     *   going away is not: its player ended the track, and the honest state is "waiting".
     * @return whether the effect is now attached to [sessionId]
     */
    private fun attachSession(sessionId: Int, reportFailure: Boolean): Boolean =
        when (effects.create(sessionId, fitNow().bands, enabled = !isBypassed)) {
            DpEffects.Outcome.ATTACHED -> {
                failure = null
                true
            }
            DpEffects.Outcome.CLAMPED -> {
                bandCount = DpEffects.CLAMPED_BANDS
                fitted = null
                effects.releaseAll()
                attachAll()
                sessionId in effects.sessions
            }
            DpEffects.Outcome.FAILED -> {
                if (reportFailure) failure = EngineFailure.ATTACH
                false
            }
        }

    private fun fitNow(): DpFit =
        fitted ?: DpBandFit.fit(profile, sampleRateHz, bandCount).also { fitted = it }

    private fun publish() {
        _status.value =
            EngineStatus(
                enabled = isEnabled,
                bandCount = fitted?.bands?.size ?: 0,
                sessions = effects.sessions.size,
                attachedPackages = effects.sessions.mapNotNull(packages::get).distinct().sorted(),
                failure = failure,
                global = isGlobal,
                bypassed = isBypassed,
            )
    }

    private companion object {
        const val OUTPUT_MIX_SESSION = 0
    }
}
