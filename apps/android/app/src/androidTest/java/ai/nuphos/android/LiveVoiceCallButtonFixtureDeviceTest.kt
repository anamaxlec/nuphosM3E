package ai.nuphos.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.dp
import ai.nuphos.android.livevoice.LiveVoiceEnd
import ai.nuphos.android.livevoice.LiveVoicePhase
import ai.nuphos.android.ui.chats.LiveVoiceCallBar
import ai.nuphos.android.ui.chats.LiveVoiceNoticeBar
import java.io.File
import java.time.Instant
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ai.nuphos.android.session.AgentStore
import ai.nuphos.android.ui.LocalAgentStore
import ai.nuphos.android.ui.chat.ChatComposer
import ai.nuphos.android.ui.theme.NuphosTheme
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Where the call button stands in a 1:1 Bot chat's composer, as iOS `primaryButton`: it takes the send button's
 * place only while nothing is typed or attached. Explicit separate install: no account, data or network.
 */
@RunWith(AndroidJUnit4::class)
class LiveVoiceCallButtonFixtureDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var store: AgentStore
    private val canSubmit = mutableStateOf(true)
    private var calls = 0

    @Before fun isolate() {
        val app = instrumentation.targetContext.applicationContext as NuphosApplication
        assertNull("Fixture must not have credentials", app.tokenStore.read())
        store = AgentStore("synthetic-no-credentials", instrumentation.targetContext)
    }
    @After fun cleanup() { if (::store.isInitialized) store.disposeForConsent() }

    private fun render(disabledReason: String? = null) {
        compose.setContent {
            NuphosTheme {
                CompositionLocalProvider(LocalAgentStore provides store, ai.nuphos.android.ui.LocalAuthSession provides (instrumentation.targetContext.applicationContext as NuphosApplication).authSession) {
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize()) {
                            Spacer(Modifier.weight(1f))
                            ChatComposer(isStreaming = false, canSubmit = canSubmit.value, placeholder = "Message Scribe",
                                onSend = { true }, onStartCall = { calls++ }, callDisabledReason = disabledReason)
                        }
                    }
                }
            }
        }
    }

    @Test fun anEmptyComposerOffersTheCallAndTheTapStartsIt() {
        render()
        compose.onNodeWithTag("live-voice-call").assertIsDisplayed().assertIsEnabled().performClick()
        assertEquals(1, calls)
    }

    @Test fun typedTextTakesTheCallButtonsPlaceWithTheSendButton() {
        render()
        compose.onNodeWithContentDescription("Message Scribe").performTextInput("Hello")
        compose.onNodeWithTag("live-voice-call").assertDoesNotExist()
        compose.onNodeWithTag("composer-send").assertIsDisplayed().assertIsEnabled()
    }

    @Test fun typedTextThatCannotBeSentKeepsTheDisabledSendButtonNotTheCall() {
        render()
        compose.onNodeWithContentDescription("Message Scribe").performTextInput("Hello")
        // The Bot's Box is waking: the chat takes no post for now.
        canSubmit.value = false
        compose.waitForIdle()
        compose.onNodeWithTag("live-voice-call").assertDoesNotExist()
        compose.onNodeWithTag("composer-send").assertIsDisplayed().assertIsNotEnabled()
        assertEquals(0, calls)
    }

    @Test fun offlineBotDoesNotStartACall() {
        render(disabledReason = "Scribe is offline")
        compose.onNodeWithTag("live-voice-call").assertIsNotEnabled()
            .assert(hasStateDescription("Scribe is offline"))
        assertEquals(0, calls)
    }

    @Test fun evenWhitespaceDoesNotTurnADraftIntoACall() {
        render()
        compose.onNodeWithContentDescription("Message Scribe").performTextInput(" ")
        compose.onNodeWithTag("live-voice-call").assertDoesNotExist()
        compose.onNodeWithTag("composer-send").assertIsNotEnabled()
    }

    private fun capture(tag: String, name: String) {
        val image = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        File(instrumentation.targetContext.getExternalFilesDir(null), "voice-$name.png").outputStream().use {
            image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun narrowCallBarKeepsTimerMuteAndHangupAccessible() {
        var muted by mutableStateOf(false)
        var ended by mutableStateOf(false)
        val since = Instant.now().minusSeconds(83)
        compose.setContent {
            NuphosTheme(darkTheme = muted) {
                Column(Modifier.width(320.dp)) {
                    if (!ended) LiveVoiceCallBar(
                        botName = "Scribe", faces = emptyList(), phase = LiveVoicePhase.Listening,
                        isMuted = muted, startedAt = since, activeRequestText = null,
                        onMute = { muted = !muted }, onEnd = { ended = true },
                    )
                }
            }
        }
        compose.onNodeWithTag("live-voice-timer").assertIsDisplayed()
        compose.onNodeWithTag("live-voice-status").assertTextEquals("Listening")
        capture("live-voice-bar", "listening")
        compose.onNodeWithTag("live-voice-mute").assertWidthIsAtLeast(48.dp).performClick()
        compose.onNodeWithTag("live-voice-status").assertTextEquals("Muted")
        capture("live-voice-bar", "muted")
        compose.onNodeWithTag("live-voice-mute").performClick()
        compose.onNodeWithTag("live-voice-status").assertTextEquals("Listening")
        compose.onNodeWithTag("live-voice-end").assertWidthIsAtLeast(48.dp).performClick()
        compose.onNodeWithTag("live-voice-bar").assertDoesNotExist()
    }

    @Test fun microphoneNoticeOffersSettingsAndCanBeDismissed() {
        var visible by mutableStateOf(true)
        compose.setContent {
            NuphosTheme {
                Column(Modifier.width(320.dp)) {
                    if (visible) LiveVoiceNoticeBar(LiveVoiceEnd.MicrophoneDenied, onDismiss = { visible = false })
                }
            }
        }
        compose.onNodeWithTag("live-voice-notice-settings").assertIsDisplayed().assertHasClickAction()
        capture("live-voice-notice", "notice")
        compose.onNodeWithTag("live-voice-notice-dismiss").performClick()
        compose.onNodeWithTag("live-voice-notice").assertDoesNotExist()
    }
}
