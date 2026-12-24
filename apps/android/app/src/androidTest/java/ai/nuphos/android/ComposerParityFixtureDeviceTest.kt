package ai.nuphos.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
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
 * The composer's iOS measures (ChatComposerBar.swift): 34 attach, mic and send discs, and a pull
 * down on the bar that puts the keyboard away. Explicit separate install: no account, data or network.
 */
@RunWith(AndroidJUnit4::class)
class ComposerParityFixtureDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var store: AgentStore
    private var sends = 0

    @Before fun isolate() {
        val app = instrumentation.targetContext.applicationContext as NuphosApplication
        assertNull("Fixture must not have credentials", app.tokenStore.read())
        store = AgentStore("synthetic-no-credentials", instrumentation.targetContext)
    }
    @After fun cleanup() { if (::store.isInitialized) store.disposeForConsent() }

    private fun field() = compose.onNodeWithContentDescription("Ask Nuphos anything")

    private fun render() {
        compose.setContent {
            NuphosTheme {
                CompositionLocalProvider(LocalAgentStore provides store, ai.nuphos.android.ui.LocalAuthSession provides (instrumentation.targetContext.applicationContext as NuphosApplication).authSession) {
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize()) {
                            Spacer(Modifier.weight(1f))
                            ChatComposer(isStreaming = false, showControls = false, onSend = { sends++; true })
                        }
                    }
                }
            }
        }
    }

    @Test fun attachMenuHoldsTheAttachmentActions() {
        render()
        // Traditional M3E layout: a (+) menu holds Photos/Files/Paste, and one Send sits at the end.
        compose.onNodeWithContentDescription("Voice input").assertIsDisplayed()
        compose.onNodeWithContentDescription("Send").assertIsNotEnabled()
        compose.onNodeWithTag("composer-attach").assertIsDisplayed().performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithContentDescription("Photos").fetchSemanticsNodes().isNotEmpty() }
        for (label in listOf("Photos", "Files", "Paste")) {
            compose.onNodeWithContentDescription(label).assertIsDisplayed()
        }
        field().performTextInput("hello")
        compose.onNodeWithContentDescription("Send").assertIsEnabled()
        assertEquals(0, sends)
    }

    @Test fun pullingTheBarDownPutsTheKeyboardAway() {
        render()
        field().performClick()
        compose.waitUntil(5000) { field().fetchSemanticsNode().config.getOrElse(SemanticsProperties.Focused) { false } }
        compose.onNodeWithTag("chat-composer-surface").performTouchInput { swipeDown(startY = top + 4f, endY = top + 160f, durationMillis = 200) }
        compose.waitUntil(5000) { !field().fetchSemanticsNode().config.getOrElse(SemanticsProperties.Focused) { false } }
        assertEquals(0, sends)
    }

    @Test fun aSidewaysDragKeepsTheKeyboard() {
        render()
        field().performClick()
        compose.waitUntil(5000) { field().fetchSemanticsNode().config.getOrElse(SemanticsProperties.Focused) { false } }
        compose.onNodeWithTag("chat-composer-surface").performTouchInput { swipeLeft(startX = right - 8f, endX = left + 8f, durationMillis = 200) }
        compose.waitForIdle()
        field().assertIsFocused()
    }
}
