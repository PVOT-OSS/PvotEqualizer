package org.prauga.equalizer.curve

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.prauga.equalizer.common.ApplicationScope
import org.prauga.equalizer.common.IoDispatcher
import org.prauga.equalizer.core.model.EqBands
import org.prauga.equalizer.core.model.EqMode
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.Preset
import timber.log.Timber

/**
 * Where the curves and the presets live between launches.
 *
 * Stored in SharedPreferences rather than a database: the whole payload is a few hundred bytes,
 * read once at startup and written a few times per minute at most. Reads and writes run in order on
 * one background thread. A malformed payload is treated as "nothing saved" rather than crashing the
 * app on launch.
 */
@Singleton
class EqLocalDataSource
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher io: CoroutineDispatcher,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val disk = io.limitedParallelism(1)
    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /** The curve saved for [mode], or a flat one. */
    suspend fun loadProfile(mode: EqMode): EqProfile =
        withContext(disk) {
            prefs.getString(profileKey(mode), null)?.let { decodeProfile(mode, it) }
                ?: EqBands.profile(mode)
        }

    fun saveProfile(profile: EqProfile, mode: EqMode) {
        val json =
            JSONObject().apply {
                put("preamp", profile.preampDb)
                put(
                    "gains",
                    JSONObject().apply {
                        profile.bands.forEach { put(it.frequencyHz.toString(), it.gainDb) }
                    },
                )
            }
        scope.launch(disk) { prefs.edit { putString(profileKey(mode), json.toString()) } }
    }

    suspend fun loadPresets(): List<Preset> =
        withContext(disk) {
            prefs.getString(KEY_PRESETS, null)?.let(::decodePresets).orEmpty()
        }

    fun savePresets(presets: List<Preset>) {
        val array = JSONArray().apply { presets.forEach { put(PresetJson.encode(it)) } }
        scope.launch(disk) { prefs.edit { putString(KEY_PRESETS, array.toString()) } }
    }

    private fun decodeProfile(mode: EqMode, raw: String): EqProfile? =
        try {
            val json = JSONObject(raw)
            val gains = json.optJSONObject("gains")
            val flat = EqBands.profile(mode, clamp(json.optDouble("preamp", 0.0), PREAMP_RANGE))
            flat.copy(
                bands =
                    flat.bands.map { band ->
                        val gain = gains?.optDouble(band.frequencyHz.toString(), 0.0) ?: 0.0
                        band.copy(gainDb = clamp(gain, GAIN_RANGE))
                    }
            )
        } catch (error: JSONException) {
            Timber.w(error, "stored %s curve is unreadable; starting flat", mode)
            null
        }

    private fun decodePresets(raw: String): List<Preset>? =
        try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(PresetJson::decode) }
        } catch (error: JSONException) {
            Timber.w(error, "stored presets are unreadable; starting with none")
            null
        }

    private fun clamp(value: Double, range: ClosedFloatingPointRange<Double>): Double =
        if (value.isFinite()) value.coerceIn(range) else 0.0

    private fun profileKey(mode: EqMode): String = "profile_${mode.name}"

    private companion object {
        const val PREFS_NAME = "eq_state"
        const val KEY_PRESETS = "presets"
        val PREAMP_RANGE = EqProfile.MIN_PREAMP_DB..EqProfile.MAX_PREAMP_DB
        val GAIN_RANGE = EqProfile.MIN_GAIN_DB..EqProfile.MAX_GAIN_DB
    }
}
