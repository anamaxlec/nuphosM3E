package ai.nuphos.android.ui.components

import android.os.SystemClock
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A secondary sheet pushed inside an open [NuphosFloatingDialog] or [NuphosFloatingSheet] window
 * rather than opening a separate Android dialog window, so the underlying window keeps its focus
 * (preserving the IME in New Task) and Back / the sheet's own dismiss smoothly return to it.
 */
@Stable
class FloatingSheetLayer internal constructor() {
    val id = Any()
    var content: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null
    var containerColor: Color? = null
    var heightFraction: Float? = null
    var cornerRadius: Dp = 28.dp
    var dismissOnBackPress: Boolean = true
    var dismissOnClickOutside: Boolean = true
    /** Starts the exit animation before invoking [onDismissRequest]. */
    var dismiss: () -> Unit = { requestDismiss() }
    /** Invoked after the exit animation completes when dismissed through [requestDismiss]. */
    var onDismissRequest: () -> Unit = {}
    var visible by mutableStateOf(true)
    var dismissRequested by mutableStateOf(false)
    /** Press position inside the host when this sheet opened; kept stable so exit collapses to the same place. */
    var anchor: Offset? = null
    /** Monotonic uptime timestamp when [anchor] was recorded inside the host. */
    var anchorAtMs: Long = 0L

    fun requestDismiss() {
        if (dismissRequested) return
        dismissRequested = true
        visible = false
    }
}

@Stable
class FloatingSheetHost {
    val layers = mutableStateListOf<FloatingSheetLayer>()
    /** Last press position inside the host, in host-local pixels: the origin a nested sheet grows from. */
    var tapAnchor: Offset? = null
    var tapAnchorAtMs: Long = 0L
    val top: FloatingSheetLayer? get() = layers.lastOrNull { it.visible }

    fun recordTap(point: Offset, nowMs: Long = SystemClock.uptimeMillis()) {
        tapAnchor = point
        tapAnchorAtMs = nowMs
    }

    /** The origin stays with the layer: later presses (like dismissing on the scrim) must not move its exit animation. */
    fun push(layer: FloatingSheetLayer) {
        layer.anchor = tapAnchor
        layer.anchorAtMs = tapAnchorAtMs
        layers.add(layer)
    }

    /** Starts the layer's exit animation when the caller unmounts it directly; the host drops it once finished. */
    fun close(layer: FloatingSheetLayer) {
        layer.visible = false
    }

    fun drop(layer: FloatingSheetLayer) {
        layers.remove(layer)
    }
}

/** Non-null inside a floating dialog or floating sheet window: nested [NuphosFloatingSheet]s layer into it. */
val LocalFloatingSheetHost = compositionLocalOf<FloatingSheetHost?> { null }

/**
 * The last press in the app's main window or a popup window, in screen/window pixels. Top-level
 * sheets open anchored at this point, so they bloom from the control that was tapped rather than
 * from an unrelated corner.
 */
object TapAnchor {
    data class Sample(val position: Offset, val atMs: Long)

    @Volatile private var position: Offset? = null
    @Volatile private var atMs: Long = 0L

    fun record(point: Offset) {
        position = point
        atMs = SystemClock.uptimeMillis()
    }

    fun recent(maxAgeMs: Long = 2_000L): Offset? =
        position?.takeIf { SystemClock.uptimeMillis() - atMs <= maxAgeMs }

    fun recentSample(maxAgeMs: Long = 2_000L): Sample? {
        val pos = position ?: return null
        val ts = atMs
        return if (SystemClock.uptimeMillis() - ts <= maxAgeMs) Sample(pos, ts) else null
    }
}

/** Records presses anywhere in this layout (observation only; children still receive them). */
fun Modifier.recordTapAnchor(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Press) {
                event.changes.firstOrNull()?.let { TapAnchor.record(it.position) }
            }
        }
    }
}

/**
 * Records presses inside a popup window (menus, popovers) at their screen position, so a sheet
 * opened from one of its rows anchors beside that row instead of an earlier press in the activity window.
 */
@Composable
fun Modifier.recordTapAnchorOnScreen(): Modifier {
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin = it.positionOnScreen() }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) {
                        event.changes.firstOrNull()?.let { TapAnchor.record(origin + it.position) }
                    }
                }
            }
        }
}
