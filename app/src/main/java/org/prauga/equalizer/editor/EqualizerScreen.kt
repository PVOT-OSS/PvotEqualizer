package org.prauga.equalizer.editor

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.motion.pvotReveal
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.common.EqDimens
import org.prauga.equalizer.common.UndoBar

/**
 * The equalizer screen: a header with the power switch, the curve, then the controls for the whole
 * curve and for the band currently selected on it.
 *
 * Bands sit at fixed frequencies, so the only thing to adjust is gain: dragged on the graph, nudged
 * with the slider, or typed exactly.
 */
@Composable
fun EqualizerScreen(
    modifier: Modifier = Modifier,
    viewModel: EqualizerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.onEvent(EqualizerEvent.Resumed)
        }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EqualizerEffect.RequestNotificationPermission ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(EqualizerEvent.Resumed) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onEvent(EqualizerEvent.StopPreview) }
    DisposableEffect(viewModel) { onDispose { viewModel.onEvent(EqualizerEvent.StopPreview) } }

    when (val current = state) {
        is UiState.Success -> EqualizerContent(current.data, viewModel::onEvent, modifier)
        UiState.Loading,
        is UiState.Error -> Unit
    }
}

@Composable
private fun EqualizerContent(
    state: EqualizerState,
    onEvent: (EqualizerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var valueTarget by remember { mutableStateOf<ValueTarget?>(null) }
    var presetPickerVisible by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        EqualizerList(
            state = state,
            onEvent = onEvent,
            onEnterValue = { valueTarget = it },
            onPickPreset = { presetPickerVisible = true },
        )
        state.undo?.let { action ->
            UndoBar(
                message = stringResource(action.messageRes),
                onUndo = { onEvent(EqualizerEvent.Undo) },
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .padding(horizontal = PvotSpacing.L)
                        .padding(bottom = EqDimens.UndoBarBottomOffset)
                        .fillMaxWidth(),
            )
        }
    }

    if (state.showIntro) IntroDialog(onDismiss = { onEvent(EqualizerEvent.DismissIntro) })
    valueTarget?.let { target ->
        ExactValueDialog(target, state, onEvent, onDismiss = { valueTarget = null })
    }
    if (presetPickerVisible) {
        PresetPickerSheet(state, onEvent, onDismiss = { presetPickerVisible = false })
    }
}

@Composable
private fun EqualizerList(
    state: EqualizerState,
    onEvent: (EqualizerEvent) -> Unit,
    onEnterValue: (ValueTarget) -> Unit,
    onPickPreset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A tall phone gets a taller plot; a short one keeps the controls above the fold.
    val window = LocalWindowInfo.current.containerSize
    val curveHeight =
        with(LocalDensity.current) { (window.height * CURVE_HEIGHT_FRACTION).toDp() }
            .coerceIn(EqDimens.CurveMinHeight, EqDimens.CurveMaxHeight)
    PvotScreen(
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PvotScreenDefaults.contentPadding(
                top =
                    PvotScreenDefaults.TopPadding +
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            ),
    ) {
        item { EqualizerHeader(state, onEvent, Modifier.fillMaxWidth().pvotReveal(0)) }
        if (state.engine.enabled && !state.notificationsShown) {
            item { NotificationsOffCard(Modifier.fillMaxWidth().pvotReveal(1)) }
        }
        item { CurveCard(state, curveHeight, onEvent, Modifier.fillMaxWidth().pvotReveal(1)) }
        item { PresetDropdown(state.preset, onPickPreset, Modifier.pvotReveal(2)) }
        item {
            PreampCard(
                preampDb = state.profile.preampDb,
                onEvent = onEvent,
                onEnterValue = { onEnterValue(ValueTarget.Preamp) },
                modifier = Modifier.fillMaxWidth().pvotReveal(REVEAL_PREAMP),
            )
        }
        item {
            BandCard(
                state = state,
                onEvent = onEvent,
                onEnterValue = { onEnterValue(ValueTarget.Band) },
                modifier = Modifier.fillMaxWidth().pvotReveal(REVEAL_BAND),
            )
        }
    }
}

private const val CURVE_HEIGHT_FRACTION = 0.36f
private const val REVEAL_PREAMP = 3
private const val REVEAL_BAND = 4
