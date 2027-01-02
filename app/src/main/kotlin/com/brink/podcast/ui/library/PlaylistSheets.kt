package com.brink.podcast.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.model.Playlist
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassModalSheet
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetCircleIconButton
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetEnter
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetExit
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetScrim
import com.brink.podcast.ui.designsystem.liquid.rememberLiquidSheetBackdropMotion
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsAccent
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop

private val PlaylistRowShape = RoundedCornerShape(18.dp)
private val PlaylistFieldShape = RoundedCornerShape(16.dp)
private val PlaylistBadgeShape = RoundedCornerShape(22.dp)
private val PlaylistTriggerIconShape = RoundedCornerShape(12.dp)
private val PickerArtworkCardSize = 42.dp
private val PickerArtworkStageWidth = PickerArtworkCardSize * 1.78f

@Composable
fun LiquidAddToPlaylistOverlay(
    visible: Boolean,
    backdrop: Backdrop,
    tintColor: Color,
    isLightArtwork: Boolean,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
    episodeTitle: String? = null,
    episodeArtworkUrl: String? = null,
    showScrim: Boolean = true,
) {
    var isCreatingNew by rememberSaveable { mutableStateOf(false) }
    var wasVisible by rememberSaveable { mutableStateOf(false) }
    val nameState = rememberTextFieldState()
    val trimmedName by remember(nameState) {
        derivedStateOf { nameState.text.toString().trim() }
    }
    val canCreate = trimmedName.isNotEmpty()

    LaunchedEffect(visible) {
        if (visible && !wasVisible) {
            isCreatingNew = false
            nameState.clearText()
        }
        wasVisible = visible
    }

    val cleanEpisodeTitle = episodeTitle?.takeIf { it.isNotBlank() }
    val sheetSubtitle = when {
        cleanEpisodeTitle == null -> null
        isCreatingNew -> "Adding · $cleanEpisodeTitle"
        else -> cleanEpisodeTitle
    }

    LiquidPlaylistSheetHost(
        visible = visible,
        backdrop = backdrop,
        tintColor = tintColor,
        isLightArtwork = isLightArtwork,
        title = if (isCreatingNew) "New Playlist" else "Add to Playlist",
        subtitle = sheetSubtitle,
        showScrim = showScrim,
        frostedLightSurface = true,
        onDismiss = onDismiss,
        headerLeading = {
            AddToPlaylistLeadingButton(
                isCreatingNew = isCreatingNew,
                onBack = {
                    isCreatingNew = false
                    nameState.clearText()
                },
                onDismiss = onDismiss,
            )
        },
        modifier = modifier.testTag("dialog_playlist_add"),
    ) {
        AddToPlaylistMorphingBody(
            isCreatingNew = isCreatingNew,
            playlists = playlists,
            nameState = nameState,
            canCreate = canCreate,
            episodeTitle = cleanEpisodeTitle,
            episodeArtworkUrl = episodeArtworkUrl,
            onStartCreatingNew = { isCreatingNew = true },
            onSelectPlaylist = onSelectPlaylist,
            onConfirmCreate = { if (canCreate) onCreateAndAdd(trimmedName) },
        )
    }
}

@Composable
private fun AddToPlaylistLeadingButton(
    isCreatingNew: Boolean,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedContent(
        targetState = isCreatingNew,
        transitionSpec = {
            (fadeIn(tween(160)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180))) togetherWith
                (fadeOut(tween(120)) + scaleOut(targetScale = 0.85f, animationSpec = tween(120)))
        },
        label = "playlistLeadingMorph",
    ) { creating ->
        if (creating) {
            LiquidSheetCircleIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to playlists",
                onClick = onBack,
                modifier = Modifier.testTag("dialog_playlist_back"),
            )
        } else {
            LiquidSheetCircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_playlist_cancel"),
            )
        }
    }
}

@Composable
private fun AddToPlaylistMorphingBody(
    isCreatingNew: Boolean,
    playlists: List<Playlist>,
    nameState: TextFieldState,
    canCreate: Boolean,
    episodeTitle: String?,
    episodeArtworkUrl: String?,
    onStartCreatingNew: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onConfirmCreate: () -> Unit,
) {
    AnimatedContent(
        targetState = isCreatingNew,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = {
            (
                fadeIn(animationSpec = tween(200, delayMillis = 40)) +
                    scaleIn(
                        initialScale = 0.95f,
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                    )
                ) togetherWith (
                fadeOut(animationSpec = tween(130)) +
                    scaleOut(targetScale = 0.97f, animationSpec = tween(130))
                ) using SizeTransform(
                clip = false,
                sizeAnimationSpec = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 360f) },
            )
        },
        label = "addToPlaylistBodyMorph",
    ) { creating ->
        if (creating) {
            PlaylistNameSheetBody(
                visible = true,
                nameState = nameState,
                canSubmit = canCreate,
                confirmLabel = "Save and add",
                previewArtworkUrl = episodeArtworkUrl,
                previewTitle = episodeTitle ?: "New Playlist",
                onConfirm = onConfirmCreate,
            )
        } else {
            AddToPlaylistPickerList(
                playlists = playlists,
                onStartCreatingNew = onStartCreatingNew,
                onSelectPlaylist = onSelectPlaylist,
            )
        }
    }
}

