package ai.nuphos.android.ui.components

import ai.nuphos.android.R
import ai.nuphos.android.ui.theme.LocalDarkTheme
import ai.nuphos.android.ui.theme.NuphosTheme
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.launch

/**
 * Per-variant geometry for [NuphosMenu] (Material 3 Expressive grouped menu container).
 */
@Immutable
data class NuphosMenuConfig(
    val containerRadius: Dp = NuphosMenuDefaults.ContainerRadius,
    val containerPadding: Dp = NuphosMenuDefaults.ContainerPadding,
    val itemRadius: Dp = NuphosMenuDefaults.ItemRadius,
    val rowHeight: Dp = NuphosMenuDefaults.RowMinHeight,
    val rowGap: Dp = NuphosMenuDefaults.RowGap,
    val horizontalPadding: Dp = NuphosMenuDefaults.RowHorizontalPadding,
    val minWidth: Dp = NuphosMenuDefaults.MinWidth,
    val shadowElevation: Dp = NuphosMenuDefaults.ShadowElevation,
    val maxWidth: Dp = NuphosMenuDefaults.MaxWidth,
)

val LocalNuphosMenuConfig = compositionLocalOf { NuphosMenuConfig() }

/**
 * Pure Material 3 Expressive Menu defaults:
 * - Tonal rounded menu container (`20.dp` corner radius, `6.dp` inner padding, `surfaceContainer`
 *   in light mode and `surfaceContainerHigh` in dark mode for unmistakable elevation separation).
 * - Unclipped dual-layer ambient + key shadow rendered with `24.dp` outer breathing inset on
 *   every side of the [Popup], outside the inner `verticalScroll` so shadows are never clipped.
 * - Rows: `48.dp` min height, `14.dp` inner item corners (`CircleShape` highlight feel when
 *   selected with `tertiaryContainer`), `20.dp` aligned icons, native M3 ripple + press spring.
 */
object NuphosMenuDefaults {
    val RowMinHeight: Dp = 48.dp
    val ContainerRadius: Dp = 20.dp
    val ContainerPadding: Dp = 6.dp
    val ItemRadius: Dp = 14.dp
    val RowGap: Dp = 2.dp
    val RowHorizontalPadding: Dp = 14.dp
    val RowVerticalPadding: Dp = 10.dp
    val IconSpacing: Dp = 12.dp
    val MinWidth: Dp = 200.dp
    val MaxWidth: Dp = 280.dp
    /** The side of a row's icon. */
    val IconSize: Dp = 20.dp
    val ShadowElevation: Dp = 12.dp
    /** Ambient shadow alpha in light mode (drawn directly via native shadow layer, not RenderNode-attenuated). */
    const val AmbientShadowAlpha = 0.13f
    /** Key/contact shadow alpha in light mode for crisp visual separation. */
    const val KeyShadowAlpha = 0.18f
    /** Ambient shadow alpha in dark mode. */
    const val DarkAmbientShadowAlpha = 0.44f
    /** Key/contact shadow alpha in dark mode. */
    const val DarkKeyShadowAlpha = 0.56f
    /** Generous breathing margin kept around the menu inside the Popup so dual-layer shadows never clip. */
    val ShadowInset: Dp = 24.dp
    /** Air between the anchor control and the menu surface. */
    val AnchorGap: Dp = 6.dp
    /** Minimum margin between the visible menu and the screen edge. */
    val ScreenMargin: Dp = 16.dp
    /** Opacity of a disabled row. */
    const val DisabledAlpha = 0.38f
    /** Expressive spring scale origin value on enter. */
    const val InitialScale = 0.88f
    /** Uniform exit scale target (never squashed). */
    const val ExitTargetScale = 0.92f
    /** Restrained damping so menus bloom smoothly without jelly wobble. */
    const val EnterDampingRatio = 0.88f
    const val EnterStiffness = 700f
    const val EnterFadeDurationMs = 110
    const val ExitDurationMs = 85
    const val ExitFadeDurationMs = 70
    val EnterTranslationY: Dp = 6.dp
    val ExitTranslationY: Dp = 4.dp

