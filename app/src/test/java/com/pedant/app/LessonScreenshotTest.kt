package com.pedant.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws the Lessons page and a lesson's pages in French to PNG files in
 * build/outputs/roborazzi/lessons (when run with -Proborazzi.test.record=true, as the quiz-tests job
 * in android.yml does). Not compared against anything: they're there to be looked at.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class LessonScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val app get() = RuntimeEnvironment.getApplication()
    private val french get() = LANGUAGES.first { it.code == "fr" }

    private fun draw(name: String, vm: AppViewModel) {
        compose.setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) {
                    when (vm.screen) {
                        Screen.Lessons -> LessonsScreen(vm)
                        else -> vm.lessonRun?.let { LessonScreen(vm, it) }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/lessons/$name.png")
    }

    /** French [lessonId] on its page of the [pick]ed kind. */
    private fun run(vm: AppViewModel, lessonId: String, pick: (List<LessonStep>) -> Int): AppViewModel.LessonRun {
        val lesson = checkNotNull(Lessons.find(lessonId))
        val steps = LessonMaker.steps(lesson, french, checkNotNull(Lessons.texts(app, "fr")), Lessons.texts(app, "en"))
        return AppViewModel.LessonRun(french, lesson, steps, pick(steps))
    }

    private fun refWords(phrase: String) = wordsOf(phrase).map { RefWord(it, listOf("a")) }

    @Test
    fun lessons() {
        val vm = AppViewModel(app)
        vm.showLessonsForTest(french, setOf("hello", "goodbye", "formal-informal", "please-thanks"))
        draw("01-lessons", vm)
    }

    @Test
    fun wordByWord() {
        val vm = AppViewModel(app)
        val r = run(vm, "name") { steps -> steps.indexOfFirst { (it as? LessonStep.Learn)?.item?.register == Register.Formal } }
        val item = (r.step as LessonStep.Learn).item
        vm.showLessonForTest(
            r,
            AppViewModel.Learning(
                item, item.forms, AppViewModel.LearnStage.Words, item.forms.map(::refWords), position = 2,
                fails = 2, heard = "apəle", note = "Not quite (sounds 42%). Listen and try again.",
            ),
        )
        draw("02-word-by-word-formal", vm)
    }

    @Test
    fun gendered() {
        val vm = AppViewModel(app)
        val r = run(vm, "pleased") { 1 }
        val item = (r.step as LessonStep.Learn).item
        val result = QuizSamples.result(item.forms[1])
        vm.showLessonForTest(
            r,
            AppViewModel.Learning(item, item.forms, AppViewModel.LearnStage.Learned, item.forms.map(::refWords), result = result, resultForm = item.forms[1]),
        )
        draw("03-gendered-right", vm)
    }

    @Test
    fun yours() {
        val vm = AppViewModel(app)
        val r = run(vm, "name") { 1 }
        val item = (r.step as LessonStep.Learn).item
        vm.showLessonForTest(r, AppViewModel.Learning(item, item.forms, AppViewModel.LearnStage.Yours))
        draw("04-make-it-yours", vm)
    }

    @Test
    fun exercise() {
        val vm = AppViewModel(app)
        val r = run(vm, "formal-informal") { steps -> steps.indexOfFirst { (it as? LessonStep.Exercise)?.question?.kind == QuizKind.Register } }
        draw("05-formal-or-casual", vm.also { it.showLessonForTest(r) })
    }

    @Test
    fun match() {
        val vm = AppViewModel(app)
        val r = run(vm, "answering") { steps -> steps.indexOfFirst { (it as? LessonStep.Exercise)?.question is MatchQuestion } }
        draw("06-match", vm.also { it.showLessonForTest(r) })
    }

    @Test
    fun recallWrong() {
        val vm = AppViewModel(app)
        val r = run(vm, "hello") { steps -> steps.indexOfLast { it is LessonStep.Recall } }
        vm.showLessonForTest(r, recalled = AppViewModel.Recalled(false, "bonne nuit", QuizSamples.result("Bonne nuit.", wrong = setOf(1)), "Bonne nuit."))
        draw("07-quiz-wrong", vm)
    }

    @Test
    fun done() {
        val vm = AppViewModel(app)
        val r = run(vm, "hello") { it.size }
        draw("08-done", vm.also { it.showLessonForTest(r) })
    }

    @Test
    fun opening() {
        val vm = AppViewModel(app)
        draw("09-opening", vm.also { it.showLessonForTest(run(vm, "hello") { 0 }) })
    }

    @Test
    fun tourOpening() {
        val vm = AppViewModel(app)
        draw("10-tour-opening", vm.also { it.showLessonForTest(run(vm, "intro") { 0 }) })
    }

    @Test
    fun tourPhrase() {
        val vm = AppViewModel(app)
        val r = run(vm, "intro") { 1 }
        val item = (r.step as LessonStep.Learn).item
        vm.showLessonForTest(r, AppViewModel.Learning(item, item.forms, AppViewModel.LearnStage.Whole, item.forms.map(::refWords)))
        draw("11-tour-phrase", vm)
    }

    @Test
    fun tourDone() {
        val vm = AppViewModel(app)
        draw("12-tour-done", vm.also { it.showLessonForTest(run(vm, "intro") { it.size }) })
    }
}
