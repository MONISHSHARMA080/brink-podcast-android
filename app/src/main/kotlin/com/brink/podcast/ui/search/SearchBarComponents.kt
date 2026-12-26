package com.brink.podcast.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

private val StaticSearchTitleStyle = TextStyle(
    fontSize = 32.sp,
    lineHeight = 38.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.5).sp,
)

private val SearchInputBaseStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.Normal,
)

private val RecentSearchesCardShape = RoundedCornerShape(18.dp)

private val SearchPlaceholderHints = listOf(
    "Search shows…",
    "Search episodes…",
    "Paste an RSS URL…",
)
private const val PLACEHOLDER_ROTATION_MS = 2_600L
private const val PLACEHOLDER_ANIM_MS = 380

@Composable
internal fun StaticSearchHeader(
    query: String,
    isSubmittingFeed: Boolean,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onCancel: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val inputBg = colors.surfaceGrouped
    val inputBorder = when {
        isFocused -> colors.textPrimary.copy(alpha = if (isDark) 0.20f else 0.14f)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.06f)
    }
    val inputTextStyle = remember(colors.textPrimary) {
        SearchInputBaseStyle.copy(color = colors.textPrimary)
    }
    val cursorBrush = remember(colors.accentBrink) {
        SolidColor(colors.accentBrink)
    }

    val textState = rememberTextFieldState(initialText = query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(query) {
        if (textState.text.toString() != query) {
            if (query.isEmpty()) {
                textState.clearText()
            } else {
                textState.setTextAndPlaceCursorAtEnd(query)
            }
        }
    }

    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }
            .distinctUntilChanged()
            .collect { latestOnQueryChange(it) }
    }

    var hintIndex by remember { mutableIntStateOf(0) }
    var hasSeenFocusCallback by remember { mutableStateOf(false) }
    val isQueryEmpty = textState.text.isEmpty()
    LaunchedEffect(isQueryEmpty) {
        if (!isQueryEmpty) return@LaunchedEffect
        while (true) {
            delay(PLACEHOLDER_ROTATION_MS)
            hintIndex = (hintIndex + 1) % SearchPlaceholderHints.size
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bgCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
    ) {
        Text(
            text = "Search",
            style = StaticSearchTitleStyle,
            color = colors.textPrimary,
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(inputBg)
                    .border(width = if (isFocused) 1.dp else 0.75.dp, color = inputBorder, shape = CircleShape)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = if (isFocused) colors.accentBrink else colors.textSecondary,
                    modifier = Modifier.size(19.dp),
                )

                Spacer(Modifier.width(10.dp))

                BasicTextField(
                    state = textState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = inputTextStyle,
                    cursorBrush = cursorBrush,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onSubmit() },
                    decorator = { innerTextField ->
                        Box(
                            modifier = Modifier.clipToBounds(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (isQueryEmpty) {
                                AnimatedContent(
                                    targetState = SearchPlaceholderHints[hintIndex],
                                    transitionSpec = {
                                        (
                                            slideInVertically(tween(PLACEHOLDER_ANIM_MS)) { it } +
                                                fadeIn(tween(PLACEHOLDER_ANIM_MS))
                                            ) togetherWith (
                                            slideOutVertically(tween(PLACEHOLDER_ANIM_MS)) { -it } +
                                                fadeOut(tween(PLACEHOLDER_ANIM_MS / 2))
                                            )
                                    },
                                    label = "searchPlaceholderRotation",
                                ) { placeholder ->
                                    Text(
                                        text = placeholder,
                                        style = SearchInputBaseStyle,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_input_field")
                        .onFocusChanged { focusState ->
                            val shouldEmit = hasSeenFocusCallback || focusState.isFocused
                            hasSeenFocusCallback = true
                            if (shouldEmit) onFocusChange(focusState.isFocused)
                        },
                )

                SearchInputTrailingAction(
                    isSubmittingFeed = isSubmittingFeed,
                    hasText = textState.text.isNotEmpty(),
                    onClear = {
                        textState.clearText()
                        onQueryChange("")
                    },
                )
            }

            AnimatedVisibility(
                visible = isFocused,
                enter = fadeIn(tween(150)) + expandHorizontally(tween(180)),
                exit = fadeOut(tween(120)) + shrinkHorizontally(tween(160)),
            ) {
                Text(
                    text = "Cancel",
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.accentBrink,
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCancel)
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                )
            }
        }
    }
}


@Composable
private fun SearchInputTrailingAction(
    isSubmittingFeed: Boolean,
    hasText: Boolean,
    onClear: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    if (isSubmittingFeed) {
        CircularProgressIndicator(
            color = colors.accentBrink,
            strokeWidth = 2.dp,
            modifier = Modifier
                .padding(end = 10.dp)
                .size(18.dp),
        )
    } else if (hasText) {
        IconButton(
            onClick = onClear,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear search",
                tint = colors.textSecondary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
internal fun RecentSearchesDropdown(
    recentSearches: List<String>,
    showClearAll: Boolean,
    onSelectSearch: (String) -> Unit,
    onFillSearch: (String) -> Unit,
    onRemoveSearch: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (recentSearches.isEmpty()) return
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val borderColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("recent_searches_dropdown"),
        shape = RecentSearchesCardShape,
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 4.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent Searches",
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.1.sp,
                    ),
                    color = colors.textSecondary,
                )
                if (showClearAll) {
                    Text(
                        text = "Clear",
                        style = TextStyle(
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.accentBrink,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onClearAll)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            recentSearches.forEachIndexed { index, recentQuery ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSearch(recentQuery) }
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = recentQuery,
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onFillSearch(recentQuery) },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NorthWest,
                            contentDescription = "Insert $recentQuery into search bar",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(
                        onClick = { onRemoveSearch(recentQuery) },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove $recentQuery from recent searches",
                            tint = colors.textTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (index < recentSearches.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 45.dp, end = 14.dp),
                        thickness = 0.5.dp,
                        color = colors.hairline,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
internal fun SearchStatusBanner(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val accent = if (isError) MaterialTheme.colorScheme.error else colors.accentSwitchOn

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(CircleShape)
            .background(colors.surfaceGrouped)
            .border(width = 0.75.dp, color = accent.copy(alpha = 0.35f), shape = CircleShape)
            .clickable(onClick = onDismiss)
            .padding(horizontal = 14.dp, vertical = 10.dp),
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Dismiss",
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
    }
}
