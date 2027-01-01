package com.brink.podcast.ui.designsystem.liquid

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import kotlin.math.roundToInt

internal data class LiquidGlassMenuOverlayEntry(
    val id: Int,
    val dismissOnBackPress: Boolean,
    val dismissOnClickOutside: Boolean,
    val onDismissRequest: () -> Unit,
    val overlayContent: @Composable (
        hostCoordinates: LayoutCoordinates?,
        hostSize: IntSize,
        backdrop: Backdrop?,
    ) -> Unit,
)

@Stable
private class HostBoundsState {
    var coordinates by mutableStateOf<LayoutCoordinates?>(null)
    var size by mutableStateOf(IntSize.Zero)
}

@Stable
class LiquidGlassMenuHostState internal constructor() {
    internal var activeEntry by mutableStateOf<LiquidGlassMenuOverlayEntry?>(null)
        private set

    private var nextId = 1

    internal fun allocateId(): Int = nextId++

    internal fun showOrUpdate(entry: LiquidGlassMenuOverlayEntry) {
        activeEntry = entry
    }

    internal fun remove(id: Int) {
        if (activeEntry?.id == id) {
            activeEntry = null
        }
    }
}

val LocalLiquidGlassMenuHost = compositionLocalOf<LiquidGlassMenuHostState?> { null }

@Composable
fun LiquidGlassMenuHost(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val hostState = remember { LiquidGlassMenuHostState() }
    val boundsState = remember { HostBoundsState() }

    CompositionLocalProvider(LocalLiquidGlassMenuHost provides hostState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    if (!coords.isAttached) return@onGloballyPositioned
                    if (boundsState.coordinates != coords) {
                        boundsState.coordinates = coords
                    }
                    if (boundsState.size != coords.size) {
                        boundsState.size = coords.size
                    }
                },
        ) {
            content()
            LiquidGlassMenuOverlayLayer(
                hostState = hostState,
                boundsState = boundsState,
                backdrop = backdrop,
            )
        }
    }
}

@Composable
private fun LiquidGlassMenuOverlayLayer(
    hostState: LiquidGlassMenuHostState,
    boundsState: HostBoundsState,
    backdrop: Backdrop?,
) {
    val entry = hostState.activeEntry ?: return
    BackHandler(enabled = entry.dismissOnBackPress) {
        entry.onDismissRequest()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(96f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(entry.id, entry.dismissOnClickOutside) {
                    detectTapGestures {
                        if (entry.dismissOnClickOutside) {
                            entry.onDismissRequest()
                        }
                    }
                },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f),
        ) {
            entry.overlayContent(boundsState.coordinates, boundsState.size, backdrop)
        }
    }
}

internal fun Rect.toHostIntRect(hostCoordinates: LayoutCoordinates?): IntRect {
    val hostTopLeft = hostCoordinates?.takeIf { it.isAttached }?.localToRoot(Offset.Zero) ?: Offset.Zero
    val left = (this.left - hostTopLeft.x).roundToInt()
    val top = (this.top - hostTopLeft.y).roundToInt()
    val right = (this.right - hostTopLeft.x).roundToInt().coerceAtLeast(left + 1)
    val bottom = (this.bottom - hostTopLeft.y).roundToInt().coerceAtLeast(top + 1)
    return IntRect(
        offset = IntOffset(left, top),
        size = IntSize(right - left, bottom - top),
    )
}
