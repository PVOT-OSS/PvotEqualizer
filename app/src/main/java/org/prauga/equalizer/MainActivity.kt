package org.prauga.equalizer

import android.os.Bundle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.prauga.pvot.designsystem.effects.LocalPvotGlassIntensity
import com.prauga.pvot.designsystem.effects.PvotGlassDefaults
import com.prauga.pvot.designsystem.platform.PvotBaseActivity
import com.prauga.pvot.designsystem.theme.PvotAppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch
import org.prauga.equalizer.audio.EqController
import org.prauga.equalizer.settings.SettingsRepository

@AndroidEntryPoint
class MainActivity : PvotBaseActivity() {

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var equalizer: EqController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The equalizer was running when the app was last closed: bring it back without making the
        // user find the switch again.
        lifecycleScope.launch { equalizer.restore() }
        setPvotContent {
            val current by settings.settings.collectAsStateWithLifecycle()
            val intensity = current?.glassIntensity ?: PvotGlassDefaults.defaultIntensity()
            CompositionLocalProvider(LocalPvotGlassIntensity provides intensity) {
                PvotAppTheme { AppShell() }
            }
        }
    }
}