    /** Strict uniform scale (`scaleX == scaleY`) for menu enter/exit transitions. */
    fun uniformScale(progress: Float, exiting: Boolean): Float {
        val base = if (exiting) ExitTargetScale else InitialScale
        return lerp(base, 1f, progress.coerceIn(0f, 1.02f))
    }

    /** Computes the [TransformOrigin] anchored to [anchor] from the menu's visible position. */
    fun computeTransformOrigin(
        anchor: IntRect,
        visibleLeft: Int,
        visibleTop: Int,
        menuWidth: Int,
        menuHeight: Int,
    ): TransformOrigin {
        val w = menuWidth.coerceAtLeast(1)
        val h = menuHeight.coerceAtLeast(1)
        val anchorCenterX = anchor.left + anchor.width / 2f
        val pivotX = ((anchorCenterX - visibleLeft) / w).coerceIn(0.06f, 0.94f)
        val pivotY = when {
            visibleTop >= anchor.bottom -> 0f
            visibleTop + h <= anchor.top -> 1f
            else -> (((anchor.top + anchor.bottom) / 2f - visibleTop) / h).coerceIn(0.06f, 0.94f)
        }
        return TransformOrigin(pivotX, pivotY)
    }

    /** Profile for message long-press M3E menu. */
    val MessageLongPress = NuphosMenuConfig(
        containerRadius = 20.dp,
        containerPadding = 6.dp,
        itemRadius = 14.dp,
        rowHeight = 48.dp,
        rowGap = 2.dp,
        horizontalPadding = 14.dp,
        minWidth = 184.dp,
        shadowElevation = 12.dp,
    )

    /** Profile for Bot long-press preview menu. */
    val BotPreviewCard = NuphosMenuConfig(
        containerRadius = 20.dp,
        containerPadding = 6.dp,
        itemRadius = 14.dp,
        rowHeight = 48.dp,
        rowGap = 2.dp,
        horizontalPadding = 14.dp,
        minWidth = 240.dp,
        shadowElevation = 12.dp,
    )

    /**
     * Whether a menu's popup window takes focus: [requested] when given, otherwise only when the keyboard was
     * hidden as it opened. A focusable popup window takes the IME away from the text field under it.
     */
    fun popupFocusable(requested: Boolean?, imeVisibleAtOpen: Boolean): Boolean = requested ?: !imeVisibleAtOpen

    /** Tonal surface color of an M3E menu container with clear separation from both light & dark canvas. */
    @Composable
    fun containerColor(): Color =
        if (LocalDarkTheme.current) MaterialTheme.colorScheme.surfaceContainerHigh
        else MaterialTheme.colorScheme.surfaceContainer

    /** Subtle tonal rim defining the silhouette against matching-luminance surfaces. */
    @Composable
    fun rimColor(): Color =
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (LocalDarkTheme.current) 0.55f else 0.38f)

    /**
     * Where the popup window goes so the menu hangs from [anchor]: below it, starting at its start
     * edge, and flipped to its end edge or above it when that is what keeps the menu on screen.
     * The window is [inset] larger than the menu on every side (for the unclipped shadow), and the
     * visible menu keeps [margin] from the screen's edges and [gap] from the anchor. All values are pixels.
     */
    fun position(
        anchor: IntRect,
        window: IntSize,
        popup: IntSize,
        inset: Int,
        gap: Int,
        margin: Int,
        ltr: Boolean = true,
    ): IntOffset {
        val menuWidth = popup.width - 2 * inset
        val menuHeight = popup.height - 2 * inset
        val startAligned = if (ltr) anchor.left else anchor.right - menuWidth
        val endAligned = if (ltr) anchor.right - menuWidth else anchor.left
        val fitsAtStart = startAligned >= margin && startAligned + menuWidth <= window.width - margin
        var x = if (fitsAtStart) startAligned else endAligned
        x = x.coerceAtMost(window.width - margin - menuWidth).coerceAtLeast(margin)

        val below = anchor.bottom + gap
        val above = anchor.top - gap - menuHeight
        var y = when {
            below + menuHeight <= window.height - margin -> below
            above >= margin -> above
            else -> below
        }
        y = y.coerceAtMost(window.height - margin - menuHeight).coerceAtLeast(margin)
        return IntOffset(x - inset, y - inset)
    }

    /**
     * Available window height above an active IME without double-subtracting when [windowHeight]
     * already reflects the visible display frame excluding the keyboard.
     */
    fun effectiveWindowHeight(windowHeight: Int, rootHeight: Int, imeBottom: Int): Int {
        if (imeBottom <= 0 || rootHeight <= 0) return windowHeight.coerceAtLeast(1)
        return minOf(windowHeight, (rootHeight - imeBottom).coerceAtLeast(1)).coerceAtLeast(1)
    }
}

