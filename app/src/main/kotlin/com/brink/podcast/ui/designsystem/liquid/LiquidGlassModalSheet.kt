package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as floatLerp
import com.brink.podcast.ui.designsystem.theme.BrinkColors
import com.brink.podcast.ui.designsystem.theme.BrinkDarkGlassBase
import com.brink.podcast.ui.designsystem.theme.BrinkLightGlassBase
import com.brink.podcast.ui.designsystem.theme.LightBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val ModalSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
private val FloatingModalSheetShape = RoundedCornerShape(34.dp)

val LiquidSheetEnter: EnterTransition = slideInVertically(
    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
    initialOffsetY = { it },
) + fadeIn(animationSpec = tween(durationMillis = 180))

val LiquidSheetExit: ExitTransition = slideOutVertically(
    animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
    targetOffsetY = { it },
) + fadeOut(animationSpec = tween(durationMillis = 150))

@Stable
class LiquidSheetBackdropMotion internal constructor(
    private val scaleState: State<Float>,
    private val scrimAlphaState: State<Float>,
    private val cornerRadiusState: State<Dp>,
    private val blurRadiusState: State<Dp>,
    private val isActiveState: State<Boolean>,
) {
    val scale: Float
        get() = scaleState.value

    val scrimAlpha: Float
        get() = scrimAlphaState.value

    val cornerRadius: Dp
        get() = cornerRadiusState.value

    val blurRadius: Dp
        get() = blurRadiusState.value

    val isActive: Boolean
        get() = isActiveState.value
}

@Composable
fun rememberLiquidSheetBackdropMotion(
    visible: Boolean,
    glassiness: Float,
    isDark: Boolean = LocalIsDarkTheme.current,
    targetScale: Float = 0.95f,
    darkScrimAlpha: Float = 0.28f,
    lightScrimAlpha: Float = 0.16f,
    maxBlurRadius: Dp = 18.dp,
): LiquidSheetBackdropMotion {
    val transition = updateTransition(
        targetState = visible,
        label = "liquidSheetBackdropMotion",
    )
    val scaleState = transition.animateFloat(
        transitionSpec = { spring(dampingRatio = 0.86f, stiffness = 380f) },
        label = "liquidSheetBackdropScale",
    ) { isVisible -> if (isVisible) targetScale else 1f }
    val scrimAlphaState = transition.animateFloat(
        transitionSpec = { tween(durationMillis = 220) },
        label = "liquidSheetBackdropScrim",
    ) { isVisible ->
        when {
            !isVisible -> 0f
            isDark -> darkScrimAlpha
            else -> lightScrimAlpha
        }
    }
    val cornerRadiusState = transition.animateDp(
        transitionSpec = { spring(dampingRatio = 0.88f, stiffness = 400f) },
        label = "liquidSheetBackdropCorner",
    ) { isVisible -> if (isVisible) 26.dp else 0.dp }
    val blurRadiusState = transition.animateDp(
        transitionSpec = { tween(durationMillis = 240) },
        label = "liquidSheetBackdropBlur",
    ) { isVisible ->
        if (isVisible && LiquidGlassTokens.isShaderActive(glassiness)) maxBlurRadius else 0.dp
    }
    val isActiveState = remember(scrimAlphaState) {
        derivedStateOf { scrimAlphaState.value > 0.01f }
    }
    return remember(scaleState, scrimAlphaState, cornerRadiusState, blurRadiusState, isActiveState) {
        LiquidSheetBackdropMotion(
            scaleState = scaleState,
            scrimAlphaState = scrimAlphaState,
            cornerRadiusState = cornerRadiusState,
            blurRadiusState = blurRadiusState,
            isActiveState = isActiveState,
        )
    }
}

fun liquidSheetBackdropBrush(
    topColor: Color,
    bottomColor: Color,
    isLightBottom: Boolean,
): Brush {
    val bottomDeep = lerp(bottomColor, Color.Black, if (isLightBottom) 0.02f else 0.055f)
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to topColor,
            0.55f to bottomColor,
            1.0f to bottomDeep,
        ),
    )
}

fun Modifier.liquidSheetBackdropStage(
    active: Boolean,
    backdropBrush: Brush,
    backdrop: LayerBackdrop,
    captureLayer: Boolean = true,
): Modifier {
    val withStageBg = if (active) background(backdropBrush) else this
    return if (captureLayer) withStageBg.layerBackdrop(backdrop) else withStageBg
}

