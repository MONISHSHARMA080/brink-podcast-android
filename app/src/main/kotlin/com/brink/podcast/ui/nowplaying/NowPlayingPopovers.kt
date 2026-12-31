package com.brink.podcast.ui.nowplaying

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import java.util.Locale

private val SleepTimerPresets = listOf<Int?>(null, 15, 30, 45, 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SleepTimerPopover(
    backdrop: Backdrop,
    remainingMs: Long?,
    onSelectMinutes: (Int?) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val unselectedPillColor = rememberPopoverPillColor()
    val subtitle = remainingMs?.let { "${formatDuration(it)} remaining" }

    NowPlayingPopoverContainer(
        backdrop = backdrop,
        title = "Sleep Timer",
        subtitle = subtitle,
        onClose = onClose,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val activeMinutes = remainingMs?.let { ((it + 59_999L) / 60_000L).toInt() }
            SleepTimerPresets.forEach { minutes ->
                val label = if (minutes == null) "Off" else "$minutes min"
                val isSelected = if (minutes == null) {
                    remainingMs == null
                } else {
                    activeMinutes != null && activeMinutes in (minutes - 1)..minutes
                }
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) colors.textPrimary else unselectedPillColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onSelectMinutes(minutes) },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) colors.bgCanvas else colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingPopoverContainer(
    backdrop: Backdrop,
    title: String,
    onClose: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalBrinkColors.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val blurRadius = if (LiquidGlassTokens.isShaderActive(glassiness)) (12f * glassiness).dp else 0.dp

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(24.dp),
        contentColor = colors.textPrimary,
        blurRadiusOverride = blurRadius,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                            color = colors.textPrimary.copy(alpha = 0.68f),
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun rememberPopoverPillColor(): Color {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    return when {
        !LiquidGlassTokens.isShaderActive(glassiness) -> colors.surfacePill
        isDark -> Color.White.copy(alpha = 0.14f)
        else -> Color.Black.copy(alpha = 0.08f)
    }
}

internal fun formatSpeedLabel(speed: Float): String {
    val formatted = String.format(Locale.US, "%.2f", speed)
        .trimEnd('0')
        .trimEnd('.')
    return "${formatted}×"
}