/**
 * Unclipped dual-layer M3E floating elevation shadow (wide soft ambient halo + crisp key/contact shadow)
 * plus a subtle tonal rim, drawn outside any inner scrolling container so shadows never clip or wash out.
 * Callers must provide at least `24.dp` outer padding inside their [Popup] window.
 */
internal fun Modifier.nuphosMenuShadow(
    fillColor: Color,
    rimColor: Color,
    isDark: Boolean,
    cornerRadius: Dp = NuphosMenuDefaults.ContainerRadius,
    pill: Boolean = false,
): Modifier = drawBehind {
    if (size.width <= 0f || size.height <= 0f) return@drawBehind
    val r = if (pill) minOf(size.width, size.height) / 2f else cornerRadius.toPx()
    val rect = RectF(0f, 0f, size.width, size.height)
    val ambientAlpha = if (isDark) NuphosMenuDefaults.DarkAmbientShadowAlpha else NuphosMenuDefaults.AmbientShadowAlpha
    val keyAlpha = if (isDark) NuphosMenuDefaults.DarkKeyShadowAlpha else NuphosMenuDefaults.KeyShadowAlpha
    val ambientRadiusPx = 18.dp.toPx()
    val ambientDyPx = 6.dp.toPx()
    val keyRadiusPx = 6.dp.toPx()
    val keyDyPx = 2.5.dp.toPx()
    val rimWidthPx = 0.75.dp.toPx()

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        // Layer 1: Wide ambient lift shadow
        val ambientPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = fillColor.toArgb()
            setShadowLayer(ambientRadiusPx, 0f, ambientDyPx, Color.Black.copy(alpha = ambientAlpha).toArgb())
        }
        native.drawRoundRect(rect, r, r, ambientPaint)

        // Layer 2: Crisp contact/key shadow + clean solid fill
        val keyPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = fillColor.toArgb()
            setShadowLayer(keyRadiusPx, 0f, keyDyPx, Color.Black.copy(alpha = keyAlpha).toArgb())
        }
        native.drawRoundRect(rect, r, r, keyPaint)

        // Layer 3: Subtle tonal rim so the menu silhouette reads sharply on every surface
        if (rimColor.alpha > 0f) {
            val rimInset = rimWidthPx / 2f
            val rimRect = RectF(rimInset, rimInset, size.width - rimInset, size.height - rimInset)
            val rimPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeWidth = rimWidthPx
                color = rimColor.toArgb()
            }
            native.drawRoundRect(rimRect, (r - rimInset).coerceAtLeast(0f), (r - rimInset).coerceAtLeast(0f), rimPaint)
        }
    }
}

