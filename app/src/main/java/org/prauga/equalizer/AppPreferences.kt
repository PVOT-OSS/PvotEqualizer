package org.prauga.equalizer

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.prauga.pvot.designsystem.effects.PvotGlassDefaults
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import org.prauga.equalizer.core.model.EqMode

/** The app's settings, kept in SharedPreferences and observable from Compose. */
@Singleton
class AppPreferences @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * How much glass, one of the three Pvot stops: Solid, Frosted or Glass. Read through
     * `ProvidePvotGlassIntensity`, which also holds it to what the device can draw. An older
     * on/off setting carries over: on is Glass, off is Frosted.
     */
    var glassIntensity by mutableFloatStateOf(
        when {
            prefs.contains(KEY_GLASS_INTENSITY) ->
                prefs.getFloat(KEY_GLASS_INTENSITY, PvotGlassDefaults.defaultIntensity())
            prefs.contains(KEY_LIQUID_GLASS) ->
                if (prefs.getBoolean(KEY_LIQUID_GLASS, true)) PvotGlassDefaults.GlassIntensity
                else PvotGlassDefaults.FrostedIntensity
            else -> PvotGlassDefaults.defaultIntensity()
        }
    )
        private set

    fun updateGlassIntensity(value: Float) {
        prefs.edit { putFloat(KEY_GLASS_INTENSITY, value) }
        glassIntensity = value
    }

    /** Whether the editor offers up to ten bands instead of six. */
    var advancedMode by mutableStateOf(prefs.getBoolean(KEY_ADVANCED_MODE, false))
        private set

    fun updateAdvancedMode(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ADVANCED_MODE, enabled) }
        advancedMode = enabled
    }

    /** Whether the engine attaches to the whole output mix instead of announced sessions. */
    var globalMode by mutableStateOf(prefs.getBoolean(KEY_GLOBAL_MODE, false))
        private set

    fun updateGlobalMode(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_GLOBAL_MODE, enabled) }
        globalMode = enabled
    }

    var introSeen by mutableStateOf(prefs.getBoolean(KEY_INTRO_SEEN, false))
        private set

    fun markIntroSeen() {
        prefs.edit { putBoolean(KEY_INTRO_SEEN, true) }
        introSeen = true
    }

    /** The editor's band allowance, derived from [advancedMode]. */
    val mode: EqMode
        get() = if (advancedMode) EqMode.ADVANCED else EqMode.SIMPLE

    private companion object {
        const val PREFS_NAME = "equalizer_preferences"
        const val KEY_LIQUID_GLASS = "liquid_glass"
        const val KEY_GLASS_INTENSITY = "glass_intensity"
        const val KEY_ADVANCED_MODE = "advanced_mode"
        const val KEY_GLOBAL_MODE = "global_mode"
        const val KEY_INTRO_SEEN = "intro_seen"
    }
}
