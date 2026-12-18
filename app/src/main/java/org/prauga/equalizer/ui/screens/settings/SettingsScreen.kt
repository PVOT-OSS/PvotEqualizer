package org.prauga.equalizer.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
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
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.motion.pvotReveal
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.AppPreferences
import org.prauga.equalizer.BuildConfig
import org.prauga.equalizer.R
import org.prauga.equalizer.audio.EngineStatus
import org.prauga.equalizer.ui.screens.equalizer.EqualizerViewModel

@Composable
fun SettingsScreen(preferences: AppPreferences, modifier: Modifier = Modifier) {
    val viewModel: EqualizerViewModel = hiltViewModel()
    val status by viewModel.status.collectAsStateWithLifecycle()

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
        item {
            PvotSectionHeader(
                title = stringResource(R.string.settings_section_engine),
                modifier = Modifier.fillMaxWidth().pvotReveal(1),
            )
        }
        item {
            PvotCard(modifier = Modifier.fillMaxWidth().pvotReveal(2)) {
                SettingsRow(
                    title = stringResource(R.string.settings_engine_title),
                    subtitle = engineSubtitle(status),
                    value = engineValue(status),
                )
            }
        }
        item {
            SwitchCard(
                title = stringResource(R.string.settings_global_title),
                subtitle = stringResource(R.string.settings_global_subtitle),
                checked = preferences.globalMode,
                onCheckedChange = viewModel::setGlobalMode,
                modifier = Modifier.fillMaxWidth().pvotReveal(3),
            )
        }
        item {
            PvotSectionHeader(
                title = stringResource(R.string.settings_section_bands),
                modifier = Modifier.fillMaxWidth().pvotReveal(4),
            )
        }
        item {
            SwitchCard(
                title = stringResource(R.string.settings_advanced_title),
                subtitle = stringResource(R.string.settings_advanced_subtitle),
                checked = preferences.advancedMode,
                onCheckedChange = preferences::updateAdvancedMode,
                modifier = Modifier.fillMaxWidth().pvotReveal(5),
            )
        }
        item {
            PvotSectionHeader(
                title = stringResource(R.string.settings_section_appearance),
                modifier = Modifier.fillMaxWidth().pvotReveal(6),
            )
        }
        item {
            SwitchCard(
                title = stringResource(R.string.settings_glass_title),
                subtitle = stringResource(R.string.settings_glass_subtitle),
                checked = preferences.liquidGlass,
                onCheckedChange = preferences::updateLiquidGlass,
                modifier = Modifier.fillMaxWidth().pvotReveal(7),
            )
        }
        item {
            PvotSectionHeader(
                title = stringResource(R.string.settings_section_about),
                modifier = Modifier.fillMaxWidth().pvotReveal(8),
            )
        }
        item {
            PvotCard(modifier = Modifier.fillMaxWidth().pvotReveal(9)) {
                SettingsRow(
                    title = stringResource(R.string.settings_version_title),
                    value = BuildConfig.VERSION_NAME,
                )
            }
        }
    }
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
private fun engineSubtitle(status: EngineStatus): String =
    when {
        status.failure != null -> stringResource(status.failure.messageRes)
        !status.enabled -> stringResource(R.string.settings_engine_subtitle_off)
        else ->
            pluralStringResource(
                R.plurals.settings_engine_bands,
                status.bandCount,
                status.bandCount,
            )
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
