package ai.nuphos.android.ui.components

import ai.nuphos.android.R
import ai.nuphos.android.ui.theme.LocalDarkTheme
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import ai.nuphos.android.ui.theme.NuphosMotion
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

/** Fallback anchor slot when screen bounds have not yet been measured. */
enum class NuphosFloatingAnchor { TopStart, TopCenter, TopEnd }

/**
 * Geometry constants and pure math helpers for [NuphosFloatingDialog].
 *
 * Concentric corner invariant:
 * - Outer card corner radius = [CornerRadius] (`36.dp`)
 * - Circular corner action button diameter = `44.dp` (`22.dp` inner radius)
 * - Uniform top & side inset around the button = [ConcentricCornerInset] (`14.dp`)
 * - `22.dp + 14.dp = 36.dp == CornerRadius`, so the button circle and outer card corner share the
 *   exact same center (`36.dp, 36.dp`) and maintain a strict `14.dp` gap at every angle (0°, 45°, 90°).
 * - For headerless dialogs whose first child is a `24.dp`-radius Hero card, `12.dp` inner padding
 *   likewise satisfies `24.dp + 12.dp = 36.dp == CornerRadius`.
 */
object NuphosFloatingDialogDefaults {
    val HorizontalMargin: Dp = 12.dp
    val BottomMargin: Dp = 16.dp
    /** Concentric outer radius: `22.dp` (44dp button radius) + `14.dp` uniform inset = `36.dp`. */
    val CornerRadius: Dp = 36.dp
    val MaxWidth: Dp = 460.dp
    /** Uniform inset between a `44.dp` corner button and the card's top/side edges. */
    val ConcentricCornerInset: Dp = 14.dp
    /** Padding applied to a `48.dp` touch-target button (`2.dp` internal inset) so its `44.dp` circle sits `14.dp` from the edge. */
    val HeaderActionStartPadding: Dp = 12.dp
    /** Distance from card edge to a concentric corner button's center (`14.dp + 22.dp = 36.dp`). */
    val ConcentricCenterInset: Dp = CornerRadius
    /** Padding above the source button's top edge so the floating card covers the top bar without entering the status bar. */
    val TopCoverInset: Dp = 14.dp
    /** Reserved header height for dialogs with corner controls (`14.dp` top + `44.dp` button + `14.dp` bottom = `72.dp`). */
    val DefaultHeaderHeight: Dp = 72.dp
    val SwipeDismissThreshold: Dp = 76.dp
    /** Uniform scale at the start of expansion (`scaleX == scaleY` strictly, never squashed). */
    const val EnterInitialScale = 0.92f
    /** Uniform scale at the end of collapse (`scaleX == scaleY` strictly, crisp exit). */
    const val ExitTargetScale = 0.94f
    /** Subtle vertical emerge offset on enter (`-16.dp -> 0.dp`). */
    val EnterTranslationY: Dp = (-16).dp
    /** Subtle upward lift offset on exit (`0.dp -> -10.dp`). */
    val ExitTranslationY: Dp = (-10).dp
    /** Restrained M3E enter spring damping (delicate settle without whole-card wobble). */
    const val EnterDampingRatio = 0.88f
    const val ExitDurationMs = 160
    /** How long a pushed sheet layer takes to slide away before the host drops it. */
    const val LayerExitDurationMs = 300L
    const val ExitFadeDurationMs = 140

    /** Computes uniform scale `(scaleX == scaleY)` for the current transition phase. */
    fun uniformScale(progress: Float, dismissing: Boolean, dragFraction: Float = 0f): Float {
        val base = if (dismissing) ExitTargetScale else EnterInitialScale
        val dragScale = 1f - dragFraction.coerceIn(0f, 1f) * 0.04f
        return (lerp(base, 1f, progress) * dragScale).coerceAtLeast(0.5f)
    }