@Composable
internal fun LiquidPlaylistNameOverlay(
    visible: Boolean,
    backdrop: Backdrop,
    tintColor: Color,
    isLightArtwork: Boolean,
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialName: String = "",
) {
    var wasVisible by rememberSaveable { mutableStateOf(false) }
    val nameState = rememberTextFieldState(initialText = initialName)
    val trimmedName by remember(nameState) {
        derivedStateOf { nameState.text.toString().trim() }
    }
    val canSubmit = trimmedName.isNotEmpty()

    LaunchedEffect(visible, initialName) {
        if (visible && !wasVisible) {
            nameState.setTextAndPlaceCursorAtEnd(initialName)
        }
        wasVisible = visible
    }

    val buttonLabel = if (confirmLabel.equals("Create", ignoreCase = true)) "Save playlist" else confirmLabel

    LiquidPlaylistSheetHost(
        visible = visible,
        backdrop = backdrop,
        tintColor = tintColor,
        isLightArtwork = isLightArtwork,
        title = title,
        frostedLightSurface = true,
        onDismiss = onDismiss,
        headerLeading = {
            LiquidSheetCircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_playlist_cancel"),
            )
        },
        modifier = modifier.testTag("dialog_playlist_name"),
    ) {
        PlaylistNameSheetBody(
            visible = visible,
            nameState = nameState,
            canSubmit = canSubmit,
            confirmLabel = buttonLabel,
            previewArtworkUrl = null,
            previewTitle = title,
            onConfirm = { onConfirm(trimmedName) },
        )
    }
}

