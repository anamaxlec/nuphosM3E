package ai.nuphos.android.chats

import ai.nuphos.android.ui.chats.Meets
import ai.nuphos.android.ui.chats.bubbleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/** M3E grouped bubbles (`chat_bubbles`): 20dp outer corners, 6dp on the sender's side of a run's first bubble, 4dp where bubbles meet. */
class ChannelBubbleTest {
    @Test fun aRunsFirstBubbleHasASmallCornerOnTheSendersSide() {
        assertEquals(RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp), bubbleShape(first = true, mine = false))
        assertEquals(RoundedCornerShape(20.dp, 6.dp, 20.dp, 20.dp), bubbleShape(first = true, mine = true))
    }

    @Test fun laterBubblesAreRoundAllOver() {
        assertEquals(RoundedCornerShape(20.dp), bubbleShape(first = false, mine = false))
        assertEquals(RoundedCornerShape(20.dp), bubbleShape(first = false, mine = true))
    }

    /** Where two of one sender's bubbles meet, both corners on the sender's side close to 4. */
    @Test fun bubblesThatMeetCloseTheirCornersOnTheSendersSide() {
        // topStart, topEnd, bottomEnd, bottomStart.
        assertEquals(RoundedCornerShape(6.dp, 20.dp, 20.dp, 4.dp), bubbleShape(first = true, mine = false, Meets(below = true)))
        assertEquals(RoundedCornerShape(4.dp, 20.dp, 20.dp, 4.dp), bubbleShape(first = false, mine = false, Meets(above = true, below = true)))
        assertEquals(RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp), bubbleShape(first = false, mine = false, Meets(above = true)))
        assertEquals(RoundedCornerShape(20.dp, 4.dp, 4.dp, 20.dp), bubbleShape(first = false, mine = true, Meets(above = true, below = true)))
    }
}
