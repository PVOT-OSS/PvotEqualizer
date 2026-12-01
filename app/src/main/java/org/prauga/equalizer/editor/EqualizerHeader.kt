package org.prauga.equalizer.editor

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotSwitch
import com.prauga.pvot.designsystem.components.button.PvotButton
import com.prauga.pvot.designsystem.components.button.PvotButtonStyle
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.R

/** The title, what the engine is doing and where, the test sound, and the power switch. */
@Composable
internal fun EqualizerHeader(
    state: EqualizerState,
    onEvent: (EqualizerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PvotSpacing.L),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.eq_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = statusText(state),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = PvotSpacing.XS),
            )
            Text(
                text =
                    stringResource(R.string.eq_route, stringResource(state.outputRoute.labelRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PvotButton(
                text =
                    stringResource(
                        if (state.previewPlaying) R.string.eq_preview_stop else R.string.eq_preview
                    ),
                onClick = { onEvent(EqualizerEvent.TogglePreview) },
                style = PvotButtonStyle.Text,
                modifier = Modifier.offset(x = -PvotSpacing.M),
            )
        }
        val powerLabel = stringResource(R.string.cd_power)
        PvotSwitch(
            checked = state.engine.enabled,
            onCheckedChange = { onEvent(EqualizerEvent.SetPower(it)) },
            modifier = Modifier.semantics { contentDescription = powerLabel },
        )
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

@Composable
private fun statusText(state: EqualizerState): String {
    val engine = state.engine
    val failure = engine.failure
    return when {
        failure != null ->
            stringResource(R.string.eq_power_failed, stringResource(failure.messageRes))
        !engine.enabled -> stringResource(R.string.eq_power_off)
        engine.bypassed -> stringResource(R.string.eq_power_bypassed)
        engine.global && engine.sessions > 0 -> stringResource(R.string.eq_power_global)
        engine.attachedPackages.isNotEmpty() ->
            stringResource(R.string.eq_power_connected, engine.attachedPackages.joinToString())
        state.unsharedPlayback -> stringResource(R.string.eq_power_unshared)
        else -> stringResource(R.string.eq_power_waiting)
    }
}

private fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    )
}