@Composable
private fun LiquidPlaylistSheetHost(
    visible: Boolean,
    backdrop: Backdrop,
    tintColor: Color,
    isLightArtwork: Boolean,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showScrim: Boolean = true,
    frostedLightSurface: Boolean = false,
    headerLeading: @Composable () -> Unit = {},
    headerTrailing: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val motion = rememberLiquidSheetBackdropMotion(
        visible = visible,
        glassiness = glassiness,
        isDark = isDark,
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (showScrim && (visible || motion.scrimAlpha > 0.01f)) {
            LiquidSheetScrim(
                alphaProvider = { motion.scrimAlpha },
                dismissible = visible,
                onDismiss = onDismiss,
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = LiquidSheetEnter,
            exit = LiquidSheetExit,
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
        ) {
            LiquidGlassModalSheet(
                backdrop = backdrop,
                tintColor = tintColor,
                isLightArtwork = isLightArtwork,
                title = title,
                subtitle = subtitle,
                onDismiss = onDismiss,
                visible = visible,
                floatingInset = true,
                frostedLightSurface = frostedLightSurface,
                headerLeading = headerLeading,
                headerTrailing = headerTrailing,
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AddToPlaylistPickerList(
    playlists: List<Playlist>,
    onStartCreatingNew: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
) {
    val colors = LocalBrinkColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NewPlaylistTriggerRow(onClick = onStartCreatingNew)

        if (playlists.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { _, playlist ->
                    LiquidPlaylistPickerRow(
                        playlist = playlist,
                        onClick = { onSelectPlaylist(playlist.id) },
                    )
                }
            }
        } else {
            Text(
                text = "Playlists appear here with their podcast artwork.",
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun NewPlaylistTriggerRow(
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val rowFill = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.045f)
    val rowBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_playlist_new_trigger")
            .clip(PlaylistRowShape)
            .background(rowFill)
            .border(0.5.dp, rowBorder, PlaylistRowShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(PickerArtworkStageWidth)
                .height(PickerArtworkCardSize * 1.14f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(PickerArtworkCardSize)
                    .clip(PlaylistTriggerIconShape)
                    .background(BrinkPlaylistsAccent.copy(alpha = if (isDark) 0.28f else 0.15f))
                    .border(
                        0.75.dp,
                        if (isDark) Color.White.copy(alpha = 0.18f) else BrinkPlaylistsAccent.copy(alpha = 0.30f),
                        PlaylistTriggerIconShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (isDark) Color.White else BrinkPlaylistsAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "New Playlist...",
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Create and add this episode",
                style = TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun PlaylistNameSheetBody(
    visible: Boolean,
    nameState: TextFieldState,
    canSubmit: Boolean,
    confirmLabel: String,
    previewArtworkUrl: String?,
    previewTitle: String,
    onConfirm: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(visible) {
        if (visible) {
            focusRequester.requestFocus()
        }
    }

    val cleanArtworkUrl = previewArtworkUrl?.takeIf { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (cleanArtworkUrl != null) {
            val previewItem = remember(cleanArtworkUrl, previewTitle) {
                listOf(
                    ArtworkStackItem(
                        seedId = previewTitle,
                        title = previewTitle,
                        artworkUrl = cleanArtworkUrl,
                    ),
                )
            }
            FannedArtworkStack(
                items = previewItem,
                fallbackIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                accentColor = BrinkPlaylistsAccent,
                cardSize = 72.dp,
                cornerRadius = 18.dp,
            )
        } else {
            PlaylistIdentityBadge()
        }

        LiquidPlaylistInputField(
            state = nameState,
            placeholder = "Playlist name",
            onSubmit = {
                if (canSubmit) onConfirm()
            },
            modifier = Modifier.focusRequester(focusRequester),
        )

        LiquidPlaylistConfirmButton(
            label = confirmLabel,
            enabled = canSubmit,
            onClick = onConfirm,
        )
    }
}

@Composable
private fun LiquidPlaylistConfirmButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val activeFill = if (isDark) Color.White else Color.Black
    val activeInk = if (isDark) Color.Black else Color.White
    val disabledFill = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f)
    val disabledInk = colors.textPrimary.copy(alpha = 0.48f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("dialog_playlist_confirm")
            .clip(CircleShape)
            .background(if (enabled) activeFill else disabledFill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = if (enabled) activeInk else disabledInk,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (enabled) activeInk else disabledInk,
        )
    }
}

@Composable
private fun PlaylistIdentityBadge(
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val offsetX = with(density) { 18.dp.toPx() }
    val offsetY = with(density) { 3.dp.toPx() }

    val backFill = BrinkPlaylistsAccent.copy(alpha = if (isDark) 0.20f else 0.12f)
    val frontBase = if (isDark) colors.surfaceElevated else Color.White
    val frontTint = BrinkPlaylistsAccent.copy(alpha = if (isDark) 0.28f else 0.14f)
    val frontBorder = if (isDark) Color.White.copy(alpha = 0.20f) else BrinkPlaylistsAccent.copy(alpha = 0.28f)

    Box(
        modifier = modifier
            .width(124.dp)
            .height(86.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .graphicsLayer {
                    rotationZ = -12f
                    translationX = -offsetX
                    translationY = offsetY
                }
                .clip(PlaylistRowShape)
                .background(backFill),
        )
        Box(
            modifier = Modifier
                .size(62.dp)
                .graphicsLayer {
                    rotationZ = 12f
                    translationX = offsetX
                    translationY = offsetY
                }
                .clip(PlaylistRowShape)
                .background(backFill),
        )
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(PlaylistBadgeShape)
                .background(frontBase)
                .background(frontTint)
                .border(1.dp, frontBorder, PlaylistBadgeShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = null,
                tint = if (isDark) Color.White else BrinkPlaylistsAccent,
                modifier = Modifier.size(34.dp),
            )
        }
    }
}

@Composable
private fun LiquidPlaylistPickerRow(
    playlist: Playlist,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val rowFill = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.045f)
    val rowBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    val countText = if (playlist.episodeCount == 1) "1 episode" else "${playlist.episodeCount} episodes"
    val artworkItems = remember(playlist.id, playlist.name, playlist.coverArtworkUrls) {
        playlist.coverArtworkUrls
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
            .mapIndexed { idx, url ->
                ArtworkStackItem(
                    seedId = "${playlist.id}_$idx",
                    title = playlist.name,
                    artworkUrl = url,
                )
            }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("playlist_picker_add_${playlist.id}")
            .clip(PlaylistRowShape)
            .background(rowFill)
            .border(0.5.dp, rowBorder, PlaylistRowShape)
            .clickable(role = Role.Button, onClickLabel = "Add episode to ${playlist.name}", onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FannedArtworkStack(
            items = artworkItems,
            fallbackIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
            accentColor = BrinkPlaylistsAccent,
            cardSize = PickerArtworkCardSize,
            cornerRadius = 10.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = countText,
                style = tabularTextStyle(
                    TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                ),
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun LiquidPlaylistInputField(
    state: TextFieldState,
    placeholder: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val fieldFill = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    val fieldBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(PlaylistFieldShape)
            .background(fieldFill)
            .border(0.5.dp, fieldBorder, PlaylistFieldShape)
            .padding(start = 14.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (state.text.isEmpty()) {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = colors.textSecondary,
                )
            }
            BasicTextField(
                state = state,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                ),
                cursorBrush = SolidColor(colors.accentBrink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = { onSubmit() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_playlist_input"),
            )
        }
        if (state.text.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = { state.clearText() }),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear playlist name",
                        tint = colors.textPrimary.copy(alpha = 0.84f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
