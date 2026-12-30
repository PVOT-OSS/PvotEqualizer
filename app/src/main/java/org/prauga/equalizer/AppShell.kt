package org.prauga.equalizer

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.prauga.pvot.designsystem.effects.pvotGlassBackdrop
import com.prauga.pvot.designsystem.effects.rememberPvotGlassBackdrop
import com.prauga.pvot.designsystem.motion.PvotDurations
import com.prauga.pvot.designsystem.motion.PvotMotion
import com.prauga.pvot.designsystem.navigation.PvotNavBar
import com.prauga.pvot.designsystem.navigation.PvotTabItem
import org.prauga.equalizer.editor.EqualizerScreen
import org.prauga.equalizer.presets.PresetsScreen
import org.prauga.equalizer.settings.SettingsScreen

/** Pixels of scroll in one event before the nav bar reacts, so a jitter doesn't flip it. */
private const val SCROLL_THRESHOLD = 4f

/**
 * The app's frame: three tabs on a glass nav bar, with each screen drawing edge to edge underneath
 * it.
 */
@Composable
fun AppShell(modifier: Modifier = Modifier) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var navCompact by rememberSaveable { mutableStateOf(false) }
    // Swiping up through a list shrinks the nav bar out of the way; swiping back down restores it.
    val scrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -SCROLL_THRESHOLD) navCompact = true
                else if (available.y > SCROLL_THRESHOLD) navCompact = false
                return Offset.Zero
            }
        }
    }
    val backdrop = rememberPvotGlassBackdrop()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        // Screens handle their own insets and draw under the bar; the backdrop lets the glass
        // bar frost them.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            PvotNavBar(
                selectedTab = selectedTab,
                onTabClick = {
                    selectedTab = it
                    navCompact = false
                },
                tabs = TABS,
                compact = navCompact,
                backdrop = backdrop,
            )
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .pvotGlassBackdrop(backdrop)
                    .background(MaterialTheme.colorScheme.background)
        ) {
            val screenModifier =
                Modifier.fillMaxSize()
                    .nestedScroll(scrollConnection)
                    .padding(top = innerPadding.calculateTopPadding())

            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(PvotDurations.Short, easing = PvotMotion.Settle),
                label = "tab",
            ) { tab ->
                when (tab) {
                    TAB_PRESETS -> PresetsScreen(screenModifier)
                    TAB_SETTINGS -> SettingsScreen(screenModifier)
                    else -> EqualizerScreen(screenModifier)
                }
            }
        }
    }
}

private val TABS =
    listOf(
        PvotTabItem(
            iconRes = R.drawable.ic_equalizer,
            labelRes = R.string.tab_equalizer,
            contentDescriptionRes = R.string.cd_equalizer,
        ),
        PvotTabItem(
            iconRes = R.drawable.ic_presets,
            labelRes = R.string.tab_presets,
            contentDescriptionRes = R.string.cd_presets,
        ),
        PvotTabItem(
            iconRes = R.drawable.ic_settings,
            labelRes = R.string.tab_settings,
            contentDescriptionRes = R.string.cd_settings,
        ),
    )

private const val TAB_PRESETS = 1
private const val TAB_SETTINGS = 2