@Composable
fun LiquidSheetScrim(
    alphaProvider: () -> Float,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
) {
    val scrimInteractionSource = remember { MutableInteractionSource() }
    val dismissModifier = if (dismissible) {
        Modifier.clickable(
            interactionSource = scrimInteractionSource,
            indication = null,
            onClick = onDismiss,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = alphaProvider() }
            .background(Color.Black)
            .then(dismissModifier),
    )
}

@Composable
fun LiquidGlassModalSheet(
    backdrop: Backdrop,
    tintColor: Color,
    isLightArtwork: Boolean,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    subtitle: String? = null,
    topPadding: Dp = 18.dp,
    contentHorizontalPadding: Dp = 16.dp,
    heightFraction: Float? = null,
    floatingInset: Boolean = false,
    frostedLightSurface: Boolean = false,
    headerLeading: @Composable () -> Unit = {},
    headerTrailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val visuals = rememberModalSheetVisuals(
        tintColor = tintColor,
        isLightArtwork = isLightArtwork,
        glassiness = glassiness,
        frostedLightSurface = frostedLightSurface,
    )
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val dismissVelocityPxPerSec = with(density) { 800.dp.toPx() }
    val maxDragOffsetPx = with(density) { 420.dp.toPx() }
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val dragState = remember(
        scope,
        maxDragOffsetPx,
        dismissThresholdPx,
        dismissVelocityPxPerSec,
    ) {
        SheetDismissDragState(
            scope = scope,
            maxDragOffsetPx = maxDragOffsetPx,
            dismissThresholdPx = dismissThresholdPx,
            dismissVelocityPxPerSec = dismissVelocityPxPerSec,
            onDismiss = { latestOnDismiss() },
        )
    }
    LaunchedEffect(visible) {
        if (visible) dragState.recoverOnOpen()
    }
    val nestedScrollConnection = remember(dragState) {
        createModalSheetNestedScrollConnection(dragState)
    }
    val sheetShape = if (floatingInset) FloatingModalSheetShape else ModalSheetShape
    val sheetBoundsModifier = Modifier.sheetBounds(
        floatingInset = floatingInset,
        heightFraction = heightFraction,
        topPadding = topPadding,
    )
    val useBoundedHeight = !floatingInset || heightFraction != null
    val surfaceSizeModifier = if (useBoundedHeight) {
        Modifier.fillMaxSize()
    } else {
        Modifier.fillMaxWidth().wrapContentHeight()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = sheetBoundsModifier
                .graphicsLayer { translationY = dragState.offsetPx },
        ) {
            LiquidGlassSurface(
                backdrop = backdrop,
                shape = sheetShape,
                tintOverride = visuals.sheetTint,
                isDarkOverride = visuals.isDarkOverride,
                contentColor = visuals.colors.textPrimary,
                includeShadow = floatingInset,
                blurRadiusOverride = visuals.blurRadius,
                modifier = surfaceSizeModifier,
            ) {
                CompositionLocalProvider(
                    LocalBrinkColors provides visuals.colors,
                    LocalIsDarkTheme provides visuals.isDark,
                ) {
                    Column(
                        modifier = surfaceSizeModifier
                            .clip(sheetShape)
                            .background(visuals.topSheenBrush)
                            .pointerInput(Unit) { detectTapGestures {} },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ModalSheetHeader(
                            title = title,
                            subtitle = subtitle,
                            handleColor = visuals.handleColor,
                            dragState = dragState,
                            headerLeading = headerLeading,
                            headerTrailing = headerTrailing,
                        )

                        Column(
                            modifier = Modifier
                                .then(if (useBoundedHeight) Modifier.weight(1f) else Modifier.wrapContentHeight())
                                .fillMaxWidth()
                                .nestedScroll(nestedScrollConnection)
                                .padding(horizontal = contentHorizontalPadding),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModalSheetHeader(
    title: String,
    subtitle: String?,
    handleColor: Color,
    dragState: SheetDismissDragState,
    headerLeading: @Composable () -> Unit,
    headerTrailing: @Composable () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalDismissDrag(enabled = true, dragState = dragState)
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(handleColor),
        )
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                headerLeading()
            }
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 58.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        ),
                        color = colors.textPrimary.copy(alpha = 0.66f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                headerTrailing()
            }
        }
    }
}

@Stable
class SheetDismissDragState(
    private val scope: CoroutineScope,
    private val maxDragOffsetPx: Float,
    private val dismissThresholdPx: Float,
    private val dismissVelocityPxPerSec: Float,
    private val maxCornerRadiusPx: Float = 0f,
    private val dragMultiplier: Float = 1f,
    private val onDismiss: () -> Unit,
) {
    var offsetPx by mutableFloatStateOf(0f)
        private set
    private var settleJob: Job? = null
    private var isDismissing = false

    val isDragged: Boolean
        get() = offsetPx > 0f && !isDismissing

    val cornerRadiusPx: Float
        get() {
            if (maxCornerRadiusPx <= 0f || offsetPx <= 0.5f || dismissThresholdPx <= 1f) return 0f
            val progress = (offsetPx / (dismissThresholdPx * 1.6f)).coerceIn(0f, 1f)
            return maxCornerRadiusPx * progress
        }

    fun recoverOnOpen() {
        isDismissing = false
        if (offsetPx > 0f) {
            animateBackToRest(0f)
        }
    }

    fun beginGesture() {
        settleJob?.cancel()
        settleJob = null
        if (isDismissing) {
            isDismissing = false
            offsetPx = 0f
        }
    }

    fun consumePreScroll(availableY: Float): Float {
        if (offsetPx <= 0f || isDismissing) return 0f
        val consumedDelta = applyDelta(availableY)
        return if (availableY > 0f) availableY else consumedDelta
    }

    fun consumePostScroll(availableY: Float): Float {
        if (availableY <= 0f || isDismissing) return 0f
        applyDelta(availableY)
        return availableY
    }

    fun dragBy(deltaY: Float) {
        if (isDismissing) return
        applyDelta(deltaY * dragMultiplier)
    }

    fun release(velocityY: Float) {
        if (isDismissing) return
        val currentOffset = offsetPx
        val draggedPastThreshold = currentOffset > dismissThresholdPx && velocityY >= -dismissVelocityPxPerSec
        val flungDownWhileDragged = currentOffset > 0f && velocityY > dismissVelocityPxPerSec
        if (draggedPastThreshold || flungDownWhileDragged) {
            isDismissing = true
            settleJob?.cancel()
            settleJob = null
            onDismiss()
        } else {
            animateBackToRest(velocityY)
        }
    }

    fun cancel() {
        if (!isDismissing && offsetPx > 0f) {
            animateBackToRest(0f)
        }
    }

    private fun applyDelta(deltaY: Float): Float {
        settleJob?.cancel()
        settleJob = null
        val previous = offsetPx
        val updated = (previous + deltaY).coerceIn(0f, maxDragOffsetPx)
        offsetPx = updated
        return updated - previous
    }

    private fun animateBackToRest(initialVelocity: Float) {
        settleJob?.cancel()
        val start = offsetPx
        if (start <= 0f) {
            offsetPx = 0f
            return
        }
        settleJob = scope.launch {
            animate(
                initialValue = start,
                targetValue = 0f,
                initialVelocity = initialVelocity,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
            ) { value, _ ->
                offsetPx = value.coerceAtLeast(0f)
            }
        }
    }
}

fun Modifier.verticalDismissDrag(
    enabled: Boolean,
    dragState: SheetDismissDragState,
): Modifier = pointerInput(enabled, dragState) {
    if (!enabled) return@pointerInput
    val velocityTracker = VelocityTracker()
    var trackedY = 0f
    var seeded = false
    detectVerticalDragGestures(
        onDragStart = {
            velocityTracker.resetTracking()
            trackedY = 0f
            seeded = false
            dragState.beginGesture()
        },
        onVerticalDrag = { change, dragAmount ->
            if (!seeded && change.previousUptimeMillis < change.uptimeMillis) {
                velocityTracker.addPosition(change.previousUptimeMillis, Offset.Zero)
            }
            seeded = true
            trackedY += dragAmount
            velocityTracker.addPosition(change.uptimeMillis, Offset(0f, trackedY))
            dragState.dragBy(dragAmount)
        },
        onDragEnd = {
            dragState.release(velocityTracker.calculateVelocity().y)
        },
        onDragCancel = {
            velocityTracker.resetTracking()
            dragState.cancel()
        },
    )
}

private fun createModalSheetNestedScrollConnection(
    dragState: SheetDismissDragState,
): NestedScrollConnection = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val consumedY = dragState.consumePreScroll(available.y)
        return if (consumedY != 0f) Offset(0f, consumedY) else Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val consumedY = dragState.consumePostScroll(available.y)
        return if (consumedY != 0f) Offset(0f, consumedY) else Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!dragState.isDragged) return Velocity.Zero
        dragState.release(available.y)
        return available
    }
}

