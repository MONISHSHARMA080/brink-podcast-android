package com.brink.podcast.ui.designsystem.liquid

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class LiquidGlassMenuHostTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun hostedLiquidGlassMenuOpensAndInvokesItemWithLiveBackdrop() {
        var playNextClicked = false

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                var expanded by remember { mutableStateOf(false) }
                val backdrop = rememberLayerBackdrop(
                    onDraw = {
                        drawRect(Color(0xFF141820))
                        drawContent()
                    },
                )
                LiquidGlassMenuHost(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(backdrop)
                            .padding(24.dp),
                    ) {
                        Box(modifier = Modifier.align(Alignment.TopEnd)) {
                            IconButton(
                                onClick = { expanded = true },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Open menu",
                                )
                            }
                            LiquidGlassDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                            ) {
                                LiquidGlassMenuItem(
                                    text = "Play Next",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = {
                                        playNextClicked = true
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithContentDescription("Open menu").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Play Next").assertIsDisplayed()
        composeRule.onNodeWithText("Play Next").performClick()
        composeRule.waitForIdle()

        assertTrue(playNextClicked)
    }

    @Test
    fun openingAndClosingHostedMenuDoesNotRecomposeHostContent() {
        val hostRecompositionCount = mutableIntStateOf(0)

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LiquidGlassMenuHost(
                    backdrop = null,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    SideEffect {
                        hostRecompositionCount.intValue += 1
                    }
                    IsolatedMenuTriggerAnchor(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(24.dp),
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val baselineRecompositions = hostRecompositionCount.intValue

        composeRule.onNodeWithContentDescription("Open isolated menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Play Next").assertIsDisplayed()
        assertEquals(baselineRecompositions, hostRecompositionCount.intValue)

        composeRule.onNodeWithText("Play Next").performClick()
        composeRule.waitForIdle()
        assertEquals(baselineRecompositions, hostRecompositionCount.intValue)
    }

    @Test
    fun morphBackdropShapeIsCornerBasedShapeForApi33LensCompatibility() {
        assertTrue(createMorphBackdropShape(0f) is CornerBasedShape)
        assertTrue(createMorphBackdropShape(30f) is CornerBasedShape)
        assertTrue(createMorphBackdropShape(-4f) is CornerBasedShape)
    }

    @Test
    fun computeMorphSurfaceFrameBloomsMonotonicallyFromAnchorWithoutOvershoot() {
        val geometry = LiquidMenuAnchorGeometry(
            resolved = true,
            anchorSizePx = IntSize(46, 46),
            anchorOffsetInMenuPx = IntOffset(204, 240),
            placedAbove = true,
            rightAligned = true,
        )
        val fullW = 250f
        val fullH = 220f
        val expandedRadius = 30f

        val frames = listOf(0f, 0.25f, 0.5f, 0.75f, 1f, 1.08f).map { progress ->
            computeMorphSurfaceFrame(
                fullWidth = fullW,
                fullHeight = fullH,
                anchorGeometry = geometry,
                rawProgress = progress,
                expandedRadiusPx = expandedRadius,
            )
        }

        val start = frames.first()
        assertEquals(204f, start.left, 0.01f)
        assertEquals(240f, start.top, 0.01f)
        assertEquals(46f, start.width, 0.01f)
        assertEquals(46f, start.height, 0.01f)

        val settled = frames[4]
        assertEquals(0f, settled.left, 0.01f)
        assertEquals(0f, settled.top, 0.01f)
        assertEquals(fullW, settled.width, 0.01f)
        assertEquals(fullH, settled.height, 0.01f)

        val overshot = frames[5]
        assertEquals(settled.left, overshot.left, 0.01f)
        assertEquals(settled.top, overshot.top, 0.01f)
        assertEquals(settled.width, overshot.width, 0.01f)
        assertEquals(settled.height, overshot.height, 0.01f)

        for (i in 1 until frames.size) {
            assertTrue(frames[i].width >= frames[i - 1].width - 0.01f)
            assertTrue(frames[i].height >= frames[i - 1].height - 0.01f)
            assertTrue(frames[i].left <= frames[i - 1].left + 0.01f)
            assertTrue(frames[i].top <= frames[i - 1].top + 0.01f)
        }
    }

    @Test
    fun toHostIntRectHandlesNullHostCoordinatesSafely() {
        val rect = Rect(left = 10f, top = 20f, right = 50f, bottom = 60f)
        val result = rect.toHostIntRect(hostCoordinates = null)
        assertEquals(10, result.left)
        assertEquals(20, result.top)
        assertEquals(50, result.right)
        assertEquals(60, result.bottom)
    }
}

@Composable
private fun IsolatedMenuTriggerAnchor(modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = "Open isolated menu",
            )
        }
        LiquidGlassDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            LiquidGlassMenuItem(
                text = "Play Next",
                icon = Icons.Rounded.PlayArrow,
                onClick = { expanded = false },
            )
        }
    }
}
