package org.prauga.equalizer

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.prauga.pvot.designsystem.effects.ProvidePvotGlassIntensity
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
        // The theme is dark only, so the system bar icons stay light whatever the system is set to.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // The equalizer was running when the app was last closed: bring it back without making the
        // user find the switch again.
        lifecycleScope.launch { equalizer.restore() }
        setPvotContent {
            val current by settings.settings.collectAsStateWithLifecycle()
            val intensity = current?.glassIntensity ?: PvotGlassDefaults.defaultIntensity()
            PvotAppTheme {
                // The preference, held to the device: solid under battery saver.
                ProvidePvotGlassIntensity(intensity) { AppShell() }
            }
        }
    }
}