@Composable
fun LiquidSheetCloseButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val (fill, border) = rememberModalControlColors()
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(34.dp)
            .brinkPressScale(pressedScale = 1.08f, interactionSource = interactionSource)
            .clip(CircleShape)
            .background(fill)
            .border(width = 0.5.dp, color = border, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = contentDescription,
            tint = colors.textPrimary.copy(alpha = 0.88f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun LiquidSheetDonePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Done",
) {
    val colors = LocalBrinkColors.current
    val (fill, border) = rememberModalControlColors()
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(32.dp)
            .brinkPressScale(pressedScale = 1.06f, interactionSource = interactionSource)
            .clip(CircleShape)
            .background(fill)
            .border(width = 0.5.dp, color = border, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun rememberModalControlColors(): Pair<Color, Color> {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    return remember(glassiness, isDark, colors.surfacePill) {
        when {
            !LiquidGlassTokens.isShaderActive(glassiness) -> colors.surfacePill to Color.Transparent
            isDark -> Color.White.copy(alpha = 0.14f) to Color.White.copy(alpha = 0.22f)
            else -> Color.Black.copy(alpha = 0.07f) to Color.Black.copy(alpha = 0.10f)
        }
    }
}

private fun computeModalSheetTint(
    tintColor: Color,
    isLightArtwork: Boolean,
    glassiness: Float,
    isDark: Boolean,
    bgSheet: Color,
    surfaceElevated: Color,
): Color {
    if (!LiquidGlassTokens.isShaderActive(glassiness)) return bgSheet
    val supportsBackdropShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val tintFraction = computeModalTintFraction(isDark = isDark, isLightArtwork = isLightArtwork)
    val crystalSurface = if (isDark) BrinkDarkGlassBase else BrinkLightGlassBase
    val crystalBlend = if (isDark) glassiness * 0.28f else glassiness
    val baseGlass = lerp(
        start = lerp(surfaceElevated, crystalSurface, crystalBlend),
        stop = tintColor,
        fraction = tintFraction,
    )
    val startAlpha = if (isDark) 0.92f else 0.94f
    val glassAlpha = computeModalGlassAlpha(
        isDark = isDark,
        supportsBackdropShader = supportsBackdropShader,
        isLightArtwork = isLightArtwork,
    )
    return baseGlass.copy(alpha = startAlpha + (glassAlpha - startAlpha) * glassiness)
}

private fun computeModalTintFraction(
    isDark: Boolean,
    isLightArtwork: Boolean,
): Float = when {
    isDark && isLightArtwork -> 0.14f
    isDark -> 0.22f
    isLightArtwork -> 0.18f
    else -> 0.10f
}

private fun computeModalGlassAlpha(
    isDark: Boolean,
    supportsBackdropShader: Boolean,
    isLightArtwork: Boolean,
): Float = if (isDark) {
    when {
        supportsBackdropShader && isLightArtwork -> 0.42f
        supportsBackdropShader -> 0.36f
        isLightArtwork -> 0.52f
        else -> 0.48f
    }
} else {
    if (supportsBackdropShader) 0.56f else 0.68f
}

private fun computeModalSheenBrush(
    isDark: Boolean,
    strength: Float,
): Brush = if (isDark) {
    Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.12f * strength),
        0.08f to Color(0xFFDCEBFF).copy(alpha = 0.03f * strength),
        0.18f to Color.Transparent,
    )
} else {
    Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.34f * strength),
        0.12f to Color.White.copy(alpha = 0.08f * strength),
        0.24f to Color.Transparent,
    )
}

