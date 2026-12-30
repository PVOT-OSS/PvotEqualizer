package org.prauga.equalizer.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.components.list.PvotSwitchRow
import com.prauga.pvot.designsystem.motion.pvotReveal
import org.prauga.equalizer.BuildConfig
import org.prauga.equalizer.R
import org.prauga.equalizer.audio.EngineStatus

@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        is UiState.Success -> SettingsContent(current.data, viewModel::onEvent, modifier)
        UiState.Loading,
        is UiState.Error -> Unit
    }
}

@Composable
private fun SettingsContent(
    state: SettingsState,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    PvotScreen(
        modifier = modifier,
        contentPadding =
            PvotScreenDefaults.contentPadding(
                top =
                    PvotScreenDefaults.TopPadding +
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            ),
    ) {
        item {
            Text(
                text = stringResource(R.string.tab_settings),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth().pvotReveal(0),
            )
        }
        item { EngineGroup(state, onEvent, Modifier.fillMaxWidth().pvotReveal(1)) }
        item {
            SwitchGroup(
                titleRes = R.string.settings_section_bands,
                rowTitleRes = R.string.settings_advanced_title,
                summaryRes = R.string.settings_advanced_subtitle,
                checked = state.settings.advancedMode,
                onCheckedChange = { onEvent(SettingsEvent.SetAdvancedMode(it)) },
                modifier = Modifier.fillMaxWidth().pvotReveal(2),
            )
        }
        item {
            SwitchGroup(
                titleRes = R.string.settings_section_appearance,
                rowTitleRes = R.string.settings_glass_title,
                summaryRes = R.string.settings_glass_subtitle,
                checked = state.settings.liquidGlass,
                onCheckedChange = { onEvent(SettingsEvent.SetLiquidGlass(it)) },
                modifier = Modifier.fillMaxWidth().pvotReveal(REVEAL_APPEARANCE),
            )
        }
        item {
            PvotListGroup(
                modifier = Modifier.fillMaxWidth().pvotReveal(REVEAL_ABOUT),
                title = stringResource(R.string.settings_section_about),
            ) {
                item {
                    PvotListRow(
                        title = stringResource(R.string.settings_version_title),
                        trailing = { Value(BuildConfig.VERSION_NAME) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EngineGroup(
    state: SettingsState,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    PvotListGroup(modifier = modifier, title = stringResource(R.string.settings_section_engine)) {
        item {
            PvotListRow(
                title = stringResource(R.string.settings_engine_title),
                supportingText = engineSubtitle(state.engine),
                trailing = { Value(engineValue(state.engine)) },
            )
        }
        item {
            PvotSwitchRow(
                title = stringResource(R.string.settings_global_title),
                summary = stringResource(R.string.settings_global_subtitle),
                checked = state.settings.globalMode,
                onCheckedChange = { onEvent(SettingsEvent.SetGlobalMode(it)) },
            )
        }
    }
}

/** A titled group holding one setting that switches on and off. */
@Composable
private fun SwitchGroup(
    @StringRes titleRes: Int,
    @StringRes rowTitleRes: Int,
    @StringRes summaryRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    PvotListGroup(modifier = modifier, title = stringResource(titleRes)) {
        item {
            PvotSwitchRow(
                title = stringResource(rowTitleRes),
                summary = stringResource(summaryRes),
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
private fun Value(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun engineValue(status: EngineStatus): String =
    when {
        status.failure != null -> stringResource(R.string.settings_engine_value_failed)
        !status.enabled -> stringResource(R.string.settings_engine_value_off)
        status.sessions == 0 -> stringResource(R.string.settings_engine_value_waiting)
        else ->
            pluralStringResource(
                R.plurals.settings_engine_sessions,
                status.sessions,
                status.sessions,
            )
    }

@Composable
private fun engineSubtitle(status: EngineStatus): String {
    val failure = status.failure
    return when {
        failure != null -> stringResource(failure.messageRes)
        !status.enabled -> stringResource(R.string.settings_engine_subtitle_off)
        status.bandCount == 0 -> stringResource(R.string.settings_engine_subtitle_idle)
        else ->
            pluralStringResource(
                R.plurals.settings_engine_bands,
                status.bandCount,
                status.bandCount,
            )
    }
}

private const val REVEAL_APPEARANCE = 3
private const val REVEAL_ABOUT = 4
