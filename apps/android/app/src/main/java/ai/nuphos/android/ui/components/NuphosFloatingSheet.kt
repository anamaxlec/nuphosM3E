package ai.nuphos.android.ui.components

import ai.nuphos.android.ui.theme.LocalDarkTheme
import ai.nuphos.android.ui.theme.NuphosMotion
import android.view.WindowManager
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Restrained M3 Expressive motion & placement math shared by top-level [NuphosFloatingSheet]
 * dialogs and nested [FloatingSheetLayerWindow] overlays:
 * - Strictly uniform scale (`scaleX == scaleY`, never squashed)
 * - Centered placement inside the available host viewport so async loads, group expansions, or
 *   keyboard height changes never flip the sheet across the screen
 * - Anchored [TransformOrigin] + subtle directional glide captured from the triggering press
 */
object NuphosFloatingSheetDefaults {
    val HorizontalMargin: Dp = 12.dp
    val VerticalMargin: Dp = 12.dp
    val MaxWidth: Dp = 440.dp
    const val MaxHeightFraction = 0.88f
    /** Strict uniform scale at the start of enter (`scaleX == scaleY`). */
    const val EnterInitialScale = 0.92f
    /** Strict uniform scale at the end of exit (`scaleX == scaleY`). */
    const val ExitTargetScale = 0.94f
    /** Subtle directional emerge distance on enter. */
    val EnterTranslationY: Dp = 12.dp
    /** Subtle directional recede distance on exit. */
    val ExitTranslationY: Dp = 8.dp
    /** Restrained M3E enter spring damping (no jelly overshoot). */
    const val EnterDampingRatio = 0.90f
    const val EnterStiffness = Spring.StiffnessMedium
    const val EnterFadeDurationMs = 150
    const val ExitDurationMs = 150
    const val ExitFadeDurationMs = 130

    data class Placement(
        val x: Int,
        val y: Int,
        val pivot: TransformOrigin,
        /** `+1f` emerges upward from a lower anchor; `-1f` emerges downward from an upper anchor. */
        val directionSign: Float,
    )

    /** Strict uniform scale (`scaleX == scaleY`) for floating sheet enter/exit transitions. */
    fun uniformScale(progress: Float, dismissing: Boolean): Float {
        val base = if (dismissing) ExitTargetScale else EnterInitialScale
        return lerp(base, 1f, progress.coerceIn(0f, 1.02f))
    }

    /**
     * Computes stable centered coordinates inside [hostSize] and an anchored [TransformOrigin]
     * pointing toward [anchor] (in host-local pixels), so height changes never jump the card.
     */
    fun computePlacement(
        hostSize: IntSize,
        cardSize: IntSize,
        anchor: Offset?,
        marginPx: Int,
    ): Placement {
        val maxX = (hostSize.width - cardSize.width - marginPx).coerceAtLeast(marginPx)
        val maxY = (hostSize.height - cardSize.height - marginPx).coerceAtLeast(marginPx)
        val x = ((hostSize.width - cardSize.width) / 2).coerceIn(marginPx, maxX)
        val y = ((hostSize.height - cardSize.height) / 2).coerceIn(marginPx, maxY)
        val pivot = if (anchor != null && cardSize.width > 0 && cardSize.height > 0) {
            val px = ((anchor.x - x) / cardSize.width.toFloat()).coerceIn(0.15f, 0.85f)
            val py = ((anchor.y - y) / cardSize.height.toFloat()).coerceIn(0.08f, 0.92f)
            TransformOrigin(px, py)
        } else {
            TransformOrigin(0.5f, 0.5f)
        }
        val directionSign = if (pivot.pivotFractionY >= 0.5f) 1f else -1f
        return Placement(x = x, y = y, pivot = pivot, directionSign = directionSign)
    }
}

/**
 * A secondary sheet as an M3E floating window instead of a bottom sheet. Inside an open
 * [NuphosFloatingDialog] or [NuphosFloatingSheet] it layers into that window's [FloatingSheetHost]
 * so the underlying window keeps focus (and IME); at the top level it opens its own dialog window
 * anchored to the last tap ([TapAnchor]). Either way `content` receives the animated `dismiss` so
 * Cancel/Done/Save/Close all play the collapse transition cleanly.
 */
