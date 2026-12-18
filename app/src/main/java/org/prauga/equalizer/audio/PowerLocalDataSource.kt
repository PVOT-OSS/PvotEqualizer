package org.prauga.equalizer.audio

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
import org.prauga.equalizer.common.ApplicationScope
import org.prauga.equalizer.common.IoDispatcher

/**
 * Whether the user last left the equalizer on.
 *
 * Kept in a file of its own so backup can leave it out: a restored phone must not switch the
 * equalizer on by itself.
 */
@Singleton
class PowerLocalDataSource
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher io: CoroutineDispatcher,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val disk = io.limitedParallelism(1)
    private val prefs: SharedPreferences by lazy { openMigrated() }

    suspend fun loadPowerOn(): Boolean = withContext(disk) { prefs.getBoolean(KEY_POWER, false) }

    fun savePowerOn(on: Boolean) {
        scope.launch(disk) { prefs.edit { putBoolean(KEY_POWER, on) } }
    }

    /** Moves the flag out of the curve's file, where earlier versions kept it. */
    private fun openMigrated(): SharedPreferences {
        val power = context.getSharedPreferences(POWER_PREFS_NAME, Context.MODE_PRIVATE)
        val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        if (legacy.contains(KEY_POWER)) {
            val on = legacy.getBoolean(KEY_POWER, false)
            power.edit { putBoolean(KEY_POWER, on) }
            legacy.edit { remove(KEY_POWER) }
        }
        return power
    }

    private companion object {
        const val POWER_PREFS_NAME = "eq_power"
        const val LEGACY_PREFS_NAME = "eq_state"
        const val KEY_POWER = "power_on"
    }
}
