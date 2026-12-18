package org.prauga.equalizer.audio

import android.media.audiofx.DynamicsProcessing
import kotlin.math.abs
import org.prauga.equalizer.core.dsp.DpBand
import timber.log.Timber

/** The `DynamicsProcessing` instances, one per attached session, and every call made on them. */
internal class DpEffects {

    enum class Outcome {
        ATTACHED,

        /** The effect HAL caps the pre-EQ at [CLAMPED_BANDS]; refit and try again. */
        CLAMPED,
        FAILED,
    }

    private val instances = LinkedHashMap<Int, DynamicsProcessing>()

    val sessions: Set<Int>
        get() = instances.keys

    fun create(sessionId: Int, bands: List<DpBand>, enabled: Boolean): Outcome {
        if (sessionId in instances) return Outcome.ATTACHED
        var effect: DynamicsProcessing? = null
        return try {
            val created = DynamicsProcessing(PRIORITY, sessionId, config(bands.size))
            effect = created
            created.setPreEqAllChannelsTo(eq(bands))
            if (bands.size > CLAMPED_BANDS && clamps(created, bands)) {
                Timber.i("effect HAL clamps pre-EQ to %d bands; refitting", CLAMPED_BANDS)
                dispose(created)
                Outcome.CLAMPED
            } else {
                created.setEnabled(enabled)
                instances[sessionId] = created
                Timber.i("created effect for session=%d", sessionId)
                Outcome.ATTACHED
            }
        } catch (@Suppress("TooGenericExceptionCaught") error: RuntimeException) {
            // Some devices reject the effect on some routes, and a remembered session may have
            // finished since we saw it.
            Timber.w(error, "could not create effect for session=%d", sessionId)
            effect?.let(::dispose)
            Outcome.FAILED
        }
    }

    /** Returns whether every effect took the new bands. */
    fun applyAll(bands: List<DpBand>): Boolean =
        instances.values
            .map { call("set the curve") { it.setPreEqAllChannelsTo(eq(bands)) } }
            .all { it }

    /** Returns whether every effect took the change. */
    fun setAllEnabled(enabled: Boolean): Boolean =
        instances.values.map { call("enable or disable") { it.setEnabled(enabled) } }.all { it }

    fun release(sessionId: Int) {
        instances.remove(sessionId)?.let(::dispose)
    }

    fun releaseAll() {
        instances.values.forEach(::dispose)
        instances.clear()
    }

    private fun config(bandCount: Int): DynamicsProcessing.Config =
        DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                CHANNELS,
                /* preEqInUse = */ true,
                /* preEqBandCount = */ bandCount,
                /* mbcInUse = */ false,
                /* mbcBandCount = */ 0,
                /* postEqInUse = */ false,
                /* postEqBandCount = */ 0,
                /* limiterInUse = */ true,
            )
            .setPreferredFrameDuration(FRAME_DURATION_MS)
            .setLimiterAllChannelsTo(
                DynamicsProcessing.Limiter(
                    /* inUse = */ true,
                    /* enabled = */ true,
                    /* linkGroup = */ 0,
                    /* attackTime = */ LIMITER_ATTACK_MS,
                    /* releaseTime = */ LIMITER_RELEASE_MS,
                    /* ratio = */ LIMITER_RATIO,
                    /* threshold = */ LIMITER_THRESHOLD_DB,
                    /* postGain = */ 0f,
                )
            )
            .build()

    private fun eq(bands: List<DpBand>): DynamicsProcessing.Eq {
        val eq = DynamicsProcessing.Eq(/* inUse= */ true, /* enabled= */ true, bands.size)
        bands.forEachIndexed { index, band ->
            eq.setBand(
                index,
                DynamicsProcessing.EqBand(
                    /* enabled = */ true,
                    /* cutoffFrequency = */ band.cutoffHz.toFloat(),
                    /* gain = */ band.gainDb.toFloat().coerceIn(-MAX_GAIN_DB, MAX_GAIN_DB),
                ),
            )
        }
        return eq
    }

    /**
     * Android 14+ effect HALs may cap pre-EQ at 32 bands, and the framework then clamps every
     * higher band index to the last one instead of failing. Band [CLAMPED_BANDS] - 1 is then left
     * holding whatever was written last, which reveals the cap.
     */
    private fun clamps(effect: DynamicsProcessing, bands: List<DpBand>): Boolean {
        val probe = CLAMPED_BANDS - 1
        val actual = effect.getPreEqBandByChannelIndex(0, probe).cutoffFrequency.toDouble()
        return abs(actual - bands[probe].cutoffHz) > CUTOFF_TOLERANCE_HZ
    }

    private fun dispose(effect: DynamicsProcessing) {
        call("disable") { effect.setEnabled(false) }
        effect.release()
    }

    /**
     * Runs an `AudioEffect` call and returns whether it worked. The framework reports native status
     * codes as bare `RuntimeException`s, so nothing narrower covers them.
     */
    @Suppress("TooGenericExceptionCaught")
    private inline fun call(what: String, block: () -> Unit): Boolean =
        try {
            block()
            true
        } catch (error: RuntimeException) {
            Timber.w(error, "effect refused to %s", what)
            false
        }

    companion object {
        const val CLAMPED_BANDS = 32
        private const val PRIORITY = 0
        private const val CHANNELS = 2
        private const val CUTOFF_TOLERANCE_HZ = 1.0
        private const val FRAME_DURATION_MS = 10f
        private const val LIMITER_ATTACK_MS = 1f
        private const val LIMITER_RELEASE_MS = 60f
        private const val LIMITER_RATIO = 10f
        private const val LIMITER_THRESHOLD_DB = -1f

        /**
         * The engine's own ceiling, applied before the band reaches `DynamicsProcessing` so an
         * out-of-range profile fails quietly instead of throwing. A preamp and a band can each be
         * 12 dB, so a curve can still exceed this and will be clamped rather than rejected.
         */
        private const val MAX_GAIN_DB = 12.0f
    }
}