@Composable
fun NuphosFloatingSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    anchorBoundsInScreen: Rect = Rect.Zero,
    anchorAlignment: NuphosFloatingAnchor = NuphosFloatingAnchor.TopCenter,
    heightFraction: Float? = null,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    secure: Boolean = false,
    containerColor: Color? = null,
    cornerRadius: Dp = 28.dp,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    val host = LocalFloatingSheetHost.current
    if (host != null) {
        val latestContent = rememberUpdatedState(content)
        val latestDismiss = rememberUpdatedState(onDismissRequest)
        val layer = remember {
            FloatingSheetLayer().also { layer ->
                layer.dismiss = { layer.requestDismiss() }
                layer.onDismissRequest = { latestDismiss.value() }
                layer.content = { dismiss -> latestContent.value.invoke(this, dismiss) }
            }
        }
        layer.containerColor = containerColor
        layer.heightFraction = heightFraction
        layer.cornerRadius = cornerRadius
        layer.dismissOnBackPress = dismissOnBackPress
        layer.dismissOnClickOutside = dismissOnClickOutside
        DisposableEffect(host) {
            host.push(layer)
            onDispose { host.close(layer) }
        }
        return
    }
    AnchoredSheetDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        heightFraction = heightFraction,
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        secure = secure,
        containerColor = containerColor,
        cornerRadius = cornerRadius,
        content = content,
    )
}

