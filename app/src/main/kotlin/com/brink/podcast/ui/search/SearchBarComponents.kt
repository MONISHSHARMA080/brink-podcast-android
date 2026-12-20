package com.brink.podcast.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassSurface
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.flow.distinctUntilChanged

internal val BarGlideFloatSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

internal val BarGlideIntSizeSpring = spring<IntSize>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

internal val BarGlideIntOffsetSpring = spring<IntOffset>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

internal val MicroBounceFloatSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium,
)

private val EditorialSearchTitleStyle = TextStyle(
    fontSize = 30.sp,
    lineHeight = 36.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.4).sp,
)

private val ModePillWidth = 64.dp
private val ModeSegmentWidth = 30.dp
private val UnifiedBarHeight = 52.dp

/**
 * Collapsible editorial header and unified Search / RSS / OPML Liquid Glass bar.
 * When [isActive] becomes true, the title shrinks away smoothly so the bar glides to the top
 * while a circular Back glass button expands beside it.
 */
@Composable
internal fun UnifiedSearchHeaderBar(
    backdrop: Backdrop,
    isActive: Boolean,
    mode: SearchBarMode,
    query: String,
    rssUrl: String,
    isSubmittingFeed: Boolean,
    focusRequester: FocusRequester,
    onActivate: () -> Unit,
    onExitActive: () -> Unit,
    onModeChange: (SearchBarMode) -> Unit,
    onQueryChange: (String) -> Unit,
    onRssUrlChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onSubscribeRss: (String) -> Unit,
    onShowOpmlDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val headerScrim = remember(colors.bgCanvas) {
        Brush.verticalGradient(
            0f to colors.bgCanvas,
            0.78f to colors.bgCanvas.copy(alpha = 0.92f),
            1f to Color.Transparent,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerScrim)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
    ) {
        AnimatedVisibility(
            visible = !isActive,
            enter = expandVertically(
                animationSpec = BarGlideIntSizeSpring,
                expandFrom = Alignment.Top,
            ) + fadeIn(animationSpec = BarGlideFloatSpring),
            exit = shrinkVertically(
                animationSpec = BarGlideIntSizeSpring,
                shrinkTowards = Alignment.Top,
            ) + fadeOut(animationSpec = BarGlideFloatSpring),
        ) {
            Text(
                text = "Search",
                style = EditorialSearchTitleStyle,
                color = colors.textPrimary,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = isActive,
                enter = expandHorizontally(
                    animationSpec = BarGlideIntSizeSpring,
                    expandFrom = Alignment.Start,
                ) + fadeIn(animationSpec = BarGlideFloatSpring),
                exit = shrinkHorizontally(
                    animationSpec = BarGlideIntSizeSpring,
                    shrinkTowards = Alignment.Start,
                ) + fadeOut(animationSpec = BarGlideFloatSpring),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackGlassButton(
                        backdrop = backdrop,
                        onClick = onExitActive,
                    )
                    Spacer(Modifier.width(8.dp))
                }
            }

            UnifiedSearchRssBar(
                backdrop = backdrop,
                isActive = isActive,
                mode = mode,
                query = query,
                rssUrl = rssUrl,
                isSubmittingFeed = isSubmittingFeed,
                focusRequester = focusRequester,
                onActivate = onActivate,
                onModeChange = onModeChange,
                onQueryChange = onQueryChange,
                onRssUrlChange = onRssUrlChange,
                onSubmitSearch = onSubmitSearch,
                onSubscribeRss = onSubscribeRss,
                onShowOpmlDialog = onShowOpmlDialog,
                modifier = Modifier
                    .weight(1f)
                    .height(UnifiedBarHeight),
            )
        }

        AnimatedVisibility(
            visible = mode == SearchBarMode.Rss,
            enter = expandVertically(
                animationSpec = BarGlideIntSizeSpring,
            ) + fadeIn(animationSpec = BarGlideFloatSpring),
            exit = shrinkVertically(
                animationSpec = BarGlideIntSizeSpring,
            ) + fadeOut(animationSpec = BarGlideFloatSpring),
        ) {
            RssContextHintRow(
                onImportOpml = onShowOpmlDialog,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
            )
        }
    }
}

@Composable
private fun BackGlassButton(
    backdrop: Backdrop,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = MicroBounceFloatSpring,
        label = "backButtonScale",
    )

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "Close search" },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Single unified Liquid Glass pill bar combining podcast search, direct RSS feed subscription,
 * and an integrated OPML import action with animated mode transitions.
 */
