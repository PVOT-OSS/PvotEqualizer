package org.prauga.equalizer.presets

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotSectionHeader
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.motion.pvotReveal
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.R
import org.prauga.equalizer.common.EqDimens
import org.prauga.equalizer.common.formatDb
import org.prauga.equalizer.core.model.Preset
import org.prauga.equalizer.curve.BuiltInCurve

@Composable
internal fun PresetList(
    state: PresetsState,
    onEvent: (PresetsEvent) -> Unit,
    onSave: () -> Unit,
    onImport: () -> Unit,
    onMore: (Preset) -> Unit,
    modifier: Modifier = Modifier,
) {
    PvotScreen(
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PvotScreenDefaults.contentPadding(
                top =
                    PvotScreenDefaults.TopPadding +
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            ),
    ) {
        item {
            Text(
                text = stringResource(R.string.presets_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth().pvotReveal(0),
            )
        }
        item {
            Actions(state.importing, onSave, onImport, Modifier.fillMaxWidth().pvotReveal(1))
        }
        builtInSection(onEvent)
        savedSection(state, onEvent, onMore)
    }
}

@Composable
private fun Actions(
    importing: Boolean,
    onSave: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
        ActionCard(
            iconRes = R.drawable.ic_preset_add,
            label = stringResource(R.string.presets_save),
            onClick = onSave,
            modifier = Modifier.weight(1f),
        )
        ActionCard(
            iconRes = R.drawable.ic_download,
            label =
                stringResource(
                    if (importing) R.string.presets_importing else R.string.presets_import
                ),
            onClick = onImport,
            modifier = Modifier.weight(1f),
            enabled = !importing,
        )
    }
}

private fun LazyListScope.builtInSection(onEvent: (PresetsEvent) -> Unit) {
    val curves = BuiltInCurve.entries
    item { Header(R.string.presets_section_builtin, reveal = 2) }
    items(curves.size) { index ->
        val curve = curves[index]
        PresetRow(
            title = stringResource(curve.nameRes),
            subtitle = stringResource(R.string.presets_subtitle, formatDb(curve.preampDb)),
            onClick = { onEvent(PresetsEvent.ApplyBuiltIn(curve)) },
            modifier = Modifier.pvotReveal(BUILT_IN_REVEAL + index),
        )
    }
}

private fun LazyListScope.savedSection(
    state: PresetsState,
    onEvent: (PresetsEvent) -> Unit,
    onMore: (Preset) -> Unit,
) {
    item { Header(R.string.presets_section_saved, reveal = SAVED_REVEAL - 1) }
    if (state.presets.isEmpty()) {
        item {
            PvotCard(modifier = Modifier.fillMaxWidth().pvotReveal(SAVED_REVEAL)) {
                Column(modifier = Modifier.fillMaxWidth().padding(PvotSpacing.L)) {
                    PvotEmptyContent(stringResource(R.string.presets_empty))
                }
            }
        }
    }
    items(state.presets.size, key = { state.presets[it].id }) { index ->
        val preset = state.presets[index]
        PresetRow(
            title = preset.name,
            subtitle = stringResource(R.string.presets_subtitle, formatDb(preset.preampDb)),
            onClick = { onEvent(PresetsEvent.Apply(preset)) },
            trailing = {
                IconButton(onClick = { onMore(preset) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more),
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            modifier = Modifier.pvotReveal(SAVED_REVEAL + index),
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

/** A card that reads as an action: icon and label, centred. */
@Composable
private fun ActionCard(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    PvotCard(modifier = modifier, onClick = onClick, enabled = enabled) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = PvotSpacing.M, vertical = PvotSpacing.L),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(EqDimens.IconSize),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.size(PvotSpacing.S))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PresetRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    PvotCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(PvotSpacing.L),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PvotSpacing.S),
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
            trailing?.invoke()
        }
    }
}

/** Reveal order: title, actions, built-in header, then the rows. */
private const val BUILT_IN_REVEAL = 3
private const val SAVED_REVEAL = 9
