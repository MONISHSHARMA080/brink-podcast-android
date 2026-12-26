package com.brink.podcast.ui.settings

enum class LiquidGlassPreset(
    val label: String,
    val description: String,
    val glassiness: Float,
) {
    Clear(
        label = "Clear",
        description = "Shows more artwork behind controls.",
        glassiness = 0.72f,
    ),
    Tinted(
        label = "Tinted",
        description = "Adds frost for higher text contrast.",
        glassiness = 0.38f,
    ),
    Off(
        label = "Off",
        description = "Solid surfaces with reduced transparency.",
        glassiness = 0.0f,
    ),
    ;

    companion object {
        fun nearest(glassiness: Float): LiquidGlassPreset = when {
            glassiness < 0.05f -> Off
            glassiness < 0.55f -> Tinted
            else -> Clear
        }
    }
}
