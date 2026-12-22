package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.ui.graphics.vector.ImageVector

data class LiquidTabItem<T>(
    val route: T,
    val label: String,
    val icon: ImageVector,
)
