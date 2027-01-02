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
import org.junit.Assert.assertFalse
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
        var hostContentRecompositions = 0

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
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
                    SideEffect { hostContentRecompositions++ }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(backdrop)
                            .padding(24.dp),
                    ) {
                        IsolatedMenuTrigger(modifier = Modifier.align(Alignment.TopEnd))
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val baselineCount = hostContentRecompositions

        composeRule.onNodeWithContentDescription("Open menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Play Next").assertIsDisplayed()

        composeRule.onNodeWithText("Play Next").performClick()
        composeRule.waitForIdle()

        assertEquals(baselineCount, hostContentRecompositions)
    }

    @Test
    fun morphBackdropShapeIsCornerBasedShapeForApi33LensCompatibility() {
        assertTrue(createMorphBackdropShape(0f) is CornerBasedShape)
        assertTrue(createMorphBackdropShape(30f) is CornerBasedShape)
        assertTrue(createMorphBackdropShape(-4f) is CornerBasedShape)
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

    @Test
    fun morphShaderSurfaceClipsToCircleDuringMorphAndUnclipsWhenSettled() {
        val geometry = LiquidMenuAnchorGeometry(
            resolved = true,
            anchorSizePx = IntSize(138, 138),
            anchorOffsetInMenuPx = IntOffset(500, 1200),
            placedAbove = true,
            rightAligned = true,
        )
        val startFrame = computeMorphSurfaceFrame(
            fullWidth = 750f,
            fullHeight = 1100f,
            anchorGeometry = geometry,
            rawProgress = 0f,
            expandedRadiusPx = 90f,
            travelArcPullPx = 78f,
        )
        assertEquals(69f, startFrame.cornerRadiusPx, 0.5f)
        assertTrue(shouldClipMorphShaderSurface(startFrame))

        val midFrame = computeMorphSurfaceFrame(
            fullWidth = 750f,
            fullHeight = 1100f,
            anchorGeometry = geometry,
            rawProgress = 0.5f,
            expandedRadiusPx = 90f,
            travelArcPullPx = 78f,
        )
        assertTrue(shouldClipMorphShaderSurface(midFrame))

        val settledFrame = computeMorphSurfaceFrame(
            fullWidth = 750f,
            fullHeight = 1100f,
            anchorGeometry = geometry,
            rawProgress = 1f,
            expandedRadiusPx = 90f,
            travelArcPullPx = 78f,
        )
        assertEquals(90f, settledFrame.cornerRadiusPx, 0.5f)
        assertFalse(shouldClipMorphShaderSurface(settledFrame))
    }

    @Test
    fun morphExitHandoffAlphaCrossFadesOnlyDuringFinalClosingLanding() {
        assertEquals(1f, computeMorphExitHandoffAlpha(progress = 0f, isClosing = false), 0.001f)
        assertEquals(1f, computeMorphExitHandoffAlpha(progress = 0.05f, isClosing = true), 0.001f)
        assertEquals(0.5f, computeMorphExitHandoffAlpha(progress = 0.009f, isClosing = true), 0.01f)
        assertEquals(0f, computeMorphExitHandoffAlpha(progress = 0f, isClosing = true), 0.001f)
    }
}

@Composable
private fun IsolatedMenuTrigger(modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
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
                onClick = { expanded = false },
            )
        }
    }
}
