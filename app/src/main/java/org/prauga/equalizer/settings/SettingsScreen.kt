package org.prauga.equalizer.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotSectionHeader
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.motion.pvotReveal
import com.prauga.pvot.designsystem.theme.PvotSpacing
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
        engineSection(state, onEvent)
        switchSection(
            headerRes = R.string.settings_section_bands,
            titleRes = R.string.settings_advanced_title,
            subtitleRes = R.string.settings_advanced_subtitle,
            checked = state.settings.advancedMode,
            onCheckedChange = { onEvent(SettingsEvent.SetAdvancedMode(it)) },
            reveal = REVEAL_BANDS,
        )
        switchSection(
            headerRes = R.string.settings_section_appearance,
            titleRes = R.string.settings_glass_title,
            subtitleRes = R.string.settings_glass_subtitle,
            checked = state.settings.liquidGlass,
            onCheckedChange = { onEvent(SettingsEvent.SetLiquidGlass(it)) },
            reveal = REVEAL_APPEARANCE,
        )
        item { Header(R.string.settings_section_about, reveal = REVEAL_ABOUT) }
        item {
            PvotCard(modifier = Modifier.fillMaxWidth().pvotReveal(REVEAL_ABOUT + 1)) {
                SettingsRow(
                    title = stringResource(R.string.settings_version_title),
                    value = BuildConfig.VERSION_NAME,
                )
            }
        }
    }
}

private fun LazyListScope.engineSection(state: SettingsState, onEvent: (SettingsEvent) -> Unit) {
    item { Header(R.string.settings_section_engine, reveal = 1) }
    item {
        PvotCard(modifier = Modifier.fillMaxWidth().pvotReveal(2)) {
            SettingsRow(
                title = stringResource(R.string.settings_engine_title),
                subtitle = engineSubtitle(state.engine),
                value = engineValue(state.engine),
            )
        }
    }
    item {
        SwitchCard(
            title = stringResource(R.string.settings_global_title),
            subtitle = stringResource(R.string.settings_global_subtitle),
            checked = state.settings.globalMode,
            onCheckedChange = { onEvent(SettingsEvent.SetGlobalMode(it)) },
            modifier = Modifier.fillMaxWidth().pvotReveal(REVEAL_GLOBAL),
        )
    }
}

/** A section header with one switch card under it, revealed in turn from [reveal]. */
private fun LazyListScope.switchSection(
    @StringRes headerRes: Int,
    @StringRes titleRes: Int,
    @StringRes subtitleRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    reveal: Int,
) {
    item { Header(headerRes, reveal = reveal) }
    item {
        SwitchCard(
            title = stringResource(titleRes),
            subtitle = stringResource(subtitleRes),
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.fillMaxWidth().pvotReveal(reveal + 1),
        )
    }
}

@Composable
private fun Header(@StringRes titleRes: Int, reveal: Int, modifier: Modifier = Modifier) {
    PvotSectionHeader(
        title = stringResource(titleRes),
        modifier = modifier.fillMaxWidth().pvotReveal(reveal),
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
        else ->
            pluralStringResource(
                R.plurals.settings_engine_bands,
                status.bandCount,
                status.bandCount,
            )
    }
}

/** One switch, with the whole card as its touch target and its title as its label. */
@Composable
private fun SwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    PvotCard(modifier = modifier) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .toggleable(
                        value = checked,
                        role = Role.Switch,
                        onValueChange = onCheckedChange,
                    )
                    .padding(PvotSpacing.L),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PvotSpacing.L),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = PvotSpacing.XS),
                )
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(PvotSpacing.L),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PvotSpacing.L),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = PvotSpacing.XS),
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val REVEAL_GLOBAL = 3
private const val REVEAL_BANDS = 4
private const val REVEAL_APPEARANCE = 6
private const val REVEAL_ABOUT = 8