/**
 * Pure Material 3 Expressive drop-down menu holding [NuphosMenuItem]s and [NuphosMenuDivider]s.
 * Put it in the same `Box` as the control that opens it; it hangs from that control and flips to
 * stay on screen, with unclipped dual-layer elevation shadow and expressive spring expansion.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun NuphosMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    config: NuphosMenuConfig = NuphosMenuConfig(),
    /**
     * Whether the popup window takes focus. `false` for menus anchored to an active text composer, so opening
     * the menu never steals focus or dismisses the IME; `null` (the default) decides when the menu opens:
     * a menu opened while the keyboard is up never takes focus ([NuphosMenuDefaults.popupFocusable]).
     */
    focusable: Boolean? = null,
    /**
     * When true, closing the menu unmounts immediately without waiting for the fade-out, used when
     * a menu row hands off directly to a floating sheet so the popup window never ghosts over it.
     */
    instantExit: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var mounted by remember { mutableStateOf(false) }
    var positioned by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }
    val parentHost = LocalNestedMenuHost.current
    DisposableEffect(parentHost, expanded) {
        if (parentHost != null && expanded) {
            parentHost.openChildren++
            onDispose {
                parentHost.openChildren = (parentHost.openChildren - 1).coerceAtLeast(0)
                parentHost.lastChildClosedAt = android.os.SystemClock.uptimeMillis()
            }
        } else {
            onDispose {}
        }
    }
    val imeVisible = WindowInsets.isImeVisible
    // Decided once as the menu opens, so the keyboard closing under an open menu never makes it grab focus.
    val opening = remember { NuphosMenuOpening() }
    if (expanded && !mounted) {
        opening.imeVisible = imeVisible
        mounted = true
    }
    if (!expanded && instantExit && mounted) {
        mounted = false
        positioned = false
        exiting = false
        return
    }
    if (!mounted) return
    val childHost = remember { NestedMenuHost() }
    val popupFocusable = NuphosMenuDefaults.popupFocusable(focusable, opening.imeVisible)

    // Non-focusable popups do not receive key events, so handle Back directly when the IME is not active.
    BackHandler(enabled = expanded && !popupFocusable, onBack = onDismissRequest)

    val density = LocalDensity.current
    val view = LocalView.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val latestImeBottomPx by rememberUpdatedState(imeBottomPx)
    val latestExpanded by rememberUpdatedState(expanded)
    var transformOrigin by remember { mutableStateOf(TransformOrigin(0.5f, 0f)) }
    val progress = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val enterTranslationYPx = with(density) { NuphosMenuDefaults.EnterTranslationY.toPx() }
    val exitTranslationYPx = with(density) { NuphosMenuDefaults.ExitTranslationY.toPx() }

    LaunchedEffect(mounted, positioned, expanded) {
        if (!mounted || !positioned) return@LaunchedEffect
        if (expanded) {
            exiting = false
            launch {
                progress.animateTo(
                    1f,
                    spring(
                        dampingRatio = NuphosMenuDefaults.EnterDampingRatio,
                        stiffness = NuphosMenuDefaults.EnterStiffness,
                    ),
                )
            }
            launch {
                alpha.animateTo(
                    1f,
                    tween(NuphosMenuDefaults.EnterFadeDurationMs, easing = FastOutSlowInEasing),
                )
            }
        } else {
            if (instantExit) {
                progress.snapTo(0f)
                alpha.snapTo(0f)
                positioned = false
                exiting = false
                mounted = false
                return@LaunchedEffect
            }
            exiting = true
            val scaleJob = launch {
                progress.animateTo(
                    0f,
                    tween(NuphosMenuDefaults.ExitDurationMs, easing = FastOutLinearInEasing),
                )
            }
            val fadeJob = launch {
                alpha.animateTo(
                    0f,
                    tween(NuphosMenuDefaults.ExitFadeDurationMs, easing = FastOutLinearInEasing),
                )
            }
            scaleJob.join()
            fadeJob.join()
            if (!latestExpanded) {
                positioned = false
                exiting = false
                mounted = false
            }
        }
    }

    val position = remember(density, view) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val inset = with(density) { NuphosMenuDefaults.ShadowInset.roundToPx() }
                val effectiveHeight = NuphosMenuDefaults.effectiveWindowHeight(
                    windowHeight = windowSize.height,
                    rootHeight = view.rootView.height,
                    imeBottom = latestImeBottomPx,
                )
                val offset = NuphosMenuDefaults.position(
                    anchor = anchorBounds,
                    window = IntSize(windowSize.width, effectiveHeight),
                    popup = popupContentSize,
                    inset = inset,
                    gap = with(density) { NuphosMenuDefaults.AnchorGap.roundToPx() },
                    margin = with(density) { NuphosMenuDefaults.ScreenMargin.roundToPx() },
                    ltr = layoutDirection == LayoutDirection.Ltr,
                )
                if (latestExpanded || !positioned) {
                    val menuWidth = (popupContentSize.width - 2 * inset).coerceAtLeast(1)
                    val menuHeight = (popupContentSize.height - 2 * inset).coerceAtLeast(1)
                    transformOrigin = NuphosMenuDefaults.computeTransformOrigin(
                        anchor = anchorBounds,
                        visibleLeft = offset.x + inset,
                        visibleTop = offset.y + inset,
                        menuWidth = menuWidth,
                        menuHeight = menuHeight,
                    )
                }
                positioned = true
                return offset
            }
        }
    }
    Popup(
        popupPositionProvider = position,
        onDismissRequest = {
            if (!childHost.shouldIgnoreOutsideDismiss(android.os.SystemClock.uptimeMillis())) {
                onDismissRequest()
            }
        },
        properties = PopupProperties(
            focusable = popupFocusable,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            clippingEnabled = false,
        ),
    ) {
        CompositionLocalProvider(
            LocalNuphosMenuConfig provides config,
            LocalNestedMenuHost provides childHost,
        ) {
            Box(
                modifier
                    .padding(NuphosMenuDefaults.ShadowInset)
                    .graphicsLayer {
                        if (!positioned) {
                            this.alpha = 0f
                            return@graphicsLayer
                        }
                        val sp = progress.value
                        val scale = NuphosMenuDefaults.uniformScale(sp, exiting)
                        val shiftPx = if (exiting) exitTranslationYPx else enterTranslationYPx
                        val directionSign = if (transformOrigin.pivotFractionY >= 0.5f) 1f else -1f
                        scaleX = scale
                        scaleY = scale
                        translationY = lerp(directionSign * shiftPx, 0f, sp.coerceIn(0f, 1.02f))
                        this.alpha = alpha.value.coerceIn(0f, 1f)
                        this.transformOrigin = transformOrigin
                    }
                    .recordTapAnchorOnScreen(),
            ) {
                NuphosMenuSurface(content = content)
            }
        }
    }
}