    /** Parent swipe-to-dismiss must stay disabled while any nested sheet layer is active above it. */
    fun canSwipeToDismiss(
        enableSwipeToDismiss: Boolean,
        dismissing: Boolean,
        hasNestedSheet: Boolean,
    ): Boolean = enableSwipeToDismiss && !dismissing && !hasNestedSheet

    /**
     * Computes the vertical top position (in dialog-root pixels) for the floating card so that it
     * begins right below the system status bar and fully covers the underlying top bar buttons.
     */
    fun computeCardTopPx(
        localAnchorTop: Float,
        hasAnchor: Boolean,
        statusBarTopPx: Float,
        topCoverInsetPx: Float,
    ): Float = if (hasAnchor) {
        (localAnchorTop - topCoverInsetPx).coerceAtLeast(statusBarTopPx)
    } else {
        statusBarTopPx
    }

    /**
     * Computes the [TransformOrigin] inside the dialog card corresponding to the clicked source button.
     */
    fun computePivot(
        localAnchorCenter: Offset,
        hasAnchor: Boolean,
        cardBoundsInDialog: Rect,
        fallback: NuphosFloatingAnchor,
    ): TransformOrigin {
        if (hasAnchor && cardBoundsInDialog.width > 0f && cardBoundsInDialog.height > 0f) {
            val px = ((localAnchorCenter.x - cardBoundsInDialog.left) / cardBoundsInDialog.width).coerceIn(0f, 1f)
            val py = ((localAnchorCenter.y - cardBoundsInDialog.top) / cardBoundsInDialog.height).coerceAtLeast(0f).coerceAtMost(1f)
            return TransformOrigin(px, py)
        }
        return when (fallback) {
            NuphosFloatingAnchor.TopStart -> TransformOrigin(0.10f, 0.05f)
            NuphosFloatingAnchor.TopCenter -> TransformOrigin(0.5f, 0.05f)
            NuphosFloatingAnchor.TopEnd -> TransformOrigin(0.90f, 0.05f)
        }
    }

    /**
     * Computes the resting center of the close button inside the card so it is strictly concentric
     * with the card's [cornerRadiusPx] outer corner (`inset = cornerRadius - buttonRadius` uniformly
     * on top and side).
     */
    fun computeRestingCloseCenterInCard(
        cardWidthPx: Float,
        fallback: NuphosFloatingAnchor,
        concentricCenterPx: Float,
    ): Offset {
        if (cardWidthPx <= 0f) return Offset(concentricCenterPx, concentricCenterPx)
        val x = when (fallback) {
            NuphosFloatingAnchor.TopStart -> concentricCenterPx
            NuphosFloatingAnchor.TopCenter -> cardWidthPx / 2f
            NuphosFloatingAnchor.TopEnd -> (cardWidthPx - concentricCenterPx).coerceAtLeast(concentricCenterPx)
        }
        return Offset(x, concentricCenterPx)
    }

    /**
     * Computes the starting center of the morphing close button (aligned to the clicked source
     * button in card coordinates) before gliding into [computeRestingCloseCenterInCard].
     */
    fun computeAnchorCenterInCard(
        localAnchorCenter: Offset,
        hasAnchor: Boolean,
        cardBoundsInDialog: Rect,
        fallback: NuphosFloatingAnchor,
        touchTargetPx: Float,
        concentricCenterPx: Float,
    ): Offset {
        val resting = computeRestingCloseCenterInCard(cardBoundsInDialog.width, fallback, concentricCenterPx)
        if (!hasAnchor || cardBoundsInDialog.width <= 0f) return resting
        val halfTarget = touchTargetPx / 2f
        val cx = (localAnchorCenter.x - cardBoundsInDialog.left)
            .coerceIn(halfTarget, (cardBoundsInDialog.width - halfTarget).coerceAtLeast(halfTarget))
        val cy = (localAnchorCenter.y - cardBoundsInDialog.top)
            .coerceAtLeast(halfTarget)
        return Offset(cx, cy)
    }
}