private fun computeFrostedMenuSheetTint(glassiness: Float): Color {
    val supportsBackdropShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val alpha = if (supportsBackdropShader) {
        floatLerp(0.92f, 0.46f, glassiness)
    } else {
        floatLerp(0.94f, 0.76f, glassiness)
    }
    return BrinkLightGlassBase.copy(alpha = alpha)
}

private fun computeFrostedMenuVeilBrush(glassiness: Float): Brush = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to Color.White.copy(alpha = floatLerp(0.18f, 0.34f, glassiness)),
        0.42f to Color.Transparent,
        1.0f to Color(0xFFD4DEEC).copy(alpha = floatLerp(0.05f, 0.12f, glassiness)),
    ),
)

private data class ModalSheetVisuals(
    val isDark: Boolean,
    val isDarkOverride: Boolean?,
    val colors: BrinkColors,
    val sheetTint: Color,
    val topSheenBrush: Brush,
    val handleColor: Color,
    val blurRadius: Dp,
)

@Composable
private fun rememberModalSheetVisuals(
    tintColor: Color,
    isLightArtwork: Boolean,
    glassiness: Float,
    frostedLightSurface: Boolean,
): ModalSheetVisuals {
    val isDark = if (frostedLightSurface) false else LocalIsDarkTheme.current
    val colors = if (frostedLightSurface) LightBrinkColors else LocalBrinkColors.current
    val sheetTint = remember(
        tintColor,
        isLightArtwork,
        glassiness,
        isDark,
        frostedLightSurface,
        colors.bgSheet,
        colors.surfaceElevated,
    ) {
        if (frostedLightSurface) {
            computeFrostedMenuSheetTint(glassiness = glassiness)
        } else {
            computeModalSheetTint(
                tintColor = tintColor,
                isLightArtwork = isLightArtwork,
                glassiness = glassiness,
                isDark = isDark,
                bgSheet = colors.bgSheet,
                surfaceElevated = colors.surfaceElevated,
            )
        }
    }
    val topSheenBrush = remember(isDark, glassiness, frostedLightSurface) {
        if (frostedLightSurface) {
            computeFrostedMenuVeilBrush(glassiness = glassiness)
        } else {
            computeModalSheenBrush(isDark = isDark, strength = glassiness)
        }
    }
    val handleColor = colors.textPrimary.copy(alpha = if (isDark) 0.34f else 0.22f)
    val blurMultiplier = if (frostedLightSurface) 18f else 16f
    val blurRadius = if (LiquidGlassTokens.isShaderActive(glassiness)) (blurMultiplier * glassiness).dp else 0.dp
    return ModalSheetVisuals(
        isDark = isDark,
        isDarkOverride = if (frostedLightSurface) false else null,
        colors = colors,
        sheetTint = sheetTint,
        topSheenBrush = topSheenBrush,
        handleColor = handleColor,
        blurRadius = blurRadius,
    )
}