/**
 * The M3E tonal menu card: unclipped dual-layer shadow drawn outside [verticalScroll] so shadows
 * never clip against the scroll viewport.
 */
@Composable
internal fun NuphosMenuSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val isDark = LocalDarkTheme.current
    val config = LocalNuphosMenuConfig.current
    val fill = NuphosMenuDefaults.containerColor()
    val rim = NuphosMenuDefaults.rimColor()
    val shape = RoundedCornerShape(config.containerRadius)
    Box(
        modifier = modifier
            .nuphosMenuShadow(
                fillColor = fill,
                rimColor = rim,
                isDark = isDark,
                cornerRadius = config.containerRadius,
            )
            .clip(shape)
            .background(fill, shape),
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = config.minWidth, max = config.maxWidth)
                .width(IntrinsicSize.Max)
                .verticalScroll(rememberScrollState())
                .padding(config.containerPadding),
            verticalArrangement = Arrangement.spacedBy(config.rowGap),
            content = content,
        )
    }
}

/**
 * One item inside a Material 3 Expressive [NuphosMenu]:
 * rounded inner highlight tile (`14.dp` corners), `48.dp` min height, `20.dp` aligned icons,
 * native M3 ripple + subtle spring press feedback.
 * A selected choice row highlights in `tertiaryContainer` + `onTertiaryContainer` with a trailing
 * checkmark; a [destructive] row tints in `MaterialTheme.colorScheme.error`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NuphosMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable (tint: Color) -> Unit)? = null,
    trailingIcon: (@Composable (tint: Color) -> Unit)? = null,
    supportingText: String? = null,
    selected: Boolean? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    detail: (@Composable () -> Unit)? = null,
) {
    val config = LocalNuphosMenuConfig.current
    val motion = MaterialTheme.motionScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "menu-item-scale",
    )
    val itemShape = RoundedCornerShape(config.itemRadius)
    val containerFill = when {
        selected == true && !destructive -> MaterialTheme.colorScheme.tertiaryContainer
        destructive && pressed && enabled -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val tint = when {
        destructive -> MaterialTheme.colorScheme.error
        selected == true -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val rippleColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = config.rowHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(itemShape)
            .background(containerFill, itemShape)
            .alpha(if (enabled) 1f else NuphosMenuDefaults.DisabledAlpha)
            .clickable(
                interactionSource = source,
                indication = ripple(bounded = true, color = rippleColor),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier)
            .padding(horizontal = config.horizontalPadding, vertical = NuphosMenuDefaults.RowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Box(Modifier.size(NuphosMenuDefaults.IconSize), contentAlignment = Alignment.Center) { leadingIcon(tint) }
            Spacer(Modifier.size(NuphosMenuDefaults.IconSpacing))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                fontWeight = if (selected == true) FontWeight.SemiBold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            detail?.invoke()
        }
        if (selected == true || trailingIcon != null) {
            Spacer(Modifier.size(NuphosMenuDefaults.IconSpacing))
            Box(Modifier.size(NuphosMenuDefaults.IconSize), contentAlignment = Alignment.Center) {
                if (selected == true) {
                    Image(
                        painterResource(R.drawable.team_lucide_check),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(tint),
                    )
                } else {
                    trailingIcon?.invoke(tint)
                }
            }
        }
    }
}

/** A crisp M3E tonal separator between groups inside a [NuphosMenu]. */
@Composable
fun NuphosMenuDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
    )
}

