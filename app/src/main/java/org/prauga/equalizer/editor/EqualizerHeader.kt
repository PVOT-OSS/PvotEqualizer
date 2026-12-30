package org.prauga.equalizer.editor

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotSwitch
import com.prauga.pvot.designsystem.components.button.PvotButton
import com.prauga.pvot.designsystem.components.button.PvotButtonDefaults
import com.prauga.pvot.designsystem.components.button.PvotButtonStyle
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.R

/**
 * The title with the power switch beside it, what the engine is doing and where, and the actions:
 * the test sound, and the way out for an app that never shares its session.
 */
@Composable
internal fun EqualizerHeader(
    state: EqualizerState,
    onEvent: (EqualizerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = status(state)
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.eq_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            val powerLabel = stringResource(R.string.cd_power)
            PvotSwitch(
                checked = state.engine.enabled,
                onCheckedChange = { onEvent(EqualizerEvent.SetPower(it)) },
                modifier = Modifier.semantics { contentDescription = powerLabel },
            )
        }
        Text(
            text = statusText(state, status),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = PvotSpacing.XS),
        )
        Text(
            text = stringResource(R.string.eq_route, stringResource(state.outputRoute.labelRes)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HeaderActions(state, status == Status.UNSHARED, onEvent)
    }
}

/**
 * Text buttons pad their labels, so the row is pulled back by that padding to line the labels up
 * with the text above.
 */
@Composable
private fun HeaderActions(
    state: EqualizerState,
    offerAllApps: Boolean,
    onEvent: (EqualizerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inset =
        PvotButtonDefaults.TextContentPadding.calculateStartPadding(LocalLayoutDirection.current)
    Row(modifier = modifier.offset(x = -inset)) {
        PvotButton(
            text =
                stringResource(
                    if (state.previewPlaying) R.string.eq_preview_stop else R.string.eq_preview
                ),
            onClick = { onEvent(EqualizerEvent.TogglePreview) },
            style = PvotButtonStyle.Text,
        )
        if (offerAllApps) {
            PvotButton(
                text = stringResource(R.string.eq_try_all_apps),
                onClick = { onEvent(EqualizerEvent.TryAllApps) },
                style = PvotButtonStyle.Text,
            )
        }
    }
}

/** The service runs either way; without notifications nothing outside the app says so. */
@Composable
internal fun NotificationsOffCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    PvotCard(modifier = modifier) {
        Column(modifier = Modifier.padding(PvotSpacing.L)) {
            Text(
                text = stringResource(R.string.eq_notifications_off),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PvotButton(
                text = stringResource(R.string.eq_notifications_open_settings),
                onClick = { openNotificationSettings(context) },
                style = PvotButtonStyle.Text,
            )
        }
    }
}

/** What the engine is doing, worded so it never claims more than it can see. */
private enum class Status {
    FAILED,
    OFF,
    BYPASSED,
    GLOBAL,
    EQUALIZING,
    CONNECTED_IDLE,
    UNSHARED,
    WAITING,
}

private fun status(state: EqualizerState): Status {
    val engine = state.engine
    return when {
        engine.failure != null -> Status.FAILED
        !engine.enabled -> Status.OFF
        engine.bypassed -> Status.BYPASSED
        engine.global && engine.sessions > 0 -> Status.GLOBAL
        state.attachedApps.isNotEmpty() && state.musicPlaying -> Status.EQUALIZING
        state.attachedApps.isNotEmpty() -> Status.CONNECTED_IDLE
        state.musicPlaying -> Status.UNSHARED
        else -> Status.WAITING
    }
}

@Composable
private fun statusText(state: EqualizerState, status: Status): String {
    val apps = state.attachedApps.joinToString()
    return when (status) {
        Status.FAILED ->
            stringResource(
                R.string.eq_power_failed,
                state.engine.failure?.let { stringResource(it.messageRes) }.orEmpty(),
            )
        Status.OFF -> stringResource(R.string.eq_power_off)
        Status.BYPASSED -> stringResource(R.string.eq_power_bypassed)
        Status.GLOBAL -> stringResource(R.string.eq_power_global)
        Status.EQUALIZING -> stringResource(R.string.eq_power_connected, apps)
        Status.CONNECTED_IDLE -> stringResource(R.string.eq_power_connected_idle, apps)
        Status.UNSHARED -> stringResource(R.string.eq_power_unshared)
        Status.WAITING -> stringResource(R.string.eq_power_waiting)
    }
}

private fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    )
}