/** Exposes animated dismissal and transition state to callers inside [NuphosFloatingDialog]. */
@Stable
interface NuphosFloatingDialogScope {
    /** Plays the anchored spring collapse animation back to the source button, then unmounts. */
    fun dismiss()
    /** Spatial spring progress (0 = collapsed into source button, 1 = expanded dialog; may gently overshoot). */
    val spatialProgress: Float
    /** Non-overshooting effects progress in [0f, 1f]. */
    val effectsProgress: Float
    /** Vertical center of the header row, in Dp. */
    val headerCenterY: Dp
    /** Total reserved header height inside the card, in Dp (`0.dp` when [showHeader] is false). */
    val headerHeight: Dp
}

/**
 * Anchored Material 3 Expressive floating modal dialog:
 * - Expands via [MaterialTheme.motionScheme] spatial + effects springs from the clicked button's
 *   measured screen [TransformOrigin], and elastically collapses back into that exact same anchor
 *   before unmounting when dismissed via the close button, scrim, system Back, or downward swipe.
 * - When [showCloseButton] is true, places [NuphosMorphingCloseButton] starting directly over the
 *   source button and smoothly settling into the strictly concentric `(width - cornerRadius, cornerRadius)`
 *   corner slot so the button never crowds the outer corner curve.
 * - When [showCloseButton] and [showHeader] are false (e.g. Bot details), renders a completely
 *   clean headerless floating card starting directly with the Hero card in concentric inset harmony.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosFloatingDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    anchorBoundsInScreen: Rect = Rect.Zero,
    anchorAlignment: NuphosFloatingAnchor = NuphosFloatingAnchor.TopEnd,
    closeAlignment: NuphosFloatingAnchor = anchorAlignment,
    showCloseButton: Boolean = true,
    showHeader: Boolean = showCloseButton,
    enableSwipeToDismiss: Boolean = false,
    closeContentDescription: String = "",
    closeTestTag: String? = null,
    sourceIcon: (@Composable (tint: Color) -> Unit)? = null,
    heightFraction: Float? = 0.94f,
    maxWidth: Dp = NuphosFloatingDialogDefaults.MaxWidth,
    cornerRadius: Dp = NuphosFloatingDialogDefaults.CornerRadius,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    /** Adds FLAG_SECURE to the dialog window (sign-in and other sensitive sheets). */
    secure: Boolean = false,
    /** Card fill; null uses the default surfaceContainerLow (background in dark). */
    containerColor: Color? = null,
    headerContent: @Composable NuphosFloatingDialogScope.() -> Unit = {},
    content: @Composable ColumnScope.(NuphosFloatingDialogScope) -> Unit,
) {
    val isDark = LocalDarkTheme.current
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val sheetHost = remember { FloatingSheetHost() }

    val spatialProgress = remember { Animatable(0f) }
    val effectsProgress = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    var dismissing by remember { mutableStateOf(false) }

    fun requestDismiss(fromScrim: Boolean = false) {
        // A sheet pushed inside the card closes first; the floating dialog itself stays open underneath.
        sheetHost.top?.let { layer ->
            val allowed = if (fromScrim) layer.dismissOnClickOutside else layer.dismissOnBackPress
            if (allowed) layer.requestDismiss()
            return
        }
        if (dismissing) return
        dismissing = true
        scope.launch {
            val exitMotion = tween<Float>(
                durationMillis = NuphosFloatingDialogDefaults.ExitDurationMs,
                easing = FastOutLinearInEasing,
            )
            val exitFade = tween<Float>(
                durationMillis = NuphosFloatingDialogDefaults.ExitFadeDurationMs,
                easing = FastOutLinearInEasing,
            )
            val spatialJob = launch { spatialProgress.animateTo(0f, exitMotion) }
            val effectsJob = launch { effectsProgress.animateTo(0f, exitFade) }
            val dragJob = launch {
                if (dragOffsetY.value > 0f) dragOffsetY.animateTo(0f, exitMotion)
            }
            spatialJob.join()
            effectsJob.join()
            dragJob.join()
            onDismissRequest()
        }
    }

    val cardColor = containerColor ?: if (isDark) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val rimColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.35f)
    val scrimColor = Color.Black.copy(alpha = if (isDark) 0.58f else 0.42f)
    val shape = RoundedCornerShape(cornerRadius)

    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val topCoverInsetPx = with(density) { NuphosFloatingDialogDefaults.TopCoverInset.toPx() }
    val touchTargetPx = with(density) { NuphosIconButtonDefaults.TouchTarget.toPx() }
    val concentricCenterPx = with(density) { cornerRadius.toPx() }
    val dismissThresholdPx = with(density) { NuphosFloatingDialogDefaults.SwipeDismissThreshold.toPx() }

    var dialogOriginOnScreen by remember { mutableStateOf(Offset.Zero) }
    var cardBoundsInDialog by remember { mutableStateOf(Rect.Zero) }

    // The Dialog attaches in its own window. Starting in the parent composition can consume the
    // enter spring before the first frame and use the fallback pivot for a measured anchor.
    val measured = cardBoundsInDialog.width > 0f && cardBoundsInDialog.height > 0f
    LaunchedEffect(measured) {
        if (!measured || dismissing) return@LaunchedEffect
        launch {
            spatialProgress.animateTo(
                1f,
                spring(
                    dampingRatio = NuphosFloatingDialogDefaults.EnterDampingRatio,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch { effectsProgress.animateTo(1f, motion.fastEffectsSpec()) }
    }

    val hasAnchor = anchorBoundsInScreen != Rect.Zero &&
        anchorBoundsInScreen.width > 0f &&
        anchorBoundsInScreen.height > 0f
    val localAnchor = if (hasAnchor) anchorBoundsInScreen.translate(-dialogOriginOnScreen) else Rect.Zero

    val cardTopPx = NuphosFloatingDialogDefaults.computeCardTopPx(
        localAnchorTop = localAnchor.top,
        hasAnchor = hasAnchor,
        statusBarTopPx = statusBarTopPx,
        topCoverInsetPx = topCoverInsetPx,
    )
    val cardPivot = NuphosFloatingDialogDefaults.computePivot(
        localAnchorCenter = localAnchor.center,
        hasAnchor = hasAnchor,
        cardBoundsInDialog = cardBoundsInDialog,
        fallback = anchorAlignment,
    )
    val restingCloseCenter = NuphosFloatingDialogDefaults.computeRestingCloseCenterInCard(
        cardWidthPx = cardBoundsInDialog.width,
        fallback = closeAlignment,
        concentricCenterPx = concentricCenterPx,
    )
    val anchorCloseCenter = NuphosFloatingDialogDefaults.computeAnchorCenterInCard(
        localAnchorCenter = localAnchor.center,
        hasAnchor = hasAnchor,
        cardBoundsInDialog = cardBoundsInDialog,
        fallback = closeAlignment,
        touchTargetPx = touchTargetPx,
        concentricCenterPx = concentricCenterPx,
    )
    val enterTranslationYPx = with(density) { NuphosFloatingDialogDefaults.EnterTranslationY.toPx() }
    val exitTranslationYPx = with(density) { NuphosFloatingDialogDefaults.ExitTranslationY.toPx() }
    val headerCenterYDp = cornerRadius
    val headerHeightDp = if (showHeader) cornerRadius * 2f else 0.dp

    val swipeConnection = remember(enableSwipeToDismiss, dismissThresholdPx) {
        object : NestedScrollConnection {
            private fun canSwipe(): Boolean = NuphosFloatingDialogDefaults.canSwipeToDismiss(
                enableSwipeToDismiss = enableSwipeToDismiss,
                dismissing = dismissing,
                hasNestedSheet = sheetHost.layers.isNotEmpty(),
            )

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!canSwipe()) return Offset.Zero
                val current = dragOffsetY.value
                if (current > 0f && available.y < 0f) {
                    val next = (current + available.y).coerceAtLeast(0f)
                    val consumedY = next - current
                    scope.launch { dragOffsetY.snapTo(next) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!canSwipe()) return Offset.Zero
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    val next = (dragOffsetY.value + available.y).coerceAtMost(dismissThresholdPx * 3f)
                    scope.launch { dragOffsetY.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!canSwipe()) return Velocity.Zero
                val current = dragOffsetY.value
                if (current <= 0f) return Velocity.Zero
                if (current >= dismissThresholdPx || (current > 16f && available.y > 700f)) {
                    requestDismiss()
                } else {
                    dragOffsetY.animateTo(0f, motion.fastSpatialSpec())
                }
                return available
            }
        }
    }

    val dialogScope = object : NuphosFloatingDialogScope {
        override fun dismiss() = requestDismiss()
        override val spatialProgress: Float get() = spatialProgress.value
        override val effectsProgress: Float get() = effectsProgress.value.coerceIn(0f, 1f)
        override val headerCenterY: Dp get() = headerCenterYDp
        override val headerHeight: Dp get() = headerHeightDp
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
                window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                )
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
                window.isNavigationBarContrastEnforced = false
                @Suppress("DEPRECATION")
                run {
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                }
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { dialogOriginOnScreen = it.positionOnScreen() },
        ) {
            val dragFraction = (dragOffsetY.value / (dismissThresholdPx * 3f)).coerceIn(0f, 1f)

            // Soft translucent scrim covering the underlying screen edge-to-edge.
            val scrimLabel = stringResource(R.string.shell_close)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = scrimLabel }
                    .graphicsLayer {
                        alpha = (effectsProgress.value.coerceIn(0f, 1f) * (1f - dragFraction * 0.45f))
                            .coerceIn(0f, 1f)
                    }
                    .background(scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = dismissOnClickOutside && !dismissing,
                        onClick = { requestDismiss(fromScrim = true) },
                    ),
            )

            // Anchored floating container positioned directly below status bar.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = with(density) { cardTopPx.toDp() },
                        start = NuphosFloatingDialogDefaults.HorizontalMargin,
                        end = NuphosFloatingDialogDefaults.HorizontalMargin,
                        bottom = with(density) { navBarBottomPx.toDp() } + NuphosFloatingDialogDefaults.BottomMargin,
                    )
                    .imePadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                // Untransformed layout anchor box measuring the card's exact dialog bounds.
                Box(
                    modifier = Modifier
                        .widthIn(max = maxWidth)
                        .fillMaxWidth()
                        .then(if (heightFraction != null) Modifier.fillMaxHeight(heightFraction) else Modifier)
                        .onGloballyPositioned { coords ->
                            cardBoundsInDialog = Rect(coords.positionInRoot(), coords.size.toSize())
                        },
                ) {
                    // Layer 1: Spring-blooming M3E floating card surface anchored at the clicked button pivot.
                    Column(
                        modifier = modifier
                            .fillMaxWidth()
                            .then(if (heightFraction != null) Modifier.fillMaxHeight() else Modifier)
                            .then(if (enableSwipeToDismiss) Modifier.nestedScroll(swipeConnection) else Modifier)
                            .graphicsLayer {
                                val sp = spatialProgress.value
                                val ep = effectsProgress.value.coerceIn(0f, 1f)
                                val scale = NuphosFloatingDialogDefaults.uniformScale(
                                    progress = sp,
                                    dismissing = dismissing,
                                    dragFraction = dragFraction,
                                )
                                val startTranslateY = if (dismissing) exitTranslationYPx else enterTranslationYPx
                                scaleX = scale
                                scaleY = scale
                                translationY = lerp(startTranslateY, 0f, sp) + dragOffsetY.value * 0.65f
                                alpha = ep
                                transformOrigin = cardPivot
                            }
                            .nuphosMenuShadow(
                                fillColor = cardColor,
                                rimColor = rimColor,
                                isDark = isDark,
                                cornerRadius = cornerRadius,
                            )
                            .clip(shape)
                            .background(cardColor, shape)
                            // animateContentSize clips its children. Keep the shadow outside that clip.
                            .then(if (heightFraction == null) Modifier.animateContentSize(motion.defaultSpatialSpec()) else Modifier)
                            // Empty parts of the card must not pass taps through to the dismiss scrim.
                            .pointerInput(Unit) {},
                    ) {
                        CompositionLocalProvider(LocalFloatingSheetHost provides sheetHost) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = heightFraction != null)
                                    // Remember where the card was pressed so a sheet opened from a row or button grows out of it.
                                    .pointerInput(Unit) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                                if (event.type == androidx.compose.ui.input.pointer.PointerEventType.Press) {
                                                    event.changes.firstOrNull()?.let { sheetHost.recordTap(it.position) }
                                                }
                                            }
                                        }
                                    },
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    if (showHeader) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(headerHeightDp),
                                        ) {
                                            dialogScope.headerContent()
                                        }
                                    }

                                    // Main dialog body revealed cleanly together with the card surface.
                                    Column(
                                        modifier = Modifier
                                            .weight(1f, fill = heightFraction != null)
                                            .fillMaxWidth(),
                                    ) {
                                        content(dialogScope)
                                    }
                                }

                                FloatingSheetLayerStack(
                                    host = sheetHost,
                                    cardColor = cardColor,
                                    parentOriginOnScreen = dialogOriginOnScreen + cardBoundsInDialog.topLeft,
                                )
                            }
                        }
                    }

                    // Layer 2: Unscaled morphing close button gliding smoothly into the strictly
                    // concentric `(width - cornerRadius, cornerRadius)` resting slot without overshoot.
                    if (showCloseButton && cardBoundsInDialog.width > 0f) {
                        val sp = spatialProgress.value.coerceIn(0f, 1f)
                        val ep = effectsProgress.value.coerceIn(0f, 1f)
                        val startTranslateY = if (dismissing) exitTranslationYPx else enterTranslationYPx
                        val liveCenterX = lerp(anchorCloseCenter.x, restingCloseCenter.x, sp)
                        val liveCenterY = lerp(anchorCloseCenter.y, restingCloseCenter.y, sp) +
                            lerp(startTranslateY * 0.35f, 0f, sp) + dragOffsetY.value * 0.65f
                        NuphosMorphingCloseButton(
                            progress = ep,
                            onClick = { requestDismiss() },
                            contentDescription = closeContentDescription,
                            sourceIcon = sourceIcon,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (liveCenterX - touchTargetPx / 2f).roundToInt(),
                                        y = (liveCenterY - touchTargetPx / 2f).roundToInt(),
                                    )
                                }
                                .graphicsLayer { alpha = ep }
                                .then(if (closeTestTag != null) Modifier.testTag(closeTestTag) else Modifier),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Circular borderless M3E tonal button anchored to the clicked top-bar trigger:
 * smoothly rotates and cross-scales [sourceIcon] into `×` as [progress] moves from `0f` to `1f`,
 * and reverses back into [sourceIcon] on dismiss.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosMorphingCloseButton(
    progress: Float,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    sourceIcon: (@Composable (tint: Color) -> Unit)? = null,
) {
    val p = progress.coerceIn(0f, 1f)
    val tint = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier.size(NuphosIconButtonDefaults.TouchTarget),
        contentAlignment = Alignment.Center,
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier
                .size(NuphosIconButtonDefaults.Size)
                .semantics { this.contentDescription = contentDescription },
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = NuphosIconButtonDefaults.containerColor(),
                contentColor = tint,
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (sourceIcon != null) {
                    val sourceAlpha = (1f - (p / 0.50f)).coerceIn(0f, 1f)
                    if (sourceAlpha > 0.005f) {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                alpha = sourceAlpha
                                rotationZ = lerp(0f, 45f, (p / 0.55f).coerceIn(0f, 1f))
                                val s = lerp(1f, 0.78f, (p / 0.55f).coerceIn(0f, 1f))
                                scaleX = s
                                scaleY = s
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            sourceIcon(tint)
                        }
                    }
                }
                val closeT = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                val closeAlpha = if (sourceIcon == null) 1f else closeT
                if (closeAlpha > 0.005f) {
                    Box(
                        modifier = Modifier
                            .size(NuphosIconButtonDefaults.IconSize)
                            .graphicsLayer {
                                alpha = closeAlpha
                                rotationZ = if (sourceIcon == null) 0f else lerp(-45f, 0f, closeT)
                                val s = if (sourceIcon == null) 1f else lerp(0.78f, 1f, closeT)
                                scaleX = s
                                scaleY = s
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painterResource(R.drawable.dock_lucide_x),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(tint),
                        )
                    }
                }
            }
        }
    }
}

