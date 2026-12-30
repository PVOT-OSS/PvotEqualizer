package org.prauga.equalizer.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.components.PvotSnackbarHost
import org.prauga.equalizer.R
import org.prauga.equalizer.curve.UndoAction

/**
 * Offers to take back [action] while it is set.
 *
 * Destructive actions in this app are one tap and immediate, so a change the user did not mean has
 * to be recoverable without a confirmation in front of every harmless action. The repository
 * decides how long the offer stands: when [action] goes back to null the snackbar leaves with it.
 */
@Composable
fun UndoSnackbar(action: UndoAction?, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val host = remember { SnackbarHostState() }
    val message = action?.let { stringResource(it.messageRes) }
    val undoLabel = stringResource(R.string.action_undo)
    val undo by rememberUpdatedState(onUndo)
    LaunchedEffect(action) {
        if (message != null) {
            val result =
                host.showSnackbar(message, undoLabel, duration = SnackbarDuration.Indefinite)
            if (result == SnackbarResult.ActionPerformed) undo()
        }
    }
    PvotSnackbarHost(hostState = host, modifier = modifier)
}
