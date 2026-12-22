package org.prauga.equalizer.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import com.prauga.pvot.designsystem.components.PvotScreenDefaults
import com.prauga.pvot.designsystem.theme.PvotSpacing

/** A screen's padding: clear of the status bar above, and of both navigation bars below. */
@Composable
fun screenPadding(): PaddingValues =
    PvotScreenDefaults.contentPadding(
        top =
            PvotScreenDefaults.TopPadding +
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
        bottom =
            PvotScreenDefaults.contentPadding().calculateBottomPadding() +
                PvotSpacing.L +
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
    )
