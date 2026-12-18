package com.pedant.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
 * In a lesson, the learner's own words for a personal phrase can be edited for the rest of the
 * lesson, and deleted, as in Repeat word, on the phrase's own page; deleting them goes back to
 * saying something else.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class LessonYoursEditTest {

    @get:Rule
    val compose = createComposeRule()

    /** The card asking for the learner's own words, as a personal phrase's page shows it. */
    private val card = LessonLine.Yours("Say your name.", LessonLine.Yours.how("English", "French"))

    @Test
    fun ownWordsCanBeDeletedBeforeTheyreTried() {
        val app = RuntimeEnvironment.getApplication()
        val vm = AppViewModel(app)
        val french = LANGUAGES.first { it.code == "fr" }
        val (lesson, item) = Lessons.all.asSequence().flatMap { l ->
            LessonMaker.items(l, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en")).map { l to it }
        }.first { it.second.personal != null }
        val steps = LessonMaker.steps(lesson, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en"))
        val at = steps.indexOfFirst { (it as? LessonStep.Learn)?.item?.phraseId == item.phraseId }
        val chat = listOf(card, LessonLine.Said("my name is quenton"), LessonLine.Tutor("In French, that's:"))
        vm.showLessonForTest(
            AppViewModel.LessonRun(french, lesson, steps, at),
            chat,
            learning = AppViewModel.Learning(item, listOf("Je m'appelle Quenton."), AppViewModel.LearnStage.Whole),
            yours = 1,
        )
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { vm.lessonRun?.let { LessonScreen(vm, it) } }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Edit").assertExists()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals(listOf<LessonLine>(card), vm.lessonChat.toList())
        assertEquals(AppViewModel.LearnStage.Yours, vm.learning?.stage)
        assertFalse(vm.yoursEditable(1))
    }

    @Test
    fun ownWordsCanBeEditedLaterInTheLesson() {
        val app = RuntimeEnvironment.getApplication()
        val vm = AppViewModel(app)
        val french = LANGUAGES.first { it.code == "fr" }
        val (lesson, item) = Lessons.all.asSequence().flatMap { l ->
            LessonMaker.items(l, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en")).map { l to it }
        }.first { it.second.personal != null }
        val steps = LessonMaker.steps(lesson, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en"))
        val at = steps.indexOfFirst { (it as? LessonStep.Learn)?.item?.phraseId == item.phraseId }
        val chat = listOf(
            card,
            LessonLine.Said("my name is quenton"),
            LessonLine.Tutor("In French, that's:"),
            LessonLine.Phrase(listOf("Je m'appelle Quenton."), listOf(null), item.register),
        )
        vm.showLessonForTest(AppViewModel.LessonRun(french, lesson, steps, at + 1), chat, yours = 1, yoursPhrase = item.phraseId)
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { vm.lessonRun?.let { LessonScreen(vm, it) } }
            }
        }
        compose.waitForIdle()
        assertTrue(vm.yoursEditable(1))
        assertFalse(vm.yoursDeletable(1))
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Edit").assertExists()
        compose.onNodeWithText("Delete").assertDoesNotExist()
    }
}
