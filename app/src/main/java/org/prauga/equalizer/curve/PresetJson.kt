package org.prauga.equalizer.curve

import java.util.UUID
import org.json.JSONException
import org.json.JSONObject
import org.prauga.equalizer.core.model.EqMode
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.core.model.Preset
import timber.log.Timber

/**
 * The stored and shared form of a preset.
 *
 * This is a file format, so it is versioned and forgiving: unknown fields are ignored, missing ones
 * fall back to defaults, out-of-range values are clamped, and anything unreadable or written by a
 * newer version returns null rather than throwing.
 */
object PresetJson {

    private const val VERSION = 1
    private const val KIND = "pvot-preset"
    private const val INDENT = 2

    fun encode(preset: Preset): JSONObject =
        JSONObject().apply {
            put("kind", KIND)
            put("version", VERSION)
            put("id", preset.id)
            put("name", preset.name)
            put("mode", preset.mode.name)
            put("preamp", preset.preampDb)
            put(
                "gains",
                JSONObject().apply {
                    preset.gains.forEach { (frequency, gain) -> put(frequency.toString(), gain) }
                },
            )
        }

    fun decode(json: JSONObject): Preset? {
        val name = json.optString("name").trim().take(Preset.MAX_NAME_LENGTH)
        val supported =
            json.optString("kind", KIND) == KIND && json.optInt("version", VERSION) <= VERSION
        if (name.isEmpty() || !supported) return null
        return Preset(
            id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = name,
            mode =
                EqMode.entries.firstOrNull { it.name == json.optString("mode") } ?: EqMode.SIMPLE,
            preampDb =
                finiteOrZero(json.optDouble("preamp", 0.0))
                    .coerceIn(EqProfile.MIN_PREAMP_DB, EqProfile.MAX_PREAMP_DB),
            gains = gains(json.optJSONObject("gains")),
        )
    }

    /** Pretty-printed so a shared preset is readable if someone opens it as text. */
    fun encodeToString(preset: Preset): String = encode(preset).toString(INDENT)

    fun decodeFromString(text: String): Preset? =
        try {
            decode(JSONObject(text))
        } catch (error: JSONException) {
            Timber.d(error, "not a preset file")
            null
        }

    private fun gains(raw: JSONObject?): Map<Double, Double> = buildMap {
        raw?.keys()?.forEach { key ->
            val hz = key.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
            val gain = raw.optDouble(key, 0.0)
            if (hz != null && gain.isFinite()) {
                put(hz, gain.coerceIn(EqProfile.MIN_GAIN_DB, EqProfile.MAX_GAIN_DB))
            }
        }
    }

    private fun finiteOrZero(value: Double): Double = if (value.isFinite()) value else 0.0
}
