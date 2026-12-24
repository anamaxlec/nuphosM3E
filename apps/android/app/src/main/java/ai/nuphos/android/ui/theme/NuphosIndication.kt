package ai.nuphos.android.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.hypot
import kotlin.math.max
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Whether the pane hosting an indication is currently visible on screen.
 *
 * Passed as a stable [State] holder so toggling pane visibility (e.g. an unplaced phone list pane
 * behind an open detail route) clears in-flight press/ripple overlays without forcing subtree
 * recomposition.
 */
val LocalIndicationActive = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(true) }

/**
 * Pure-Compose Material 3 ripple indication.
 *
 * Unlike Android's platform `RippleDrawable` (which defers its API 33+ exit animation until the
 * next `draw(canvas)` and therefore freezes a dark pressed overlay when a pane is unplaced during
 * navigation and plays it back on return), this node drives every ripple and state layer on
 * Compose's frame clock and clears immediately whenever [LocalIndicationActive] becomes `false`.
 */
class NuphosRippleIndication(
    private val color: Color,
    private val bounded: Boolean = true,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        NuphosRippleNode(interactionSource, color, bounded)

    override fun equals(other: Any?): Boolean =
        other is NuphosRippleIndication && other.color == color && other.bounded == bounded

    override fun hashCode(): Int = 31 * color.hashCode() + bounded.hashCode()

    companion object {
        const val PressedAlpha = 0.10f
        const val HoveredAlpha = 0.08f
        const val FocusedAlpha = 0.08f
        const val DraggedAlpha = 0.16f
        const val FadeInMillis = 75
        const val RadiusMillis = 225
        const val FadeOutMillis = 150
    }
}

private class RippleInstance(val origin: Offset) {
    val alpha = Animatable(0f)
    val motion = Animatable(0f)
    var enterAlphaJob: Job? = null
    var enterMotionJob: Job? = null
    var exitJob: Job? = null

    fun cancelAll() {
        enterAlphaJob?.cancel()
        enterMotionJob?.cancel()
        exitJob?.cancel()
    }
}

/** Observe both the provided holder and its value without a flow collector per clickable. */
private abstract class PaneIndicationNode : Modifier.Node(), DrawModifierNode,
    CompositionLocalConsumerModifierNode, ObserverModifierNode {
    protected var paneActive = true
        private set

    override fun onObservedReadsChanged() {
        observeReads { paneActive = currentValueOf(LocalIndicationActive).value }
        if (!paneActive) resetFeedback()
        invalidateDraw()
    }

    protected abstract fun resetFeedback()
}

