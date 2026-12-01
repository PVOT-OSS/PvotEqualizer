package org.prauga.equalizer

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.prauga.pvot.designsystem.components.PvotScreenScaffold
import com.prauga.pvot.designsystem.navigation.PvotNavBar
import com.prauga.pvot.designsystem.navigation.PvotTabItem
import com.prauga.pvot.designsystem.navigation.rememberPvotCompactNavState
import org.prauga.equalizer.editor.EqualizerScreen
import org.prauga.equalizer.presets.PresetsScreen
import org.prauga.equalizer.settings.SettingsScreen

/**
 * The app's frame: three tabs on the Pvot glass nav bar, over the accent's glow, with each screen
 * drawing edge to edge underneath. Each screen keeps itself clear of the status bar.
 */
@Composable
fun AppShell(modifier: Modifier = Modifier) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    // The bar eases compact after a short scroll toward the end, and back after a short scroll
    // up, at the top of a list, or on a new tab.
    val compactNav = rememberPvotCompactNavState(resetKey = selectedTab)

    PvotScreenScaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            PvotNavBar(
                selectedTab = selectedTab,
                onTabClick = { selectedTab = it },
                tabs = TABS,
                compact = compactNav.compact,
            )
        },
    ) {
        val screenModifier = Modifier.fillMaxSize().nestedScroll(compactNav.connection)

        when (selectedTab) {
            TAB_PRESETS -> PresetsScreen(screenModifier)
            TAB_SETTINGS -> SettingsScreen(screenModifier)
            else -> EqualizerScreen(screenModifier)
        }
    }
}

private val TABS =
    listOf(
        PvotTabItem(
            iconRes = R.drawable.ic_equalizer,
            labelRes = R.string.tab_equalizer,
            contentDescriptionRes = R.string.cd_equalizer,
            expandedIconRes = R.drawable.ic_equalizer_fill,
        ),
        PvotTabItem(
            iconRes = R.drawable.ic_presets,
            labelRes = R.string.tab_presets,
            contentDescriptionRes = R.string.cd_presets,
            expandedIconRes = R.drawable.ic_presets_fill,
        ),
        PvotTabItem(
            iconRes = R.drawable.ic_settings,
            labelRes = R.string.tab_settings,
            contentDescriptionRes = R.string.cd_settings,
            expandedIconRes = R.drawable.ic_settings_fill,
        ),
    )

private const val TAB_PRESETS = 1
private const val TAB_SETTINGS = 2