/** A top-level floating sheet window with measured-first M3E bloom and a nested [FloatingSheetHost]. */
@Composable
private fun AnchoredSheetDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    heightFraction: Float?,
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
    secure: Boolean,
    containerColor: Color?,
    cornerRadius: Dp,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    val isDark = LocalDarkTheme.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val sheetHost = remember { FloatingSheetHost() }
    val progress = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    var dismissing by remember { mutableStateOf(false) }
    var measured by remember { mutableStateOf(false) }
    var lockedPivot by remember { mutableStateOf(TransformOrigin(0.5f, 0.5f)) }
    var lockedDirectionSign by remember { mutableStateOf(1f) }
    var hostOriginOnScreen by remember { mutableStateOf(Offset.Zero) }
    val cardColor = containerColor ?: if (isDark) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surfaceContainerLow
    // Captured once so the origin is the control that opened the sheet, not later presses.
    val tap = remember { TapAnchor.recent() }

    fun requestDismiss() {
        // Close a nested sheet inside this window first, keeping this sheet and its IME intact.
        sheetHost.top?.let { layer ->
            if (layer.dismissOnBackPress) layer.requestDismiss()
            return
        }
        if (dismissing) return
        dismissing = true
        scope.launch {
            val exitMotion = tween<Float>(
                durationMillis = NuphosFloatingSheetDefaults.ExitDurationMs,
                easing = FastOutLinearInEasing,
            )
            val exitFade = tween<Float>(
                durationMillis = NuphosFloatingSheetDefaults.ExitFadeDurationMs,
                easing = FastOutLinearInEasing,
            )
            val p = launch { progress.animateTo(0f, exitMotion) }
            val a = launch { alpha.animateTo(0f, exitFade) }
            p.join()
            a.join()
            onDismissRequest()
        }
    }

    LaunchedEffect(measured) {
        if (!measured || dismissing) return@LaunchedEffect
        launch {
            progress.animateTo(
                1f,
                spring(
                    dampingRatio = NuphosFloatingSheetDefaults.EnterDampingRatio,
                    stiffness = NuphosFloatingSheetDefaults.EnterStiffness,
                ),
            )
        }
        launch {
            alpha.animateTo(
                1f,
                tween(NuphosFloatingSheetDefaults.EnterFadeDurationMs, easing = FastOutSlowInEasing),
            )
        }
    }

    Dialog(
        onDismissRequest = { if (dismissOnBackPress) requestDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                window.setWindowAnimations(0)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                window.setDimAmount(0f)
                window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
                window.isNavigationBarContrastEnforced = false
                @Suppress("DEPRECATION")
                run {
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                }
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
                androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
        Box(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha.value.coerceIn(0f, 1f) }
                    .background(Color.Black.copy(alpha = if (isDark) 0.50f else 0.30f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = dismissOnClickOutside && !dismissing,
                        onClick = ::requestDismiss,
                    ),
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
                    .onGloballyPositioned { hostOriginOnScreen = it.positionOnScreen() }
                    .pointerInput(sheetHost) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Press) {
                                    event.changes.firstOrNull()?.let { sheetHost.recordTap(it.position) }
                                }
                            }
                        }
                    },
            ) {
                val leftInset = WindowInsets.systemBars.getLeft(density, layoutDirection).toFloat()
                val topInset = WindowInsets.systemBars.getTop(density).toFloat()
                val marginPx = with(density) { NuphosFloatingSheetDefaults.HorizontalMargin.roundToPx() }
                val maxWidthPx = with(density) { NuphosFloatingSheetDefaults.MaxWidth.roundToPx() }
                val enterTranslateYPx = with(density) { NuphosFloatingSheetDefaults.EnterTranslationY.toPx() }
                val exitTranslateYPx = with(density) { NuphosFloatingSheetDefaults.ExitTranslationY.toPx() }
                val hostWidthPx = constraints.maxWidth
                val hostHeightPx = constraints.maxHeight
                val cardWidthPx = minOf(maxWidthPx, (hostWidthPx - 2 * marginPx).coerceAtLeast(1))
                val maxCardHeightPx = ((hostHeightPx - 2 * marginPx) * (heightFraction ?: NuphosFloatingSheetDefaults.MaxHeightFraction))
                    .roundToInt()
                    .coerceAtLeast(1)
                val anchorInHost = tap?.let {
                    if (hostOriginOnScreen != Offset.Zero) Offset(it.x - hostOriginOnScreen.x, it.y - hostOriginOnScreen.y)
                    else Offset(it.x - leftInset, it.y - topInset)
                }
                val shape = RoundedCornerShape(cornerRadius)
                val rimColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.35f)

                CompositionLocalProvider(LocalFloatingSheetHost provides sheetHost) {
                    Layout(
                        modifier = Modifier.fillMaxSize(),
                        content = {
                            // Outer Box owns shadow + rounded clip so inner animateContentSize (which applies
                            // rectangular clipToBounds) can never flatten the 28dp card corners during resize frames.
                            Box(
                                modifier = modifier
                                    .width(with(density) { cardWidthPx.toDp() })
                                    .then(
                                        if (heightFraction != null) Modifier.fillMaxHeight()
                                        else Modifier.heightIn(max = with(density) { maxCardHeightPx.toDp() })
                                    )
                                    .graphicsLayer {
                                        if (!measured) {
                                            this.alpha = 0f
                                            return@graphicsLayer
                                        }
                                        val sp = progress.value
                                        val scale = NuphosFloatingSheetDefaults.uniformScale(sp, dismissing)
                                        val shiftPx = if (dismissing) exitTranslateYPx else enterTranslateYPx
                                        scaleX = scale
                                        scaleY = scale
                                        translationY = lerp(lockedDirectionSign * shiftPx, 0f, sp.coerceIn(0f, 1.02f))
                                        this.alpha = alpha.value.coerceIn(0f, 1f)
                                        transformOrigin = lockedPivot
                                    }
                                    .nuphosMenuShadow(
                                        fillColor = cardColor,
                                        rimColor = rimColor,
                                        isDark = isDark,
                                        cornerRadius = cornerRadius,
                                    )
                                    .clip(shape)
                                    .background(cardColor, shape)
                                    .pointerInput(Unit) {},
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (heightFraction != null) Modifier.fillMaxHeight()
                                            else Modifier.animateContentSize(
                                                NuphosMotion.settle(NuphosMotion.RESIZE, IntSize.VisibilityThreshold),
                                            )
                                        ),
                                ) {
                                    content(::requestDismiss)
                                }
                            }
                        },
                    ) { measurables, outerConstraints ->
                        val childConstraints = Constraints(
                            minWidth = cardWidthPx.coerceAtMost(outerConstraints.maxWidth),
                            maxWidth = cardWidthPx.coerceAtMost(outerConstraints.maxWidth),
                            minHeight = if (heightFraction != null) maxCardHeightPx.coerceAtMost(outerConstraints.maxHeight) else 0,
                            maxHeight = maxCardHeightPx.coerceAtMost(outerConstraints.maxHeight),
                        )
                        val placeable = measurables.first().measure(childConstraints)
                        val placement = NuphosFloatingSheetDefaults.computePlacement(
                            hostSize = IntSize(outerConstraints.maxWidth, outerConstraints.maxHeight),
                            cardSize = IntSize(placeable.width, placeable.height),
                            anchor = anchorInHost,
                            marginPx = marginPx,
                        )
                        if (!measured && placeable.width > 0 && placeable.height > 0) {
                            lockedPivot = placement.pivot
                            lockedDirectionSign = placement.directionSign
                            measured = true
                        }
                        layout(outerConstraints.maxWidth, outerConstraints.maxHeight) {
                            placeable.placeRelative(placement.x, placement.y)
                        }
                    }

                    FloatingSheetLayerStack(
                        host = sheetHost,
                        cardColor = cardColor,
                        parentOriginOnScreen = hostOriginOnScreen,
                    )
                }
            }
        }
    }
}
