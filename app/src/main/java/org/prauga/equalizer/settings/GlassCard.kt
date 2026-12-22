package org.prauga.equalizer.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.slider.PvotSlider
import com.prauga.pvot.designsystem.effects.PvotGlassDefaults
import com.prauga.pvot.designsystem.effects.PvotGlassIntensity
import com.prauga.pvot.designsystem.theme.PvotSpacing
import kotlin.math.roundToInt
import org.prauga.equalizer.R

/** The glass stops, in order: Solid, Frosted, Glass. */
private val GlassStops =
    listOf(
        PvotGlassDefaults.SolidIntensity,
        PvotGlassDefaults.FrostedIntensity,
        PvotGlassDefaults.GlassIntensity,
    )

/** How close a saved level must be to count as a stop. */
private const val STOP_TOLERANCE = 0.001f

/** How much glass the bars show, as a three-stop slider. */
@Composable
internal fun GlassCard(
    intensity: Float,
    onIntensityChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val max = PvotGlassDefaults.maxIntensity()
    // The stop at or below the saved level, so an in-between value lands on a stop.
    val stop =
        GlassStops.indexOfLast { it <= intensity.coerceAtMost(max) + STOP_TOLERANCE }
            .coerceAtLeast(0)
    // Battery saver holds the bars solid whatever is saved here.
    val reduced = PvotGlassIntensity.isReduced()
    val title = stringResource(R.string.settings_glass_title)
    val stopName =
        stringResource(
            when (stop) {
                0 -> R.string.settings_glass_solid
                1 -> R.string.settings_glass_frosted
                else -> R.string.settings_glass_glass
            }
        )
    PvotCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().padding(PvotSpacing.L)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassTitle(reduced && max > 0f, Modifier.weight(1f))
                Text(
                    text = stopName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = PvotSpacing.M),
                )
            }
            if (max > 0f) {
                PvotSlider(
                    value = stop.toFloat(),
                    onValueChange = { onIntensityChange(GlassStops[it.roundToInt()]) },
                    valueRange = 0f..GlassStops.lastIndex.toFloat(),
                    steps = GlassStops.size - 2,
                    enabled = !reduced,
                    modifier =
                        Modifier.padding(top = PvotSpacing.S).semantics {
                            contentDescription = title
                            stateDescription = stopName
                        },
                )
            }
        }
    }
}

@Composable
private fun GlassTitle(reduced: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.settings_glass_title),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text =
                stringResource(
                    if (reduced) R.string.settings_glass_reduced
                    else R.string.settings_glass_subtitle
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = PvotSpacing.XS),
        )
    }
}