private fun Modifier.sheetBounds(
    floatingInset: Boolean,
    heightFraction: Float?,
    topPadding: Dp,
): Modifier = when {
    floatingInset && heightFraction != null -> {
        this
            .fillMaxWidth()
            .fillMaxHeight(heightFraction.coerceIn(0.1f, 1f))
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp)
    }
    floatingInset -> {
        this
            .fillMaxWidth()
            .wrapContentHeight()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp)
    }
    heightFraction != null -> {
        this
            .fillMaxWidth()
            .fillMaxHeight(heightFraction.coerceIn(0.1f, 1f))
    }
    else -> {
        this
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = topPadding)
    }
}

private data class CircleIconButtonPalette(
    val fill: Color,
    val border: Color,
    val tint: Color,
)

private fun resolveCircleIconButtonPalette(
    isDark: Boolean,
    textPrimary: Color,
    enabled: Boolean,
    prominent: Boolean,
): CircleIconButtonPalette {
    val base = if (isDark) Color.White else Color.Black
    val inverted = if (isDark) Color.Black else Color.White
    if (prominent && enabled) {
        return CircleIconButtonPalette(
            fill = base,
            border = Color.Transparent,
            tint = inverted,
        )
    }
    val fillAlpha = if (isDark) 0.14f else 0.08f
    val borderAlpha = if (isDark) 0.20f else 0.14f
    return CircleIconButtonPalette(
        fill = base.copy(alpha = fillAlpha),
        border = base.copy(alpha = borderAlpha),
        tint = if (enabled) textPrimary else textPrimary.copy(alpha = 0.52f),
    )
}

@Composable
fun LiquidSheetCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    prominent: Boolean = false,
) {
    val palette = resolveCircleIconButtonPalette(
        isDark = LocalIsDarkTheme.current,
        textPrimary = LocalBrinkColors.current.textPrimary,
        enabled = enabled,
        prominent = prominent,
    )

    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(palette.fill)
            .border(0.5.dp, palette.border, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.tint,
            modifier = Modifier.size(18.dp),
        )
    }
}