private class NuphosRippleNode(
    private val source: InteractionSource,
    private val color: Color,
    private val bounded: Boolean,
) : PaneIndicationNode() {
    private val ripples = LinkedHashMap<PressInteraction.Press, RippleInstance>()
    private val hoverInteractions = mutableListOf<HoverInteraction.Enter>()
    private val focusInteractions = mutableListOf<FocusInteraction.Focus>()
    private val dragInteractions = mutableListOf<DragInteraction.Start>()
    private val stateAlpha = Animatable(0f)
    private var stateJob: Job? = null

    override fun resetFeedback() {
        clearAllSync()
        if (stateAlpha.value != 0f) coroutineScope.launch { stateAlpha.snapTo(0f) }
    }

    override fun onAttach() {
        onObservedReadsChanged()
        if (paneActive) resetFeedback()
        coroutineScope.launch {
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        if (!paneActive) return@collect
                        startRipple(interaction)
                    }
                    is PressInteraction.Release -> finishRipple(interaction.press, waitForFadeIn = true)
                    is PressInteraction.Cancel -> finishRipple(interaction.press, waitForFadeIn = false)
                    is HoverInteraction.Enter -> {
                        if (!paneActive) return@collect
                        hoverInteractions.add(interaction)
                        updateStateLayer()
                    }
                    is HoverInteraction.Exit -> {
                        hoverInteractions.remove(interaction.enter)
                        updateStateLayer()
                    }
                    is FocusInteraction.Focus -> {
                        if (!paneActive) return@collect
                        focusInteractions.add(interaction)
                        updateStateLayer()
                    }
                    is FocusInteraction.Unfocus -> {
                        focusInteractions.remove(interaction.focus)
                        updateStateLayer()
                    }
                    is DragInteraction.Start -> {
                        if (!paneActive) return@collect
                        dragInteractions.add(interaction)
                        updateStateLayer()
                    }
                    is DragInteraction.Stop -> {
                        dragInteractions.remove(interaction.start)
                        updateStateLayer()
                    }
                    is DragInteraction.Cancel -> {
                        dragInteractions.remove(interaction.start)
                        updateStateLayer()
                    }
                }
            }
        }
    }

    override fun onDetach() {
        clearAllSync()
    }

    private fun clearAllSync() {
        ripples.values.forEach { it.cancelAll() }
        ripples.clear()
        hoverInteractions.clear()
        focusInteractions.clear()
        dragInteractions.clear()
        stateJob?.cancel()
        stateJob = null
    }

    private fun startRipple(press: PressInteraction.Press) {
        val instance = RippleInstance(origin = press.pressPosition)
        ripples[press] = instance
        instance.enterAlphaJob = coroutineScope.launch {
            instance.alpha.animateTo(
                targetValue = NuphosRippleIndication.PressedAlpha,
                animationSpec = tween(NuphosRippleIndication.FadeInMillis, easing = LinearEasing),
            ) { invalidateDraw() }
        }
        instance.enterMotionJob = coroutineScope.launch {
            instance.motion.animateTo(
                targetValue = 1f,
                animationSpec = tween(NuphosRippleIndication.RadiusMillis, easing = FastOutSlowInEasing),
            ) { invalidateDraw() }
        }
        invalidateDraw()
    }

    private fun finishRipple(press: PressInteraction.Press, waitForFadeIn: Boolean) {
        val instance = ripples[press] ?: return
        if (instance.exitJob != null) return
        instance.exitJob = coroutineScope.launch {
            try {
                if (waitForFadeIn && paneActive) {
                    instance.enterAlphaJob?.join()
                } else {
                    instance.enterAlphaJob?.cancel()
                }
                if (paneActive) {
                    instance.alpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(NuphosRippleIndication.FadeOutMillis, easing = LinearEasing),
                    ) { invalidateDraw() }
                } else {
                    instance.alpha.snapTo(0f)
                }
            } finally {
                instance.enterMotionJob?.cancel()
                ripples.remove(press)
                invalidateDraw()
            }
        }
    }

    private fun updateStateLayer() {
        val target = when {
            !paneActive -> 0f
            dragInteractions.isNotEmpty() -> NuphosRippleIndication.DraggedAlpha
            hoverInteractions.isNotEmpty() -> NuphosRippleIndication.HoveredAlpha
            focusInteractions.isNotEmpty() -> NuphosRippleIndication.FocusedAlpha
            else -> 0f
        }
        stateJob?.cancel()
        stateJob = coroutineScope.launch {
            val duration = if (target > 0f) NuphosRippleIndication.FadeInMillis else NuphosRippleIndication.FadeOutMillis
            stateAlpha.animateTo(target, tween(duration, easing = LinearEasing)) { invalidateDraw() }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (!paneActive) return
        val overlayAlpha = stateAlpha.value
        val hasRipples = ripples.isNotEmpty()
        if (overlayAlpha <= 0f && !hasRipples) return
        val drawOverlay: DrawScope.() -> Unit = {
            if (overlayAlpha > 0f) {
                drawRect(color.copy(alpha = overlayAlpha))
            }
            if (hasRipples) {
                val startRadius = max(size.width, size.height) * 0.3f
                val targetRadius = hypot(size.width / 2f, size.height / 2f) + 10.dp.toPx()
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                ripples.values.forEach { instance ->
                    val a = instance.alpha.value
                    if (a > 0f) {
                        val progress = instance.motion.value
                        val r = lerp(startRadius, targetRadius, progress)
                        val cx = lerp(instance.origin.x, centerX, progress)
                        val cy = lerp(instance.origin.y, centerY, progress)
                        drawCircle(color = color.copy(alpha = a), radius = r, center = Offset(cx, cy))
                    }
                }
            }
        }
        if (bounded) clipRect { drawOverlay() } else drawOverlay()
    }
}

/**
 * The press feedback [NuphosTheme] gives every `clickable` that doesn't pick its own: the row
 * darkens a little while it is held, as an iOS list row highlights, instead of Material's ripple.
 * [color] is the ink laid over it, at [PressedAlpha] when fully pressed.
 */
class NuphosPressIndication(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource, color)

    override fun equals(other: Any?): Boolean = other is NuphosPressIndication && other.color == color

    override fun hashCode(): Int = color.hashCode()

    companion object {
        /** How strong the highlight is while held. */
        const val PressedAlpha = 0.08f
        /** How long the highlight takes to fade out once released; it shows at once when pressed. */
        const val FadeOutMillis = 150
    }
}

private class PressNode(
    private val source: InteractionSource,
    private val color: Color,
) : PaneIndicationNode() {
    private val alpha = Animatable(0f)
    private var pressed = 0
    private var animJob: Job? = null

    override fun resetFeedback() {
        pressed = 0
        animJob?.cancel()
        if (alpha.value != 0f) coroutineScope.launch { alpha.snapTo(0f) }
    }

    override fun onAttach() {
        onObservedReadsChanged()
        if (paneActive) resetFeedback()
        coroutineScope.launch {
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> if (paneActive) pressed++
                    is PressInteraction.Release, is PressInteraction.Cancel -> pressed = (pressed - 1).coerceAtLeast(0)
                    else -> return@collect
                }
                animJob?.cancel()
                animJob = launch {
                    if (pressed > 0 && paneActive) {
                        alpha.snapTo(NuphosPressIndication.PressedAlpha)
                        invalidateDraw()
                    } else {
                        alpha.animateTo(0f, tween(NuphosPressIndication.FadeOutMillis)) { invalidateDraw() }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (paneActive && alpha.value > 0f) drawRect(color.copy(alpha = alpha.value))
    }
}
