package org.prauga.equalizer.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.prauga.pvot.designsystem.effects.PvotGlassDefaults
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.prauga.equalizer.common.ApplicationScope
import org.prauga.equalizer.common.IoDispatcher

/** The app's settings. [settings] is null until they have been read from disk. */
@Singleton
class SettingsRepository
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

    private val _settings = MutableStateFlow<AppSettings?>(null)
    val settings: StateFlow<AppSettings?> = _settings.asStateFlow()

    init {
        scope.launch(disk) {
            _settings.value =
                AppSettings(
                    glassIntensity = storedGlassIntensity(),
                    advancedMode = prefs.getBoolean(KEY_ADVANCED_MODE, false),
                    globalMode = prefs.getBoolean(KEY_GLOBAL_MODE, false),
                    introSeen = prefs.getBoolean(KEY_INTRO_SEEN, false),
                )
        }
    }

    fun setGlassIntensity(intensity: Float) =
        change({ it.copy(glassIntensity = intensity) }) {
            putFloat(KEY_GLASS_INTENSITY, intensity)
        }

    fun setAdvancedMode(enabled: Boolean) =
        change({ it.copy(advancedMode = enabled) }) { putBoolean(KEY_ADVANCED_MODE, enabled) }

    fun setGlobalMode(enabled: Boolean) =
        change({ it.copy(globalMode = enabled) }) { putBoolean(KEY_GLOBAL_MODE, enabled) }

    fun markIntroSeen() = change({ it.copy(introSeen = true) }) { putBoolean(KEY_INTRO_SEEN, true) }

    /** An older on/off setting carries over: on is Glass, off is Frosted. */
    private fun storedGlassIntensity(): Float =
        when {
            prefs.contains(KEY_GLASS_INTENSITY) ->
                prefs.getFloat(KEY_GLASS_INTENSITY, PvotGlassDefaults.defaultIntensity())
            prefs.contains(KEY_LIQUID_GLASS) ->
                if (prefs.getBoolean(KEY_LIQUID_GLASS, true)) PvotGlassDefaults.GlassIntensity
                else PvotGlassDefaults.FrostedIntensity
            else -> PvotGlassDefaults.defaultIntensity()
        }

    private fun change(
        transform: (AppSettings) -> AppSettings,
        write: SharedPreferences.Editor.() -> Unit,
    ) {
        _settings.update { it?.let(transform) }
        scope.launch(disk) { prefs.edit(action = write) }
    }

    private companion object {
        const val PREFS_NAME = "equalizer_preferences"
        const val KEY_LIQUID_GLASS = "liquid_glass"
        const val KEY_GLASS_INTENSITY = "glass_intensity"
        const val KEY_ADVANCED_MODE = "advanced_mode"
        const val KEY_GLOBAL_MODE = "global_mode"
        const val KEY_INTRO_SEEN = "intro_seen"
    }
}