/** Reserve both corner slots so a long title cannot overlap the floating close or back button. */
@Composable
internal fun NuphosFloatingHeader(
    title: String,
    titleModifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String = stringResource(R.string.chat_back),
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (onBack != null) {
            NuphosBackButton(
                onClick = onBack,
                contentDescription = backDescription,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = NuphosFloatingDialogDefaults.HeaderActionStartPadding),
            )
        }
        Text(
            title,
            modifier = titleModifier.padding(horizontal = NuphosFloatingDialogDefaults.DefaultHeaderHeight).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


/**
 * Renders the sheets opened from inside [host] as anchored floating windows over the parent host:
 * each blooms cleanly with strict uniform scale (`scaleX == scaleY`) from the triggering press,
 * wraps its content up to most of the host height without Frame-1 teleporting, and plays its full
 * exit transition before notifying the caller and dropping the layer.
 */
@Composable
internal fun FloatingSheetLayerStack(
    host: FloatingSheetHost,
    cardColor: Color,
    parentOriginOnScreen: Offset = Offset.Zero,
) {
    BackHandler(enabled = host.top != null) {
        host.top?.let { layer -> if (layer.dismissOnBackPress) layer.requestDismiss() }
    }
    Box(Modifier.fillMaxSize()) {
        host.layers.forEach { layer ->
            key(layer.id) {
                FloatingSheetLayerWindow(host, layer, cardColor, parentOriginOnScreen)
            }
        }
    }
}

@Composable
private fun FloatingSheetLayerWindow(
    host: FloatingSheetHost,
    layer: FloatingSheetLayer,
    cardColor: Color,
    parentOriginOnScreen: Offset,
) {
    val density = LocalDensity.current
    val isDark = LocalDarkTheme.current
    val progress = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    var measured by remember { mutableStateOf(false) }
    var hostOriginOnScreen by remember { mutableStateOf(parentOriginOnScreen) }
    var lockedPivot by remember { mutableStateOf(TransformOrigin(0.5f, 0.5f)) }
    var lockedDirectionSign by remember { mutableStateOf(1f) }
    val layerColor = layer.containerColor ?: cardColor
    val cornerRadius = layer.cornerRadius
    // Capture any recent popup tap (e.g. from NuphosPopover) so the layer blooms from that row.
    val popupTapSample = remember { TapAnchor.recentSample() }

    LaunchedEffect(measured, layer.visible) {
        if (!measured) return@LaunchedEffect
        if (layer.visible) {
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
        } else {
            val exitMotion = tween<Float>(
                durationMillis = NuphosFloatingSheetDefaults.ExitDurationMs,
                easing = FastOutLinearInEasing,
            )
            val exitFade = tween<Float>(
                durationMillis = NuphosFloatingSheetDefaults.ExitFadeDurationMs,
                easing = FastOutLinearInEasing,
            )
            val jobs = listOf(
                launch { progress.animateTo(0f, exitMotion) },
                launch { alpha.animateTo(0f, exitFade) },
            )
            jobs.forEach { it.join() }
            val notifyDismiss = layer.dismissRequested
            host.drop(layer)
            if (notifyDismiss) layer.onDismissRequest()
        }
    }

    // Scrim inside the host: the parent floating dialog/sheet stays visible; outside tap dismisses this layer.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha.value.coerceIn(0f, 1f) }
            .background(Color.Black.copy(alpha = if (isDark) 0.40f else 0.22f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = layer.visible && layer.dismissOnClickOutside,
                onClick = { layer.requestDismiss() },
            ),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { hostOriginOnScreen = it.positionOnScreen() },
    ) {
        val marginPx = with(density) { NuphosFloatingSheetDefaults.HorizontalMargin.roundToPx() }
        val maxWidthPx = with(density) { NuphosFloatingSheetDefaults.MaxWidth.roundToPx() }
        val enterTranslateYPx = with(density) { NuphosFloatingSheetDefaults.EnterTranslationY.toPx() }
        val exitTranslateYPx = with(density) { NuphosFloatingSheetDefaults.ExitTranslationY.toPx() }
        val shape = RoundedCornerShape(cornerRadius)
        val rimColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.35f)
        val anchorInHost = when {
            popupTapSample != null && popupTapSample.atMs >= layer.anchorAtMs && hostOriginOnScreen != Offset.Zero ->
                Offset(popupTapSample.position.x - hostOriginOnScreen.x, popupTapSample.position.y - hostOriginOnScreen.y)
            layer.anchor != null -> layer.anchor
            else -> null
        }

        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                // Outer Box owns shadow + rounded clip so inner animateContentSize (which applies
                // rectangular clipToBounds) can never flatten the 28dp card corners during resize frames.
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            if (!measured) {
                                this.alpha = 0f
                                return@graphicsLayer
                            }
                            val sp = progress.value
                            val dismissing = !layer.visible
                            val scale = NuphosFloatingSheetDefaults.uniformScale(sp, dismissing)
                            val shiftPx = if (dismissing) exitTranslateYPx else enterTranslateYPx
                            scaleX = scale
                            scaleY = scale
                            translationY = lerp(lockedDirectionSign * shiftPx, 0f, sp.coerceIn(0f, 1.02f))
                            this.alpha = alpha.value.coerceIn(0f, 1f)
                            transformOrigin = lockedPivot
                        }
                        .nuphosMenuShadow(
                            fillColor = layerColor,
                            rimColor = rimColor,
                            isDark = isDark,
                            cornerRadius = cornerRadius,
                        )
                        .clip(shape)
                        .background(layerColor, shape)
                        .pointerInput(Unit) {},
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (layer.heightFraction != null) Modifier.fillMaxHeight()
                                else Modifier.animateContentSize(
                                    NuphosMotion.settle(NuphosMotion.RESIZE, IntSize.VisibilityThreshold),
                                )
                            ),
                    ) {
                        layer.content?.invoke(this, layer.dismiss)
                    }
                }
            },
        ) { measurables, outerConstraints ->
            val cardWidthPx = minOf(maxWidthPx, (outerConstraints.maxWidth - 2 * marginPx).coerceAtLeast(1))
            val fraction = layer.heightFraction ?: NuphosFloatingSheetDefaults.MaxHeightFraction
            val maxCardHeightPx = ((outerConstraints.maxHeight - 2 * marginPx) * fraction)
                .roundToInt()
                .coerceAtLeast(1)
            val childConstraints = Constraints(
                minWidth = cardWidthPx.coerceAtMost(outerConstraints.maxWidth),
                maxWidth = cardWidthPx.coerceAtMost(outerConstraints.maxWidth),
                minHeight = if (layer.heightFraction != null) maxCardHeightPx.coerceAtMost(outerConstraints.maxHeight) else 0,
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
    }
}