@Composable
private fun PreviewMenu() {
    Box(Modifier.padding(24.dp)) {
        NuphosMenuSurface {
            NuphosMenuItem("English", onClick = {}, selected = true)
            NuphosMenuItem("繁體中文", onClick = {})
            NuphosMenuItem("Open in chat", onClick = {}, leadingIcon = { tint ->
                Image(painterResource(R.drawable.chat_lucide_ellipsis), contentDescription = null, colorFilter = ColorFilter.tint(tint))
            })
            NuphosMenuDivider()
            NuphosMenuItem("Mark as unplanned", onClick = {}, destructive = true)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F4F2)
@Composable
private fun NuphosMenuPreview() {
    NuphosTheme(darkTheme = false) { PreviewMenu() }
}

@Preview(showBackground = true, backgroundColor = 0xFF141312)
@Composable
private fun NuphosMenuDarkPreview() {
    NuphosTheme(darkTheme = true) { PreviewMenu() }
}

/** Whether the keyboard was up as a [NuphosMenu] opened; written only while composing the opening frame. */
private class NuphosMenuOpening { var imeVisible = false }

/**
 * Tracks open nested [NuphosMenu] popups inside a parent menu so outside-touch events routed to the
 * parent popup while interacting with a non-focusable submenu do not dismiss the parent prematurely.
 */
internal class NestedMenuHost {
    var openChildren: Int = 0
    var lastChildClosedAt: Long = 0L

    fun shouldIgnoreOutsideDismiss(nowMs: Long): Boolean =
        openChildren > 0 || (lastChildClosedAt > 0L && (nowMs - lastChildClosedAt) < CHILD_DISMISS_GRACE_MS)

    companion object {
        const val CHILD_DISMISS_GRACE_MS = 120L
    }
}

private val LocalNestedMenuHost = compositionLocalOf<NestedMenuHost?> { null }
