package com.brink.podcast.ui.designsystem.components

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.memory.MemoryCache
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.designsystem.theme.DarkBrinkColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32])
class ArtworkPaletteExtractorTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rememberArtworkCanvasPalette_usesNeutralCanvasWhenNullAndSnapsFromMemoryCache() {
        val artworkUrl = "https://example.com/economist-leaf-support.jpg"
        val purpleBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(131, 142, 218))
        }
        SingletonImageLoader.get(composeRule.activity).memoryCache?.set(
            MemoryCache.Key(artworkUrl),
            MemoryCache.Value(purpleBitmap.asImage()),
        )

        var currentUrl by mutableStateOf<String?>(null)
        var currentSeedId by mutableStateOf("default")
        val observedBottomColors = mutableListOf<Color>()

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                val palette = rememberArtworkCanvasPalette(
                    artworkUrl = currentUrl,
                    fallbackTitle = "",
                    seedId = currentSeedId,
                )
                observedBottomColors.add(palette.heroBottomEdgeColor)
            }
        }
        composeRule.waitForIdle()

        val defaultFallbackColor = artworkAccentColorFor("default")
        assertEquals(DarkBrinkColors.bgCanvas, observedBottomColors.last())
        assertNotEquals(defaultFallbackColor, observedBottomColors.last())

        composeRule.runOnIdle {
            currentUrl = artworkUrl
            currentSeedId = "economist-podcasts"
        }
        composeRule.waitForIdle()

        val resolvedColor = observedBottomColors.last()
        assertTrue(abs(resolvedColor.red - 131f / 255f) < 0.03f)
        assertTrue(abs(resolvedColor.green - 142f / 255f) < 0.03f)
        assertTrue(abs(resolvedColor.blue - 218f / 255f) < 0.03f)
        assertTrue(hasCachedArtworkPalette(artworkUrl))
        assertTrue(observedBottomColors.none { it == defaultFallbackColor })
    }

    @Test
    fun cacheArtworkPaletteFromImage_cachesExtractedPaletteForUrl() {
        val artworkUrl = "https://example.com/otherworld-ep-197.jpg"
        val yellowBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(250, 222, 0))
        }

        runBlocking {
            cacheArtworkPaletteFromImage(
                artworkUrl = artworkUrl,
                image = yellowBitmap.asImage(),
            )
        }

        assertTrue(hasCachedArtworkPalette(artworkUrl))
    }
}