@Composable
private fun UnifiedSearchRssBar(
    backdrop: Backdrop,
    isActive: Boolean,
    mode: SearchBarMode,
    query: String,
    rssUrl: String,
    isSubmittingFeed: Boolean,
    focusRequester: FocusRequester,
    onActivate: () -> Unit,
    onModeChange: (SearchBarMode) -> Unit,
    onQueryChange: (String) -> Unit,
    onRssUrlChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onSubscribeRss: (String) -> Unit,
    onShowOpmlDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val searchTextState = rememberTextFieldState(initialText = query)
    val rssTextState = rememberTextFieldState(initialText = rssUrl)

    SyncTextFieldState(searchTextState, query, onQueryChange)
    SyncTextFieldState(rssTextState, rssUrl, onRssUrlChange)

    val activeTextState = if (mode == SearchBarMode.Search) searchTextState else rssTextState
    val isRssMode = mode == SearchBarMode.Rss
    val rimColor by animateColorAsState(
        targetValue = when {
            isRssMode -> colors.accentBrink.copy(alpha = 0.55f)
            isActive -> colors.textPrimary.copy(alpha = 0.26f)
            else -> colors.hairline.copy(alpha = 0.5f)
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "barRimColor",
    )
    val leadingTint by animateColorAsState(
        targetValue = if (isRssMode || isActive) colors.accentBrink else colors.textSecondary,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "leadingIconTint",
    )
    val specularBrush = remember(rimColor) {
        Brush.horizontalGradient(
            colors = listOf(
                rimColor,
                rimColor.copy(alpha = rimColor.alpha * 0.35f),
                rimColor,
            ),
        )
    }

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        modifier = modifier
            .border(width = 1.dp, brush = specularBrush, shape = CircleShape)
            .clip(CircleShape)
            .clickable(enabled = !isActive, onClick = onActivate),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedModeLeadingIcon(mode = mode, tint = leadingTint)

            Spacer(Modifier.width(9.dp))

            BarInputField(
                mode = mode,
                textFieldState = activeTextState,
                focusRequester = focusRequester,
                onActivate = onActivate,
                onSubmit = {
                    if (mode == SearchBarMode.Search) {
                        onSubmitSearch()
                    } else {
                        onSubscribeRss(rssTextState.text.toString())
                    }
                },
                modifier = Modifier.weight(1f),
            )

            Spacer(Modifier.width(6.dp))

            BarTrailingActionCluster(
                mode = mode,
                isActive = isActive,
                hasText = activeTextState.text.isNotEmpty(),
                isSubmittingFeed = isSubmittingFeed,
                onClear = {
                    activeTextState.clearText()
                    if (mode == SearchBarMode.Search) onQueryChange("") else onRssUrlChange("")
                },
                onSubscribeRss = { onSubscribeRss(rssTextState.text.toString()) },
                onShowOpmlDialog = onShowOpmlDialog,
                onModeChange = { nextMode ->
                    onModeChange(nextMode)
                    if (!isActive) onActivate()
                },
            )
        }
    }
}

@Composable
private fun SyncTextFieldState(
    textFieldState: TextFieldState,
    externalValue: String,
    onValueChange: (String) -> Unit,
) {
    val latestExternal by rememberUpdatedState(externalValue)
    val latestCallback by rememberUpdatedState(onValueChange)

    LaunchedEffect(externalValue) {
        if (textFieldState.text.toString() != externalValue) {
            textFieldState.setTextAndPlaceCursorAtEnd(externalValue)
        }
    }
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .distinctUntilChanged()
            .collect { current ->
                if (current != latestExternal) {
                    latestCallback(current)
                }
            }
    }
}

