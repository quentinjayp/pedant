package com.pedant.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import kotlin.math.roundToInt
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** In a lesson, dragging a word onto another in put it in order moves it there, as in the quiz. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class LessonDragTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun dragMovesAWordInALesson() = drag(drift = 0f)

    /** A finger held near a word's top edge that drifts up as it moves, as on a phone. */
    @Test
    fun dragMovesAWordWhenTheFingerDriftsUp() = drag(drift = 12f)

    private fun drag(drift: Float) {
        val app = RuntimeEnvironment.getApplication()
        val vm = AppViewModel(app)
        val french = LANGUAGES.first { it.code == "fr" }
        val lesson = checkNotNull(Lessons.find("goodbye"))
        val steps = LessonMaker.steps(lesson, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en"))
        val at = steps.indexOfFirst { (it as? LessonStep.Exercise)?.question?.kind == QuizKind.Order }
        val question = (steps[at] as LessonStep.Exercise).question as OrderQuestion
        vm.showLessonForTest(AppViewModel.LessonRun(french, lesson, steps, at), listOf(LessonLine.Tutor("Put the words in order.")))
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) { vm.lessonRun?.let { LessonScreen(vm, it) } }
            }
        }
        compose.waitForIdle()
        val start = question.start.map { question.words[it] }
        // Two different words next to each other at the start (a word can appear twice, in two cases).
        val i = (0 until start.size - 1).first { start[it] != start[it + 1] && compose.onAllNodesWithText(start[it]).fetchSemanticsNodes().size == 1 &&
            compose.onAllNodesWithText(start[it + 1]).fetchSemanticsNodes().size == 1 }
        val density = compose.density.density
        val a = compose.onNodeWithText(start[i]).fetchSemanticsNode().boundsInRoot
        val b = compose.onNodeWithText(start[i + 1]).fetchSemanticsNode().boundsInRoot
        // With drift, held near the tile's top edge: 4dp above the text, which has 10dp of tile above it.
        val y = if (drift == 0f) a.center.y else a.top - 4 * density
        val from = Offset(a.center.x, y)
        // The finger starts across, drifts up, then goes on across.
        val going = Offset(from.x + 20 * density, y)
        val up = Offset(going.x, y - drift * density)
        val to = Offset(b.center.x, up.y)
        fun line(a: Offset, b: Offset, n: Int) = (1..n).map { a + (b - a) * (it / n.toFloat()) }
        val path = line(from, going, 5) + line(going, up, 5) + line(up, to, 20)
        compose.onRoot().performTouchInput { down(from) }
        for (point in path) {
            compose.onRoot().performTouchInput { moveTo(point) }
            compose.waitForIdle()
        }
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
        // As drawn: the words line by line, left to right, once the finger is lifted (each word's own text, so "à" and
        // "À" are told apart).
        val expectedDrawn = start.toMutableList().also { it[i] = start[i + 1]; it[i + 1] = start[i] }
        val drawn = start.distinct().flatMap { w -> compose.onAllNodesWithText(w).fetchSemanticsNodes().map { w to it.boundsInRoot } }
            .sortedWith(compareBy({ it.second.top.roundToInt() }, { it.second.left })).map { it.first }
        assertEquals("the words as drawn", expectedDrawn, drawn)
        compose.onNodeWithText("Check").performClick()
        compose.waitForIdle()
        val answer = vm.lessonAnswer as QuizAnswer.Ordered
        val expected = start.toMutableList().also { it[i] = start[i + 1]; it[i + 1] = start[i] }
        assertNotEquals("the order didn't change", start, answer.order.map { question.words[it] })
        assertEquals(expected, answer.order.map { question.words[it] })
    }
}
