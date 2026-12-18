package org.prauga.equalizer.common

import com.prauga.pvot.coreui.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** This flow as screen state: loading until the first value, kept while the screen is visible. */
fun <T> Flow<T>.asUiState(scope: CoroutineScope): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

/** Survives a configuration change without restarting the upstream flows. */
private const val STOP_TIMEOUT_MS = 5_000L
