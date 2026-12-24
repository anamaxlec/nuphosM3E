package ai.nuphos.android.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The numbers the shared components take from iOS (`DesignPrimaryButtonStyle` and the login fields). */
class NuphosComponentDefaultsTest {
    @Test
    fun buttonUsesM3ePillMetrics() {
        assertEquals(52.dp, NuphosButtonDefaults.MinHeight)
        assertEquals(0.97f, NuphosButtonDefaults.PressedScale)
        assertEquals(16.sp, NuphosButtonDefaults.TextStyle.fontSize)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Medium, NuphosButtonDefaults.TextStyle.fontWeight)
    }

    @Test
    fun buttonShrinksOnlyWhilePressedAndEnabled() {
        assertEquals(0.97f, NuphosButtonDefaults.scaleFor(pressed = true, enabled = true))
        assertEquals(1f, NuphosButtonDefaults.scaleFor(pressed = false, enabled = true))
        assertEquals(1f, NuphosButtonDefaults.scaleFor(pressed = true, enabled = false))
    }

    @Test
    fun iconButtonDimsOnlyWhilePressedAndEnabled() {
        assertEquals(44.dp, NuphosIconButtonDefaults.Size)
        assertEquals(48.dp, NuphosIconButtonDefaults.TouchTarget)
        assertEquals(16.dp, NuphosIconButtonDefaults.IconSize)
        assertEquals(0.4f, NuphosIconButtonDefaults.DisabledIconAlpha)
        assertEquals(0.5f, NuphosIconButtonDefaults.alphaFor(pressed = true, enabled = true))
        assertEquals(1f, NuphosIconButtonDefaults.alphaFor(pressed = false, enabled = true))
        assertEquals(1f, NuphosIconButtonDefaults.alphaFor(pressed = true, enabled = false))
    }

    @Test
    fun textFieldUsesM3eTonalMetrics() {
        assertEquals(54.dp, NuphosTextFieldDefaults.MinHeight)
        assertEquals(18.dp, NuphosTextFieldDefaults.HorizontalPadding)
        assertEquals(8.dp, NuphosTextFieldDefaults.LabelSpacing)
        assertEquals(17.sp, NuphosTextFieldDefaults.TextStyle.fontSize)
        assertEquals(15.sp, NuphosTextFieldDefaults.LabelStyle.fontSize)
    }

    @Test
    fun topBarKeepsItsCircleSixteenFromTheEdgeAndFitsAButton() {
        assertEquals(56.dp, NuphosTopBarDefaults.Height)
        assertEquals(14.dp, NuphosTopBarDefaults.HorizontalPadding)
    }

    @Test
    fun topBarTitleKeepsTheWiderSideAndAGapFreeOnBothEnds() {
        assertEquals(8.dp, NuphosTopBarDefaults.TitleGap)
        // One 48 button each side and an 8 gap: the title keeps 56 each side of a 360 bar.
        assertEquals(248, NuphosTopBarDefaults.titleMaxWidth(360, 48, 48, 8))
        // No back button, one action: still centred, so the same room.
        assertEquals(248, NuphosTopBarDefaults.titleMaxWidth(360, 0, 48, 8))
        // Two actions (96): the title shrinks to stay clear of them and stays centred.
        assertEquals(152, NuphosTopBarDefaults.titleMaxWidth(360, 48, 96, 8))
        // No buttons at all: the whole bar.
        assertEquals(360, NuphosTopBarDefaults.titleMaxWidth(360, 0, 0, 8))
        // Never negative, even when the buttons are wider than the bar.
        assertEquals(0, NuphosTopBarDefaults.titleMaxWidth(100, 48, 96, 8))
    }

    @Test
    fun anUncentredTopBarTitleTakesWhatTheSidesLeave() {
        // A back button and two actions (48 and 96) with an 8 gap next to each: 360 - 48 - 96 - 16.
        assertEquals(200, NuphosTopBarDefaults.titleMaxWidthBetween(360, 48, 96, 8))
        // No back button: no gap on that side, so the title starts at the bar's edge.
        assertEquals(256, NuphosTopBarDefaults.titleMaxWidthBetween(360, 0, 96, 8))
        // No buttons at all: the whole bar.
        assertEquals(360, NuphosTopBarDefaults.titleMaxWidthBetween(360, 0, 0, 8))
        // Never negative.
        assertEquals(0, NuphosTopBarDefaults.titleMaxWidthBetween(100, 48, 96, 8))
    }

    @Test
    fun menuUsesM3eContainerAndUnclippedShadowDefaults() {
        assertEquals(48.dp, NuphosMenuDefaults.RowMinHeight)
        assertEquals(20.dp, NuphosMenuDefaults.ContainerRadius)
        assertEquals(6.dp, NuphosMenuDefaults.ContainerPadding)
        assertEquals(14.dp, NuphosMenuDefaults.ItemRadius)
        assertEquals(2.dp, NuphosMenuDefaults.RowGap)
        assertEquals(200.dp, NuphosMenuDefaults.MinWidth)
        assertEquals(280.dp, NuphosMenuDefaults.MaxWidth)
        assertEquals(12.dp, NuphosMenuDefaults.ShadowElevation)
        assertEquals(24.dp, NuphosMenuDefaults.ShadowInset)
        assertEquals(0.88f, NuphosMenuDefaults.InitialScale)
        assertEquals(20.dp, NuphosMenuDefaults.MessageLongPress.containerRadius)
        assertEquals(184.dp, NuphosMenuDefaults.MessageLongPress.minWidth)
        assertEquals(20.dp, NuphosMenuDefaults.BotPreviewCard.containerRadius)
        assertEquals(240.dp, NuphosMenuDefaults.BotPreviewCard.minWidth)
    }

    // A 1000x2000 window; the popup is a 200x100 menu inside a 10 inset, so 220x120. Gap 4, margin 8.
    private fun place(anchor: IntRect, ltr: Boolean = true) =
        NuphosMenuDefaults.position(anchor, IntSize(1000, 2000), IntSize(220, 120), inset = 10, gap = 4, margin = 8, ltr = ltr)

    @Test
    fun menuHangsBelowTheAnchorFromItsStartEdge() {
        // Menu at x = 100, y = 148 + 4; the window is 10 further out each way.
        assertEquals(IntOffset(90, 142), place(IntRect(100, 100, 148, 148)))
    }

    @Test
    fun menuFlipsToTheAnchorsEndEdgeWhenItWouldLeaveTheScreen() {
        // Start edge 900 + 200 wide is past 992, so the menu ends at the anchor's end (948): x = 748.
        assertEquals(IntOffset(738, 142), place(IntRect(900, 100, 948, 148)))
    }

    @Test
    fun menuFlipsAboveTheAnchorWhenThereIsNoRoomBelow() {
        // Anchor bottom 1960: below would end at 2084, so it sits above: 1912 - 4 - 100 = 1808.
        assertEquals(IntOffset(90, 1798), place(IntRect(100, 1912, 148, 1960)))
    }

    @Test
    fun menuStaysInsideTheMarginWhenItFitsNowhere() {
        // Anchor at the far end and top: clamped to margin 8 from the edges.
        val p = place(IntRect(-50, -20, -2, 28))
        assertEquals(8 - 10, p.x)
    }

    @Test
    fun menuMirrorsInARightToLeftLayout() {
        // RTL: the menu's right edge lines up with the anchor's right edge (548): x = 348.
        assertEquals(IntOffset(338, 142), place(IntRect(500, 100, 548, 148), ltr = false))
    }

    @Test
    fun menuEffectiveWindowHeightRespectsImeWithoutDoubleSubtracting() {
        // Full-screen window height (2400) with 850px IME shrinks to 1550px so the menu flips above the composer.
        assertEquals(1550, NuphosMenuDefaults.effectiveWindowHeight(windowHeight = 2400, rootHeight = 2400, imeBottom = 850))
        // Visible display frame already excludes IME (1550): must not subtract 850 a second time.
        assertEquals(1550, NuphosMenuDefaults.effectiveWindowHeight(windowHeight = 1550, rootHeight = 2400, imeBottom = 850))
        // IME hidden: keeps full window height.
        assertEquals(2400, NuphosMenuDefaults.effectiveWindowHeight(windowHeight = 2400, rootHeight = 2400, imeBottom = 0))
        // When anchor sits right above the IME, position() flips cleanly above the anchor.
        val effective = NuphosMenuDefaults.effectiveWindowHeight(windowHeight = 2400, rootHeight = 2400, imeBottom = 850)
        val anchorAboveIme = IntRect(40, 1410, 172, 1542)
        val offset = NuphosMenuDefaults.position(
            anchor = anchorAboveIme,
            window = IntSize(1080, effective),
            popup = IntSize(640, 480),
            inset = 72,
            gap = 18,
            margin = 48,
            ltr = true,
        )
        val visibleBottom = offset.y + 72 + (480 - 144)
        assertEquals(anchorAboveIme.top - 18, visibleBottom)
    }

    @Test
    fun floatingDialogCoversTopBarWithoutEnteringStatusBar() {
        // Status bar is 100px, anchor top is 112px (4dp below status bar), cover inset is 18px:
        // cardTop clamps to statusBarTop (100px) so the status bar stays clear while top bar is covered.
        assertEquals(
            100f,
            NuphosFloatingDialogDefaults.computeCardTopPx(
                localAnchorTop = 112f,
                hasAnchor = true,
                statusBarTopPx = 100f,
                topCoverInsetPx = 18f,
            ),
            0.01f,
        )
        // Without a measured anchor, card still starts cleanly right below the status bar.
        assertEquals(
            100f,
            NuphosFloatingDialogDefaults.computeCardTopPx(
                localAnchorTop = 0f,
                hasAnchor = false,
                statusBarTopPx = 100f,
                topCoverInsetPx = 18f,
            ),
            0.01f,
        )
    }

    @Test
    fun floatingDialogKeepsConcentricCornerGeometryAndAnchoredPivots() {
        // Strict concentric invariant: 44dp button (22dp radius) + 14dp uniform inset == 36dp outer corner radius.
        assertEquals(36.dp, NuphosFloatingDialogDefaults.CornerRadius)
        assertEquals(14.dp, NuphosFloatingDialogDefaults.ConcentricCornerInset)
        assertEquals(
            NuphosFloatingDialogDefaults.CornerRadius,
            NuphosIconButtonDefaults.Size / 2 + NuphosFloatingDialogDefaults.ConcentricCornerInset,
        )
        assertEquals(NuphosFloatingDialogDefaults.CornerRadius, NuphosFloatingDialogDefaults.ConcentricCenterInset)

        val cardBounds = Rect(left = 36f, top = 100f, right = 1044f, bottom = 2200f)
        val concentricPx = 108f // 36.dp at 3x density

        // Resting close button sits at exact concentric center (width - 36dp, 36dp).
        val restingEnd = NuphosFloatingDialogDefaults.computeRestingCloseCenterInCard(
            cardWidthPx = cardBounds.width,
            fallback = NuphosFloatingAnchor.TopEnd,
            concentricCenterPx = concentricPx,
        )
        assertEquals(cardBounds.width - concentricPx, restingEnd.x, 0.01f)
        assertEquals(concentricPx, restingEnd.y, 0.01f)

        // Starting anchor center aligns to the original Home top-right "Computers" button before gliding into concentric rest.
        val homeAnchorCenter = Offset(966f, 178f)
        val homeStart = NuphosFloatingDialogDefaults.computeAnchorCenterInCard(
            localAnchorCenter = homeAnchorCenter,
            hasAnchor = true,
            cardBoundsInDialog = cardBounds,
            fallback = NuphosFloatingAnchor.TopEnd,
            touchTargetPx = 144f,
            concentricCenterPx = concentricPx,
        )
        assertEquals(930f, homeStart.x, 0.01f)
        assertEquals(78f, homeStart.y, 0.01f)

        val homePivot = NuphosFloatingDialogDefaults.computePivot(
            localAnchorCenter = homeAnchorCenter,
            hasAnchor = true,
            cardBoundsInDialog = cardBounds,
            fallback = NuphosFloatingAnchor.TopEnd,
        )
        assertEquals(930f / 1008f, homePivot.pivotFractionX, 0.001f)
        assertEquals(78f / 2100f, homePivot.pivotFractionY, 0.001f)

        // Channel top-center "Bot" capsule pivot stays centered horizontally.
        val botAnchorCenter = Offset(540f, 184f)
        val botPivot = NuphosFloatingDialogDefaults.computePivot(
            localAnchorCenter = botAnchorCenter,
            hasAnchor = true,
            cardBoundsInDialog = cardBounds,
            fallback = NuphosFloatingAnchor.TopCenter,
        )
        assertEquals(0.5f, botPivot.pivotFractionX, 0.001f)
        assertEquals(84f / 2100f, botPivot.pivotFractionY, 0.001f)

        // Fallback pivots when anchor not yet measured
        assertEquals(
            TransformOrigin(0.5f, 0.05f),
            NuphosFloatingDialogDefaults.computePivot(
                localAnchorCenter = Offset.Zero,
                hasAnchor = false,
                cardBoundsInDialog = cardBounds,
                fallback = NuphosFloatingAnchor.TopCenter,
            ),
        )
    }

    @Test
    fun floatingDialogUsesStrictUniformScaleAndRestrainedMotionDefaults() {
        assertEquals(0.92f, NuphosFloatingDialogDefaults.EnterInitialScale, 0.0001f)
        assertEquals(0.94f, NuphosFloatingDialogDefaults.ExitTargetScale, 0.0001f)
        assertEquals((-16).dp, NuphosFloatingDialogDefaults.EnterTranslationY)
        assertEquals((-10).dp, NuphosFloatingDialogDefaults.ExitTranslationY)
        // Enter starts at 0.92 and settles cleanly to 1.0
        assertEquals(0.92f, NuphosFloatingDialogDefaults.uniformScale(progress = 0f, dismissing = false), 0.0001f)
        assertEquals(0.96f, NuphosFloatingDialogDefaults.uniformScale(progress = 0.5f, dismissing = false), 0.0001f)
        assertEquals(1.0f, NuphosFloatingDialogDefaults.uniformScale(progress = 1f, dismissing = false), 0.0001f)
        // Exit recedes cleanly from 1.0 to 0.94 with zero squashing
        assertEquals(1.0f, NuphosFloatingDialogDefaults.uniformScale(progress = 1f, dismissing = true), 0.0001f)
        assertEquals(0.94f, NuphosFloatingDialogDefaults.uniformScale(progress = 0f, dismissing = true), 0.0001f)
    }

    @Test
    fun menuUsesStrictUniformScaleAndAnchoredTransformOrigin() {
        assertEquals(0.88f, NuphosMenuDefaults.uniformScale(progress = 0f, exiting = false), 0.0001f)
        assertEquals(1.0f, NuphosMenuDefaults.uniformScale(progress = 1f, exiting = false), 0.0001f)
        assertEquals(1.0f, NuphosMenuDefaults.uniformScale(progress = 1f, exiting = true), 0.0001f)
        assertEquals(0.92f, NuphosMenuDefaults.uniformScale(progress = 0f, exiting = true), 0.0001f)
        assertTrue(NuphosMenuDefaults.ExitDurationMs <= 90)
        assertTrue(NuphosMenuDefaults.ExitFadeDurationMs <= 80)
        // Below anchor -> blooms downward from top edge (pivotY = 0)
        val belowOrigin = NuphosMenuDefaults.computeTransformOrigin(
            anchor = IntRect(100, 100, 200, 148),
            visibleLeft = 100,
            visibleTop = 154,
            menuWidth = 300,
            menuHeight = 240,
        )
        assertEquals(50f / 300f, belowOrigin.pivotFractionX, 0.001f)
        assertEquals(0f, belowOrigin.pivotFractionY, 0.001f)
        // Above anchor (e.g. composer settings popover) -> blooms upward from bottom edge (pivotY = 1)
        val aboveOrigin = NuphosMenuDefaults.computeTransformOrigin(
            anchor = IntRect(100, 1400, 300, 1448),
            visibleLeft = 100,
            visibleTop = 1050,
            menuWidth = 400,
            menuHeight = 340,
        )
        assertEquals(100f / 400f, aboveOrigin.pivotFractionX, 0.001f)
        assertEquals(1f, aboveOrigin.pivotFractionY, 0.001f)
    }

    @Test
    fun floatingSheetUsesUniformScaleAndStableCenteredPlacement() {
        assertEquals(0.92f, NuphosFloatingSheetDefaults.EnterInitialScale, 0.0001f)
        assertEquals(0.94f, NuphosFloatingSheetDefaults.ExitTargetScale, 0.0001f)
        assertEquals(0.92f, NuphosFloatingSheetDefaults.uniformScale(progress = 0f, dismissing = false), 0.0001f)
        assertEquals(1.0f, NuphosFloatingSheetDefaults.uniformScale(progress = 1f, dismissing = false), 0.0001f)
        assertEquals(1.0f, NuphosFloatingSheetDefaults.uniformScale(progress = 1f, dismissing = true), 0.0001f)
        assertEquals(0.94f, NuphosFloatingSheetDefaults.uniformScale(progress = 0f, dismissing = true), 0.0001f)

        val host = IntSize(1080, 1400)
        val card = IntSize(1000, 800)
        // Bottom-anchored press (composer popover row) centers card cleanly and emerges upward.
        val bottomAnchored = NuphosFloatingSheetDefaults.computePlacement(
            hostSize = host,
            cardSize = card,
            anchor = Offset(240f, 1250f),
            marginPx = 36,
        )
        assertEquals(40, bottomAnchored.x)
        assertEquals(300, bottomAnchored.y)
        assertTrue(bottomAnchored.pivot.pivotFractionY >= 0.85f)
        assertEquals(1f, bottomAnchored.directionSign, 0.001f)

        // Top-anchored press (runtime row near top of Runtimes dialog) centers card cleanly and emerges downward.
        val topAnchored = NuphosFloatingSheetDefaults.computePlacement(
            hostSize = host,
            cardSize = card,
            anchor = Offset(540f, 220f),
            marginPx = 36,
        )
        assertEquals(40, topAnchored.x)
        assertEquals(300, topAnchored.y)
        assertTrue(topAnchored.pivot.pivotFractionY <= 0.15f)
        assertEquals(-1f, topAnchored.directionSign, 0.001f)

        // Null anchor falls back to centered pivot.
        val unanchored = NuphosFloatingSheetDefaults.computePlacement(
            hostSize = host,
            cardSize = card,
            anchor = null,
            marginPx = 36,
        )
        assertEquals(TransformOrigin(0.5f, 0.5f), unanchored.pivot)
    }

    @Test
    fun floatingSheetHostPreservesLayerDuringExitAnimationAndKeepsAnchorSnapshot() {
        val host = FloatingSheetHost()
        host.recordTap(Offset(320f, 960f), nowMs = 1_000L)
        val layer = FloatingSheetLayer()
        host.push(layer)

        assertEquals(Offset(320f, 960f), layer.anchor)
        assertEquals(1_000L, layer.anchorAtMs)
        assertEquals(layer, host.top)
        assertTrue(layer.visible)
        assertFalse(layer.dismissRequested)

        // A later tap on the scrim must not overwrite the layer's exit anchor.
        host.recordTap(Offset(50f, 50f), nowMs = 1_500L)
        assertEquals(Offset(320f, 960f), layer.anchor)
        assertEquals(1_000L, layer.anchorAtMs)

        // requestDismiss triggers exit animation while keeping the layer mounted until drop().
        layer.requestDismiss()
        assertFalse(layer.visible)
        assertTrue(layer.dismissRequested)
        assertEquals(1, host.layers.size)
        assertEquals(null, host.top)

        host.drop(layer)
        assertTrue(host.layers.isEmpty())
    }
}