@Composable
private fun AnimatedModeLeadingIcon(
    mode: SearchBarMode,
    tint: Color,
) {
    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            (fadeIn(BarGlideFloatSpring) + slideInVertically(BarGlideIntOffsetSpring) { it / 2 }) togetherWith
                (fadeOut(BarGlideFloatSpring) + slideOutVertically(BarGlideIntOffsetSpring) { -it / 2 })
        },
        label = "leadingIconTransition",
    ) { targetMode ->
        Icon(
            imageVector = if (targetMode == SearchBarMode.Search) {
                Icons.Rounded.Search
            } else {
                Icons.Rounded.RssFeed
            },
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun BarInputField(
    mode: SearchBarMode,
    textFieldState: TextFieldState,
    focusRequester: FocusRequester,
    onActivate: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val keyboardOptions = remember(mode) {
        if (mode == SearchBarMode.Rss) {
            KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
            )
        } else {
            KeyboardOptions(imeAction = ImeAction.Search)
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        if (textFieldState.text.isEmpty()) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    (fadeIn(BarGlideFloatSpring) + slideInVertically(BarGlideIntOffsetSpring) { it / 2 }) togetherWith
                        (fadeOut(BarGlideFloatSpring) + slideOutVertically(BarGlideIntOffsetSpring) { -it / 2 })
                },
                label = "placeholderTransition",
            ) { targetMode ->
                Text(
                    text = if (targetMode == SearchBarMode.Search) {
                        "Search podcasts or episodes"
                    } else {
                        "Paste RSS or Atom feed URL"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BasicTextField(
            state = textFieldState,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = colors.textPrimary,
            ),
            cursorBrush = SolidColor(colors.accentBrink),
            keyboardOptions = keyboardOptions,
            onKeyboardAction = { onSubmit() },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    if (state.isFocused) onActivate()
                },
        )
    }
}

@Composable
private fun BarTrailingActionCluster(
    mode: SearchBarMode,
    isActive: Boolean,
    hasText: Boolean,
    isSubmittingFeed: Boolean,
    onClear: () -> Unit,
    onSubscribeRss: () -> Unit,
    onShowOpmlDialog: () -> Unit,
    onModeChange: (SearchBarMode) -> Unit,
) {
    val colors = LocalBrinkColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AnimatedContent(
            targetState = Triple(mode, hasText, isSubmittingFeed),
            transitionSpec = {
                (fadeIn(BarGlideFloatSpring) + scaleIn(MicroBounceFloatSpring, initialScale = 0.8f)) togetherWith
                    (fadeOut(BarGlideFloatSpring) + scaleOut(BarGlideFloatSpring, targetScale = 0.8f))
            },
            label = "trailingPrimaryAction",
        ) { (currentMode, textPresent, submitting) ->
            when {
                currentMode == SearchBarMode.Rss && textPresent -> {
                    RssSubscribePill(
                        isSubmitting = submitting,
                        onClick = onSubscribeRss,
                    )
                }
                textPresent -> {
                    ScaleBounceIconButton(
                        contentDescription = "Clear text",
                        onClick = onClear,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.surfacePill.copy(alpha = 0.85f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                else -> {
                    Spacer(Modifier.width(0.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = !isActive || !hasText,
            enter = expandHorizontally(BarGlideIntSizeSpring) + fadeIn(BarGlideFloatSpring),
            exit = shrinkHorizontally(BarGlideIntSizeSpring) + fadeOut(BarGlideFloatSpring),
        ) {
            ScaleBounceIconButton(
                contentDescription = "Import OPML",
                onClick = onShowOpmlDialog,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileUpload,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        SearchModeTogglePill(
            mode = mode,
            onSelectMode = onModeChange,
        )
    }
}

@Composable
private fun ScaleBounceIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = MicroBounceFloatSpring,
        label = "iconBounceScale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun RssSubscribePill(
    isSubmitting: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = MicroBounceFloatSpring,
        label = "subscribePillScale",
    )

    Box(
        modifier = Modifier
            .height(30.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(colors.accentBrink)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isSubmitting,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isSubmitting) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(14.dp),
            )
        } else {
            Text(
                text = "Add",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

/**
 * Compact dual-icon sliding pill toggle embedded inside the unified search bar.
 */
@Composable
private fun SearchModeTogglePill(
    mode: SearchBarMode,
    onSelectMode: (SearchBarMode) -> Unit,
) {
    val colors = LocalBrinkColors.current
    val indicatorOffset by animateDpAsState(
        targetValue = if (mode == SearchBarMode.Search) 2.dp else ModeSegmentWidth + 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "modeIndicatorOffset",
    )
    val indicatorColor by animateColorAsState(
        targetValue = if (mode == SearchBarMode.Rss) {
            colors.accentBrink
        } else {
            colors.surfaceActiveSegment
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "modeIndicatorColor",
    )

    Box(
        modifier = Modifier
            .width(ModePillWidth)
            .height(36.dp)
            .clip(CircleShape)
            .background(colors.surfacePill.copy(alpha = 0.72f))
            .border(width = 0.5.dp, color = colors.hairline.copy(alpha = 0.6f), shape = CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .size(width = ModeSegmentWidth, height = 30.dp)
                .clip(CircleShape)
                .background(indicatorColor),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            ModeSegmentIcon(
                isSelected = mode == SearchBarMode.Search,
                selectedTint = colors.textPrimary,
                unselectedTint = colors.textSecondary,
                contentDescription = "Search mode",
                icon = { tint ->
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                },
                onClick = { onSelectMode(SearchBarMode.Search) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            ModeSegmentIcon(
                isSelected = mode == SearchBarMode.Rss,
                selectedTint = Color.White,
                unselectedTint = colors.textSecondary,
                contentDescription = "RSS feed URL mode",
                icon = { tint ->
                    Icon(
                        imageVector = Icons.Rounded.RssFeed,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                },
                onClick = { onSelectMode(SearchBarMode.Rss) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun ModeSegmentIcon(
    isSelected: Boolean,
    selectedTint: Color,
    unselectedTint: Color,
    contentDescription: String,
    icon: @Composable (Color) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(
        targetValue = if (isSelected) selectedTint else unselectedTint,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "segmentIconTint",
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        icon(tint)
    }
}

@Composable
private fun RssContextHintRow(
    onImportOpml: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "Direct RSS / Atom · No account required",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.surfacePill.copy(alpha = 0.72f))
                .clickable(onClick = onImportOpml)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FileUpload,
                contentDescription = null,
                tint = colors.accentBrink,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "Import OPML",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
internal fun FloatingStatusToast(
    backdrop: Backdrop,
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val accent = if (isError) MaterialTheme.colorScheme.error else colors.accentSwitchOn

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onDismiss),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
