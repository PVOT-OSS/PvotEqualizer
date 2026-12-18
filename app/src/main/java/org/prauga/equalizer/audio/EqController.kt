package org.prauga.equalizer.audio

import android.content.Context
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.prauga.equalizer.common.ApplicationScope
import org.prauga.equalizer.core.model.EqProfile
import org.prauga.equalizer.settings.SettingsRepository

/**
 * Turns "the user wants the equalizer on" into what that means: a saved choice, a running service
 * holding the session receiver, and an enabled engine. Safe to call from any thread.
 */
@Singleton
class EqController
@Inject
constructor(
    @ApplicationContext context: Context,
    private val engine: AudioEngine,
    private val power: PowerLocalDataSource,
    settings: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) {
    private val appContext = context.applicationContext

    val status: StateFlow<EngineStatus> = engine.status

    init {
        scope.launch {
            settings.settings
                .filterNotNull()
                .map { it.globalMode }
                .distinctUntilChanged()
                .collect(engine::setGlobal)
        }
    }

    /**
     * Saves the choice before starting the service, so a start the system refuses still turns the
     * equalizer on the next time the app opens.
     */
    fun setEnabled(enabled: Boolean) {
        power.savePowerOn(enabled)
        if (enabled) {
            ContextCompat.startForegroundService(appContext, EqService.intent(appContext))
            engine.setEnabled(true)
        } else {
            engine.setEnabled(false)
            appContext.stopService(EqService.intent(appContext))
        }
    }

    /** Turns the equalizer back on if it was on when the app last ran. */
    suspend fun restore() {
        if (power.loadPowerOn()) setEnabled(true)
    }

    suspend fun wasOn(): Boolean = power.loadPowerOn()

    fun setProfile(profile: EqProfile) = engine.setProfile(profile)

    fun setBypassed(bypassed: Boolean) = engine.setBypassed(bypassed)
}
