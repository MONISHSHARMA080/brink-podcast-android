package com.brink.podcast.ui.library

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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

private val PlaylistRowShape = RoundedCornerShape(16.dp)
private val PlaylistFieldShape = RoundedCornerShape(16.dp)
private val PlaylistBadgeShape = RoundedCornerShape(22.dp)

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
    showScrim: Boolean = true,
) {
    LiquidPlaylistSheetHost(
        visible = visible,
        backdrop = backdrop,
        tintColor = tintColor,
        isLightArtwork = isLightArtwork,
        title = "Add to Playlist",
        subtitle = episodeTitle?.takeIf { it.isNotBlank() },
        showScrim = showScrim,
        onDismiss = onDismiss,
        headerLeading = {
            LiquidSheetCircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_playlist_cancel"),
            )
        },
        modifier = modifier.testTag("dialog_playlist_add"),
    ) {
        AddToPlaylistSheetBody(
            playlists = playlists,
            onSelectPlaylist = onSelectPlaylist,
            onCreateAndAdd = onCreateAndAdd,
        )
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
    val nameState = rememberTextFieldState(initialText = initialName)
    val trimmedName = nameState.text.toString().trim()
    val canSubmit = trimmedName.isNotEmpty()

    LiquidPlaylistSheetHost(
        visible = visible,
        backdrop = backdrop,
        tintColor = tintColor,
        isLightArtwork = isLightArtwork,
        title = title,
        onDismiss = onDismiss,
        headerLeading = {
            LiquidSheetCircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_playlist_cancel"),
            )
        },
        headerTrailing = {
            LiquidSheetCircleIconButton(
                icon = Icons.Rounded.Check,
                contentDescription = confirmLabel,
                enabled = canSubmit,
                prominent = true,
                onClick = { if (canSubmit) onConfirm(trimmedName) },
                modifier = Modifier.testTag("dialog_playlist_confirm"),
            )
        },
        modifier = modifier.testTag("dialog_playlist_name"),
    ) {
        PlaylistNameSheetBody(
            visible = visible,
            nameState = nameState,
            canSubmit = canSubmit,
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
                headerLeading = headerLeading,
                headerTrailing = headerTrailing,
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AddToPlaylistSheetBody(
    playlists: List<Playlist>,
    onSelectPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
) {
    val colors = LocalBrinkColors.current
    val nameState = rememberTextFieldState()
    val trimmedName = nameState.text.toString().trim()
    val canCreate = trimmedName.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (playlists.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { _, playlist ->
                    LiquidPlaylistPickerRow(
                        playlist = playlist,
                        onClick = { onSelectPlaylist(playlist.id) },
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
            Text(
                text = "OR CREATE NEW",
                style = TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                ),
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 2.dp),
            )
        } else {
            PlaylistIconBadge(
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }

        LiquidPlaylistInputField(
            state = nameState,
            placeholder = "New playlist name",
            onSubmit = {
                if (canCreate) onCreateAndAdd(trimmedName)
            },
        )

        LiquidPlaylistPrimaryButton(
            label = "Create & Add",
            enabled = canCreate,
            onClick = { onCreateAndAdd(trimmedName) },
        )
    }
}

@Composable
private fun PlaylistNameSheetBody(
    visible: Boolean,
    nameState: TextFieldState,
    canSubmit: Boolean,
    onConfirm: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(visible) {
        if (visible) {
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PlaylistIconBadge()

        LiquidPlaylistInputField(
            state = nameState,
            placeholder = "Playlist name",
            onSubmit = {
                if (canSubmit) onConfirm()
            },
            modifier = Modifier.focusRequester(focusRequester),
        )
    }
}

@Composable
private fun PlaylistIconBadge(
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val badgeFill = BrinkPlaylistsAccent.copy(alpha = if (isDark) 0.24f else 0.14f)
    val badgeBorder = if (isDark) Color.White.copy(alpha = 0.14f) else BrinkPlaylistsAccent.copy(alpha = 0.22f)

    Box(
        modifier = modifier
            .size(72.dp)
            .clip(PlaylistBadgeShape)
            .background(badgeFill)
            .border(0.75.dp, badgeBorder, PlaylistBadgeShape),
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

@Composable
private fun LiquidPlaylistPickerRow(
    playlist: Playlist,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val rowFill = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val rowBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    val countText = if (playlist.episodeCount == 1) "1 episode" else "${playlist.episodeCount} episodes"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PlaylistRowShape)
            .background(rowFill)
            .border(0.5.dp, rowBorder, PlaylistRowShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BrinkPlaylistsAccent.copy(alpha = if (isDark) 0.30f else 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = null,
                tint = if (isDark) Color.White else BrinkPlaylistsAccent,
                modifier = Modifier.size(20.dp),
            )
        }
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
            Spacer(Modifier.height(1.dp))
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
                .size(30.dp)
                .clip(CircleShape)
                .background(if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add to ${playlist.name}",
                tint = colors.textPrimary,
                modifier = Modifier.size(17.dp),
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
    val fieldBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(PlaylistFieldShape)
            .background(fieldFill)
            .border(0.5.dp, fieldBorder, PlaylistFieldShape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.weight(1f),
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
                    color = colors.textPrimary.copy(alpha = 0.56f),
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
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f),
                    )
                    .clickable(role = Role.Button, onClick = { state.clearText() }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear playlist name",
                    tint = colors.textPrimary.copy(alpha = 0.78f),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun LiquidPlaylistPrimaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val activeFill = if (isDark) Color.White else Color.Black
    val activeText = if (isDark) Color.Black else Color.White
    val disabledFill = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
    val disabledText = colors.textPrimary.copy(alpha = 0.52f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(if (enabled) activeFill else disabledFill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (enabled) activeText else disabledText,
        )
    }
}
