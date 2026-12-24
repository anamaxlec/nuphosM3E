package ai.nuphos.android.ui.chat

import ai.nuphos.android.data.TransferDownloadFile
import ai.nuphos.android.data.TransferDownloadGroup
import java.time.Instant
import ai.nuphos.android.ui.chats.ChannelWorkBarState
import ai.nuphos.android.ui.home.HomeChromeMetrics
import androidx.compose.ui.unit.dp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMediaCacheTest {
    @After fun cleanup() {
        ChatMediaCache.clearMemory()
    }

    @Test
    fun stableUrlKeyStripsPresignedParametersAndKeepsResourceIdentity() {
        val first = "https://s3.amazonaws.com/nuphos-bucket/team1/img.png?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Signature=abc123&X-Amz-Expires=300&v=2"
        val refreshed = "https://s3.amazonaws.com/nuphos-bucket/team1/img.png?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Signature=xyz999&X-Amz-Expires=600&v=2"
        val different = "https://s3.amazonaws.com/nuphos-bucket/team1/img2.png?X-Amz-Signature=xyz999&v=2"

        assertEquals(ChatMediaCache.stableUrlKey(first), ChatMediaCache.stableUrlKey(refreshed))
        assertEquals("https://s3.amazonaws.com/nuphos-bucket/team1/img.png?v=2", ChatMediaCache.stableUrlKey(first))
        assertNotEquals(ChatMediaCache.stableUrlKey(first), ChatMediaCache.stableUrlKey(different))
        assertNotEquals(ChatMediaCache.keyForSource("$first&token=a"), ChatMediaCache.keyForSource("$first&token=b"))
        val longToken = "x".repeat(400)
        assertEquals(ChatMediaCache.keyForSource(first), ChatMediaCache.keyForSource("$refreshed&X-Amz-Security-Token=$longToken"))
    }

    @Test
    fun inlineDataUriUsesCompactDeterministicHashKey() {
        val dataUri = "data:image/png;base64," + "A".repeat(4096)
        val key1 = ChatMediaCache.keyForSource(dataUri)
        val key2 = ChatMediaCache.keyForSource(dataUri)
        assertEquals(key1, key2)
        assertTrue(key1.startsWith("inline:"))
        assertTrue(key1.length < 100)
    }

    @Test
    fun transferGroupCacheHitsSynchronouslyAndClearsOnIdentityReset() {
        val file = TransferDownloadFile(
            id = "f1",
            fileName = "screenshot.png",
            status = "ready",
            contentType = "image/png",
            downloadUrl = "https://cdn.example.com/f1?X-Amz-Signature=aaa",
            size = 1024L,
        )
        assertNull(ChatMediaCache.getGroupFiles("acct1", "grp1"))
        val group = TransferDownloadGroup("grp1", "2099-01-01T00:00:00Z", listOf(file))
        ChatMediaCache.readyFiles("acct1", "grp1", group)
        assertEquals(listOf(file), ChatMediaCache.getGroupFiles("acct1", "grp1"))
        assertNull(ChatMediaCache.getGroupFiles("acct2", "grp1"))

        assertNull(ChatMediaCache.getGroupFiles("acct1", "grp1", Instant.parse(group.expiresAt)))
        val partial = group.copy(files = listOf(file, file.copy(id = "f2", status = "pending")))
        assertEquals(listOf(file), ChatMediaCache.readyFiles("acct1", "grp1", partial))
        assertNull(ChatMediaCache.getGroupFiles("acct1", "grp1"))
        ChatMediaCache.readyFiles("acct1", "grp1", group)
        ChatMediaCache.clearMemory()
        assertNull(ChatMediaCache.getGroupFiles("acct1", "grp1"))
    }

    @Test
    fun transcriptExpansionAndChannelWorkBarStateSurviveItemDisposal() {
        val expansion = TranscriptExpansionState()
        assertFalse(expansion.isExpanded("work.m1.r1"))
        expansion.toggle("work.m1.r1")
        assertTrue(expansion.isExpanded("work.m1.r1"))
        expansion.set("run.m1.t1", true)
        assertEquals(true, expansion.getOrNull("run.m1.t1"))

        val workBar = ChannelWorkBarState(initialWorking = true, initialFallback = false)
        assertFalse(workBar.shown)
        workBar.shown = true
        workBar.heldWords = "Checking logs"
        workBar.displayedStep = "Checking logs"
        workBar.displayedStepTurn = 1
        assertTrue(workBar.shown)
        assertEquals("Checking logs", workBar.displayedStep)
    }

    @Test
    fun composerDockBottomPaddingMatchesHomeNavigationBarWhenImeClosed() {
        assertEquals(HomeChromeMetrics.TAB_BAR_SCREEN_OFFSET.dp, ComposerDockMetrics.bottomPadding(imeVisible = false))
        assertEquals(16.dp, ComposerDockMetrics.bottomPadding(imeVisible = false))
        assertEquals(8.dp, ComposerDockMetrics.bottomPadding(imeVisible = true))
    }
}
