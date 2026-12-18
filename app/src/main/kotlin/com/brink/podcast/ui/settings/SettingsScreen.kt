package com.brink.podcast.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSlider
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.brink.podcast.model.ThemeMode
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.roundToInt

private val PlaybackSpeedOptions = listOf(1.0f, 1.1f, 1.2f, 1.5f, 2.0f)
private val SkipBackwardOptions = listOf(10, 15, 30)
private val SkipForwardOptions = listOf(15, 30, 45, 60)

@Composable
fun SettingsScreen(
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
    viewModel: SettingsViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomContentPadding.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displaySmall,
                )
                Text(
                    text = "Tune Liquid Glass optics, playback defaults, and local storage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Section 1: Appearance & Liquid Glass
        item(key = "appearance_section") {
            SettingsSectionCard(title = "Appearance & Liquid Glass") {
                LiveLiquidGlassPreviewCard(glassiness = settings.glassiness)

                Spacer(Modifier.height(16.dp))

                val percentage = (settings.glassiness * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Glassiness",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = glassinessTierLabel(settings.glassiness),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "$percentage%",
                        style = tabularTextStyle(MaterialTheme.typography.titleMedium),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(Modifier.height(8.dp))

                LiquidGlassSlider(
                    value = settings.glassiness,
                    onValueChange = viewModel::setGlassiness,
                    onValueChangeFinished = viewModel::commitGlassiness,
                    activeColor = MaterialTheme.colorScheme.primary,
                    inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "0% Solid",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "100% Full Liquid Glass",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(mode.name) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Section 2: Playback & Audio
        item(key = "playback_section") {
            SettingsSectionCard(title = "Playback & Audio") {
                Text(
                    text = "Default Playback Speed",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlaybackSpeedOptions) { speed ->
                        val selected = kotlin.math.abs(settings.defaultPlaybackSpeed - speed) < 0.01f
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setDefaultPlaybackSpeed(speed) },
                            label = {
                                Text(
                                    text = "${"%.1f".format(speed)}×",
                                    style = tabularTextStyle(MaterialTheme.typography.labelLarge),
                                )
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Skip Backward",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkipBackwardOptions.forEach { seconds ->
                        FilterChip(
                            selected = settings.skipBackwardSeconds == seconds,
                            onClick = {
                                viewModel.setSkipIntervals(seconds, settings.skipForwardSeconds)
                            },
                            label = { Text("${seconds}s") },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Skip Forward",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkipForwardOptions.forEach { seconds ->
                        FilterChip(
                            selected = settings.skipForwardSeconds == seconds,
                            onClick = {
                                viewModel.setSkipIntervals(settings.skipBackwardSeconds, seconds)
                            },
                            label = { Text("${seconds}s") },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                SettingsToggleRow(
                    title = "Adaptive Trim Silence",
                    subtitle = "Automatically shorten quiet pauses during spoken-word episodes",
                    checked = settings.trimSilence,
                    onCheckedChange = viewModel::setTrimSilence,
                )

                Spacer(Modifier.height(12.dp))

                SettingsToggleRow(
                    title = "Voice Boost",
                    subtitle = "Enhance dialogue clarity and normalize vocal loudness",
                    checked = settings.voiceBoost,
                    onCheckedChange = viewModel::setVoiceBoost,
                )
            }
        }

        // Section 3: Local-First & Privacy
        item(key = "privacy_section") {
            SettingsSectionCard(title = "Local-First & Privacy") {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "100% On-Device Storage",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Your subscriptions, playback progress, queue, bookmarks, and preferences live " +
                                "exclusively in local Room and DataStore storage on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Direct RSS feed parsing, portable OPML import, zero cloud lock-in, and zero analytics or telemetry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveLiquidGlassPreviewCard(
    glassiness: Float,
) {
    val previewBackdrop = rememberLayerBackdrop()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(22.dp)),
    ) {
        // Vibrant colorful artwork-inspired backdrop captured by previewBackdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(previewBackdrop)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF4F28B8),
                            Color(0xFFB8336A),
                            Color(0xFFF06449),
                            Color(0xFF0E6BA8),
                        ),
                    ),
                ),
        ) {
            // Decorative color orbs to make real-time refraction & blur unmistakable
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE8AA14).copy(alpha = 0.72f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 12.dp)
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF39A2DB).copy(alpha = 0.75f)),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }

        // Floating sample mini-player pill driven directly by settings.glassiness
        LiquidGlassSurface(
            backdrop = previewBackdrop,
            shape = RoundedCornerShape(20.dp),
            glassinessOverride = glassiness,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF7B2FF7), Color(0xFFF06449)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Podcasts,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Designing Calm Audio Tools",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Brink Studio · 24m left",
                        style = tabularTextStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Forward30,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

private fun glassinessTierLabel(glassiness: Float): String = when {
    glassiness < 0.02f -> "Solid surface (zero shader overhead)"
    glassiness < 0.35f -> "Subtle frosted tint"
    glassiness < 0.75f -> "Balanced Liquid Glass refraction"
    else -> "Full Liquid Glass optical lensing"
}
