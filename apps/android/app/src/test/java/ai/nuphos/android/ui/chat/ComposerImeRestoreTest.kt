package ai.nuphos.android.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The composer gives the keyboard back after a settings row's sheet only when the field had it. */
class ComposerImeRestoreTest {
    @Test
    fun restoresOnlyAFocusedFieldThatHadTheKeyboard() {
        assertTrue(ComposerImeRestore.shouldRestore(focused = true, imeVisible = true))
        assertFalse(ComposerImeRestore.shouldRestore(focused = true, imeVisible = false))
        assertFalse(ComposerImeRestore.shouldRestore(focused = false, imeVisible = true))
        assertFalse(ComposerImeRestore.shouldRestore(focused = false, imeVisible = false))
    }

    @Test
    fun guardsMatchTheAttachMenu() {
        assertEquals(200L, ComposerImeRestore.REOPEN_GUARD_MS)
        assertTrue(ComposerImeRestore.SHEET_OPEN_TIMEOUT_MS >= 1_000L)
    }
}
