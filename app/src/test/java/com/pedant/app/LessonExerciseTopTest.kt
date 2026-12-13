package com.pedant.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A lesson's exercise is shown at the top of the screen with the tutor's line asking it, and the chat
 * above, which may hold its answers, is out of sight and can't be scrolled back to until it's answered.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class LessonExerciseTopTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun anExerciseIsAtTheTopWithTheAnswersOutOfSight() {
        val app = RuntimeEnvironment.getApplication()
        val vm = AppViewModel(app)
        val french = LANGUAGES.first { it.code == "fr" }
        val lesson = checkNotNull(Lessons.find("goodbye"))
        val steps = LessonMaker.steps(lesson, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en"))
        val at = steps.indexOfFirst { (it as? LessonStep.Exercise)?.question?.kind == QuizKind.Match }
        val earlier = List(8) { LessonLine.Tutor("Earlier line $it") } +
            listOf(LessonLine.Said("Have a nice day."), LessonLine.Tutor("Not quite. It's “See you tomorrow”."))
        vm.showLessonForTest(AppViewModel.LessonRun(french, lesson, steps, at), earlier + LessonLine.Tutor("Match each one with the one it goes with."))
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { vm.lessonRun?.let { LessonScreen(vm, it) } }
            }
        }
        compose.waitForIdle()
        fun shown(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().any { node ->
            node.boundsInRoot.height > 0 && node.boundsInRoot.bottom > 0 && node.boundsInRoot.top < compose.onRoot().fetchSemanticsNode().boundsInRoot.bottom
        }
        val ask = compose.onNodeWithText("Match each one with the one it goes with.").fetchSemanticsNode().boundsInRoot
        val density = compose.density.density
        // Just below the header (its title, progress bar and padding take about 150dp).
        assertTrue("the exercise's line is ${ask.top / density}dp down", ask.top / density < 250)
        assertTrue("the last answer is out of sight", !shown("Not quite. It's “See you tomorrow”."))
        // Scrolling down to see the chat above does nothing.
        compose.onRoot().performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertTrue("still out of sight after a swipe", !shown("Not quite. It's “See you tomorrow”."))
    }

    /** A question answered from memory is shown the same way, once the tutor has asked it. */
    @Test
    fun aRecallQuestionIsAtTheTopWithTheAnswersOutOfSight() {
        val app = RuntimeEnvironment.getApplication()
        val vm = AppViewModel(app)
        val french = LANGUAGES.first { it.code == "fr" }
        val lesson = checkNotNull(Lessons.find("goodbye"))
        val steps = LessonMaker.steps(lesson, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en"))
        val at = steps.indexOfFirst { it is LessonStep.Recall }
        val earlier = List(8) { LessonLine.Tutor("Earlier line $it") } + LessonLine.Said("Au revoir. = Goodbye.")
        vm.showLessonForTest(AppViewModel.LessonRun(french, lesson, steps, at), earlier + LessonLine.Tutor("From memory now, in French. Someone is leaving."))
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { vm.lessonRun?.let { LessonScreen(vm, it) } }
            }
        }
        compose.waitForIdle()
        val ask = compose.onNodeWithText("From memory now, in French. Someone is leaving.").fetchSemanticsNode().boundsInRoot
        assertTrue("the question is ${ask.top / compose.density.density}dp down", ask.top / compose.density.density < 250)
        assertTrue("the earlier answer is out of sight", compose.onAllNodesWithText("Au revoir. = Goodbye.").fetchSemanticsNodes().none { it.boundsInRoot.bottom > 0 && it.boundsInRoot.height > 0 })
    }
}
