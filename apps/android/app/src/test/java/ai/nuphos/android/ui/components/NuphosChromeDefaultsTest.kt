package ai.nuphos.android.ui.components

import ai.nuphos.android.ui.theme.DarkScheme
import ai.nuphos.android.ui.theme.LightScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Top-bar buttons, Home's navigation bar and the chat composer share one chrome grey in both themes. */
class NuphosChromeDefaultsTest {
    @Test
    fun chromeIsTheComposerAndNavigationBarGreyInLight() {
        assertEquals(Color(0xFFEEECE8), NuphosChromeDefaults.containerColor(LightScheme))
        assertEquals(LightScheme.surfaceContainerHigh, NuphosChromeDefaults.containerColor(LightScheme))
    }

    @Test
    fun chromeIsTheComposerAndNavigationBarGreyInDark() {
        assertEquals(Color(0xFF272624), NuphosChromeDefaults.containerColor(DarkScheme))
        assertEquals(DarkScheme.surfaceContainerHigh, NuphosChromeDefaults.containerColor(DarkScheme))
    }

    @Test
    fun chromeStaysDistinctFromEveryCanvas() {
        for (scheme in listOf(LightScheme, DarkScheme)) {
            val chrome = NuphosChromeDefaults.containerColor(scheme)
            assertNotEquals(scheme.background, chrome)
            assertNotEquals(scheme.surface, chrome)
            assertNotEquals(scheme.surfaceContainerLow, chrome)
        }
    }

    @Test
    fun headerTextPillsHaveTheirOwnChromeTone() {
        assertTrue(ActionTone.entries.contains(ActionTone.Chrome))
    }

    @Test
    fun menusOpenedOverTheKeyboardNeverTakeFocus() {
        assertFalse(NuphosMenuDefaults.popupFocusable(requested = null, imeVisibleAtOpen = true))
        assertTrue(NuphosMenuDefaults.popupFocusable(requested = null, imeVisibleAtOpen = false))
        assertFalse(NuphosMenuDefaults.popupFocusable(requested = false, imeVisibleAtOpen = false))
        assertFalse(NuphosMenuDefaults.popupFocusable(requested = false, imeVisibleAtOpen = true))
        assertTrue(NuphosMenuDefaults.popupFocusable(requested = true, imeVisibleAtOpen = false))
    }

    @Test
    fun parentMenuIgnoresOutsideDismissWhileChildSubmenuIsOpenOrJustClosed() {
        val host = NestedMenuHost()
        assertFalse(host.shouldIgnoreOutsideDismiss(nowMs = 1_000L))
        host.openChildren = 1
        assertTrue(host.shouldIgnoreOutsideDismiss(nowMs = 1_000L))
        host.openChildren = 0
        host.lastChildClosedAt = 1_000L
        assertTrue(host.shouldIgnoreOutsideDismiss(nowMs = 1_050L))
        assertFalse(host.shouldIgnoreOutsideDismiss(nowMs = 1_000L + NestedMenuHost.CHILD_DISMISS_GRACE_MS))
    }

    @Test
    fun parentFloatingDialogBlocksSwipeToDismissWhileNestedSheetIsActive() {
        assertTrue(
            NuphosFloatingDialogDefaults.canSwipeToDismiss(
                enableSwipeToDismiss = true,
                dismissing = false,
                hasNestedSheet = false,
            ),
        )
        assertFalse(
            NuphosFloatingDialogDefaults.canSwipeToDismiss(
                enableSwipeToDismiss = true,
                dismissing = false,
                hasNestedSheet = true,
            ),
        )
        assertFalse(
            NuphosFloatingDialogDefaults.canSwipeToDismiss(
                enableSwipeToDismiss = false,
                dismissing = false,
                hasNestedSheet = false,
            ),
        )
        assertFalse(
            NuphosFloatingDialogDefaults.canSwipeToDismiss(
                enableSwipeToDismiss = true,
                dismissing = true,
                hasNestedSheet = false,
            ),
        )
    }
}
