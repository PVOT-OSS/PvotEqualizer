package org.prauga.equalizer.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.prauga.equalizer.R
import org.prauga.equalizer.common.ValueEntryDialog
import org.prauga.equalizer.common.frequencyLabel
import org.prauga.equalizer.core.model.EqProfile

@Composable
internal fun ExactValueDialog(
    target: ValueTarget,
    state: EqualizerState,
    onEvent: (EqualizerEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    val band = state.selectedBand
    when (target) {
        ValueTarget.Preamp ->
            ValueEntryDialog(
                title = stringResource(R.string.value_entry_preamp),
                initial = state.profile.preampDb,
                range = EqProfile.MIN_PREAMP_DB..EqProfile.MAX_PREAMP_DB,
                onDismiss = onDismiss,
                onConfirm = {
                    onEvent(EqualizerEvent.SetPreamp(it))
                    onDismiss()
                },
            )
        ValueTarget.Band ->
            ValueEntryDialog(
                title = stringResource(R.string.value_entry_band, frequencyLabel(band.frequencyHz)),
                initial = state.heardDb,
                range = EqProfile.MIN_GAIN_DB..EqProfile.MAX_GAIN_DB,
                onDismiss = onDismiss,
                onConfirm = {
                    onEvent(EqualizerEvent.SetBandGain(band.id, it))
                    onDismiss()
                },
            )
    }
}
