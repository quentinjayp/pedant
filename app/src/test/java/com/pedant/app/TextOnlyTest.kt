package com.pedant.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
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
 * Text only: what the mode uses, a typed line saved and loaded, and the conversation and its settings
 * drawn to PNG files in build/outputs/roborazzi/text-only (when run with -Proborazzi.test.record=true).
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class TextOnlyTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun textOnlyNeitherSpeaksNorGrades() {
        assertFalse(Mode.TextOnly.speaks)
        assertFalse(Mode.TextOnly.translatesAndGrades)
        assertTrue(Mode.TextOnly.talksFreely)
        assertTrue(Mode.FreeTalk.speaks)
        assertTrue(Mode.FreeTalk.talksFreely)
        assertTrue(Mode.Intermediate.translatesAndGrades)
    }

    @Test
    fun aTypedLineIsSavedAndLoaded() {
        val chat = listOf(ChatItem.Spoken("Je voudrais un café.", typed = true), ChatItem.Spoken("Merci."))
        val saved = SavedConversation("fr", Scenario.None, Register.Formal, chat, emptyList(), null, emptyList(), 0, null)
        val dir = kotlin.io.path.createTempDirectory().toFile()
        saved.save(dir)
        assertEquals(chat, checkNotNull(SavedConversation.load(dir)).chat)
    }

    private fun show(): AppViewModel {
        val vm = AppViewModel(RuntimeEnvironment.getApplication())
        vm.showConversationForTest(
            LANGUAGES.first { it.code == "fr" },
            listOf(
                ChatItem.Tutor("Bonjour ! Qu'est-ce que vous désirez ?", "Hello! What would you like?"),
                ChatItem.Spoken("Je voudrais un café, s'il vous plaît.", typed = true),
                ChatItem.Tutor("Très bien. Avec du lait ?", "Very good. With milk?"),
            ),
            Mode.TextOnly,
        )
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { ConversationScreen(vm) }
            }
        }
        return vm
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/text-only/$name.png")
    }

    @Test
    fun conversation() {
        show()
        capture("01-conversation")
    }

    @Test
    fun onlyTheLastLineCanBeEdited() {
        val vm = AppViewModel(RuntimeEnvironment.getApplication())
        val lines = listOf(
            ChatItem.Spoken("Bonjour."),
            ChatItem.Tutor("Bonjour !", "Hello!"),
            ChatItem.Spoken("Je cherche la gare."),
            ChatItem.Tutor("C'est tout droit.", "It's straight ahead."),
        )
        vm.showConversationForTest(LANGUAGES.first { it.code == "fr" }, lines, Mode.FreeTalk)
        assertEquals(2, vm.spokenEditableIndex)
        vm.showConversationForTest(LANGUAGES.first { it.code == "fr" }, lines, Mode.Intermediate)
        assertEquals(null, vm.spokenEditableIndex)
    }

    @Test
    fun lastLineMenu() {
        show()
        compose.onNodeWithContentDescription("More", useUnmergedTree = true).performClick()
        capture("03-last-line-menu")
    }

    @Test
    fun aTypedLineInTextOnlyHasNoLabel() {
        show()
        compose.onNodeWithText("You wrote", substring = true, ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("About this", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun heardInfo() {
        val vm = AppViewModel(RuntimeEnvironment.getApplication())
        vm.showConversationForTest(
            LANGUAGES.first { it.code == "fr" },
            listOf(ChatItem.Tutor("Bonjour !", "Hello!"), ChatItem.Spoken("Je cherche la gare.")),
            Mode.FreeTalk,
        )
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { ConversationScreen(vm) }
            }
        }
        compose.onNodeWithText("What the tutor heard".uppercase()).assertExists()
        compose.onNodeWithContentDescription("About this", useUnmergedTree = true).performClick()
        compose.onNodeWithText("no speech-to-text model is perfect", substring = true).assertExists()
        capture("04-heard-info")
    }

    @Test
    fun modeMenu() {
        show()
        compose.onNodeWithContentDescription("Conversation settings").performClick()
        compose.onNodeWithText("Text only").performClick()
        capture("02-mode-menu")
    }
}
