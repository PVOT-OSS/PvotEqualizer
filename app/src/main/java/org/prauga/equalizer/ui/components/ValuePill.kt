package org.prauga.equalizer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.prauga.pvot.designsystem.theme.PvotShapes
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.equalizer.R

/**
 * A number in a small tinted box.
 *
 * Values are what the eye looks for on this screen, so they get their own surface and the accent
 * colour instead of trailing a label as plain text.
 *
 * @param onClick When set, tapping the pill opens exact entry for that value
 */
@Composable
fun ValuePill(text: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val clickLabel = stringResource(R.string.action_enter_value)
    val touchable =
        if (onClick == null) {
            modifier
        } else {
            modifier
                .minimumInteractiveComponentSize()
                .clip(PvotShapes.Small)
                .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
        }
    Box(modifier = touchable, contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier.background(colors.primary.copy(alpha = FILL_ALPHA), PvotShapes.Small)
                    .padding(horizontal = PvotSpacing.M, vertical = PvotSpacing.XS),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
                maxLines = 1,
            )
        }
    }
}

private const val FILL_ALPHA = 0.14f
