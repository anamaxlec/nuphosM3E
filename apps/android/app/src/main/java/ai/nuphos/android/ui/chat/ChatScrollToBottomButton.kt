package ai.nuphos.android.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import ai.nuphos.android.ui.chats.jumpCount
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Keep the unread count inside the action so it stays legible at larger text sizes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ChatScrollToBottomButton(
    visible: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unreadCount: Int = 0,
    stateDescription: String? = null,
    buttonTag: String? = null,
    countTag: String? = null,
    reserveSpace: Boolean = false,
) {
    val motion = MaterialTheme.motionScheme
    val enter = fadeIn(motion.fastEffectsSpec()) +
        scaleIn(motion.fastSpatialSpec(), initialScale = 0.78f) +
        slideInVertically(motion.fastSpatialSpec()) { it / 3 }
    val exit = fadeOut(motion.fastEffectsSpec()) +
        scaleOut(motion.fastSpatialSpec(), targetScale = 0.78f) +
        slideOutVertically(motion.fastSpatialSpec()) { it / 3 }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reserveSpace) enter + expandVertically(motion.fastSpatialSpec()) else enter,
        exit = if (reserveSpace) exit + shrinkVertically(motion.fastSpatialSpec()) else exit,
        label = "chat-scroll-to-bottom",
    ) {
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (pressed) 0.92f else 1f,
            animationSpec = motion.fastSpatialSpec(),
            label = "scroll-to-bottom-press",
        )
        Row(if (reserveSpace) Modifier.padding(bottom = 12.dp) else Modifier) {
            SmallFloatingActionButton(
                onClick = onClick,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                elevation = FloatingActionButtonDefaults.loweredElevation(
                    defaultElevation = 3.dp,
                    pressedElevation = 1.dp,
                ),
                interactionSource = interaction,
                // Keep the floating task button exactly 12 dp above its cover.
                // A channel's separate strip can grow to fit an unread count.
                modifier = (if (reserveSpace) Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                    else Modifier.size(44.dp))
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .then(if (buttonTag != null) Modifier.testTag(buttonTag) else Modifier)
                    .semantics {
                        this.contentDescription = contentDescription
                        if (stateDescription != null) this.stateDescription = stateDescription
                    },
            ) {
                Row(
                    Modifier.padding(horizontal = if (unreadCount > 0) 12.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(20.dp))
                    if (unreadCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(start = 4.dp)
                                .then(if (countTag != null) Modifier.testTag(countTag) else Modifier),
                        ) {
                            Text(jumpCount(unreadCount), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics { })
                        }
                    }
                }
            }
        }
    }
}
