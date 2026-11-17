package com.colourmatch.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.colourmatch.app.ui.theme.DeltaECloseTeal
import com.colourmatch.app.ui.theme.DeltaEExactGreen
import com.colourmatch.app.ui.theme.DeltaEFairAmber
import com.colourmatch.app.ui.theme.DeltaEFarRed
import com.colourmatch.app.ui.theme.StudioMonoTypography
import java.util.Locale

/**
 * Sleek pill displaying CIEDE2000 color difference (ΔE₀₀) and perceptual match quality.
 */
@Composable
fun DeltaEBadge(
    deltaE: Double,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (indicatorColor, label) = deltaEIndicatorAndLabel(deltaE)
    val formattedValue = String.format(Locale.US, "%.1f", deltaE)
    val text = if (compact) {
        "ΔE $formattedValue"
    } else {
        "ΔE $formattedValue · $label"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
            Text(
                text = text,
                style = StudioMonoTypography.readoutSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

private fun deltaEIndicatorAndLabel(deltaE: Double): Pair<Color, String> = when {
    deltaE < 1.0 -> DeltaEExactGreen to "Exact"
    deltaE < 2.0 -> DeltaEExactGreen to "Very Close"
    deltaE < 3.5 -> DeltaECloseTeal to "Close"
    deltaE < 6.0 -> DeltaEFairAmber to "Fair"
    else -> DeltaEFarRed to "Distinct"
}
