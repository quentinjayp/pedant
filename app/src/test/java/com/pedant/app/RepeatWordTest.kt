package com.pedant.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Repeat word: once the phrase is translated, the conversation waits on Start learning, so what was
 * said can be edited first (drawn to build/outputs/roborazzi/repeat-word when run with
 * -Proborazzi.test.record=true).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class RepeatWordTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(): AppViewModel {
        val vm = AppViewModel(RuntimeEnvironment.getApplication())
        vm.showConversationForTest(
            LANGUAGES.first { it.code == "fr" },
            listOf(
                ChatItem.Tutor("Bonjour ! Qu'est-ce que vous désirez ?", "Hello! What would you like?"),
                ChatItem.User("I would like a coffee"),
                ChatItem.Say("I would like a coffee", "Je voudrais un café."),
            ),
            Mode.Beginner,
        )
        vm.showPhraseWaitingForTest("Je voudrais un café.", listOf("Je", "voudrais", "un", "café.").map { RefWord(it, listOf("a")) })
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { ConversationScreen(vm) }
            }
        }
        compose.waitForIdle()
        return vm
    }

    @Test
    fun theConversationWaitsOnStartLearning() {
        val vm = show()
        compose.onNodeWithText("Start learning").assertExists()
        compose.onNodeWithText("Remember, you can edit the phrase above before moving on").assertExists()
        assertTrue(vm.walkPending)
        assertTrue(vm.walk == null)
        captureScreenRoboImage("build/outputs/roborazzi/repeat-word/01-waiting.png")
    }

    /** The line said in English keeps its three-dot menu (Edit, Delete) while the conversation waits. */
    @Test
    fun whatWasSaidCanStillBeEdited() {
        val vm = show()
        assertEquals(1, vm.editableIndex)
        assertEquals(Busy.Idle, vm.busy)
    }

    @Test
    fun theFooterHintIsEmptyWhileItWaits() {
        val vm = show()
        assertEquals("", vm.hint)
    }

    @Test
    fun withTipsOffThereIsNoTip() {
        val vm = show()
        vm.chooseTips(false)
        compose.waitForIdle()
        compose.onAllNodesWithText("Remember, you can edit the phrase above before moving on").assertCountEquals(0)
        compose.onNodeWithText("Start learning").assertExists()
        vm.chooseTips(true)
    }

    @Test
    fun anotherModeDropsTheWait() {
        val vm = show()
        vm.chooseMode(Mode.Intermediate)
        compose.waitForIdle()
        assertFalse(vm.walkPending)
        compose.onAllNodesWithText("Start learning").assertCountEquals(0)
    }
}
