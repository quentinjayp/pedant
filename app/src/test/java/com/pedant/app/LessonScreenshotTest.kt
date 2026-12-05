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

    private fun tutor(text: String, play: String? = null) = LessonLine.Tutor(text, play)

    @Test
    fun lessons() {
        val vm = AppViewModel(app)
        vm.showLessonsForTest(french, setOf("hello", "goodbye", "formal-informal", "please-thanks"))
        draw("01-lessons", vm)
    }

    private val tourStart = listOf(
        LessonLine.Start("How lessons work"),
        LessonLine.Tutor("Lessons introduce a new word or phrase, one at a time."),
        LessonLine.Tutor("For example, “Hello” in French is:"),
        LessonLine.Phrase(listOf("Bonjour."), listOf("bɔ̃ʒuʁ"), null),
    )

    @Test
    fun tourHeld() {
        val vm = AppViewModel(app)
        val r = run(vm, "intro") { 1 }
        vm.showLessonForTest(r, tourStart, held = true)
        draw("02-tour-continue", vm)
    }

    @Test
    fun tourSay() {
        val vm = AppViewModel(app)
        val r = run(vm, "intro") { 1 }
        val item = (r.step as LessonStep.Learn).item
        vm.showLessonForTest(
            r,
            tourStart + listOf(
                tutor("Next, we'll have you say “Bonjour”, and we'll grade how well you can pronounce it. No worries if you get it wrong: practise as many times as you want."),
                LessonLine.Tip("Tap the talk button, say it, and tap again to stop; it also stops when you go quiet. To hear it again, tap Normal or Slow, or tap a word to hear just that word. The IPA and “sounds like” under it show how it's said."),
            ),
            AppViewModel.Learning(item, item.forms, AppViewModel.LearnStage.Whole, item.forms.map(::refWords)),
        )
        draw("03-tour-say", vm)
    }

    @Test
    fun tourTried() {
        val vm = AppViewModel(app)
        val r = run(vm, "intro") { 1 }
        val item = (r.step as LessonStep.Learn).item
        val result = QuizSamples.result("Bonjour.", wrong = setOf(0))
        vm.showLessonForTest(
            r,
            tourStart + listOf(
                tutor("Next, we'll have you say “Bonjour”, and we'll grade how well you can pronounce it. No worries if you get it wrong: practise as many times as you want."),
                LessonLine.Tried(ChatItem.Attempt("bonjou", "bɔʒu", result, "Bonjour.")),
                tutor("No worries: practise as many times as you want.", play = "Bonjour."),
                LessonLine.Tip("Words in green were heard right; words in red weren't. After 2 tries you can skip the phrase, or keep trying as long as you like."),
            ),
            AppViewModel.Learning(item, item.forms, AppViewModel.LearnStage.Whole, item.forms.map(::refWords), fails = 1),
        )
        draw("04-tour-tried", vm)
    }

    @Test
    fun opening() {
        val vm = AppViewModel(app)
        val r = run(vm, "hello") { 0 }
        vm.showLessonForTest(
            r,
            listOf(
                LessonLine.Start("Hello"),
                tutor(r.lesson.about),
                tutor("You'll learn 3 phrases: “Hello” or “Good morning”, “Good afternoon” and “Good evening”."),
                tutor("For each one, you'll hear it, then say it, and we'll grade how well you pronounce it. After that, 6 exercises to practise and 2 questions to answer from memory."),
            ),
        )
        draw("05-opening", vm)
    }

    @Test
    fun wordByWord() {
        val vm = AppViewModel(app)
        val r = run(vm, "name") { steps -> steps.indexOfFirst { (it as? LessonStep.Learn)?.item?.register == Register.Formal } }
        val item = (r.step as LessonStep.Learn).item
        val words = wordsOf(item.forms.first())
        vm.showLessonForTest(
            r,
            listOf(
                tutor("“${item.meaning.removeSuffix(".")}” in French is:"),
                LessonLine.Tip("Formal: to someone you don't know, or to be polite."),
                LessonLine.Phrase(item.forms, listOf("kɔmɑ̃ vu zapəle vu"), item.register),
                tutor("Let's take it word by word. Say “${words[0]}”.", play = words[0]),
                LessonLine.Said(words[0]),
                tutor("Good. Now say “${words[1]}”.", play = words[1]),
                LessonLine.Said("la"),
                tutor("Not quite: it sounded 42% right. Listen and try again.", play = words[1]),
            ),
            AppViewModel.Learning(item, item.forms, AppViewModel.LearnStage.Words, item.forms.map(::refWords), position = 1, fails = 2),
        )
        draw("06-word-by-word", vm)
    }

    @Test
    fun exercise() {
        val vm = AppViewModel(app)
        val r = run(vm, "formal-informal") { steps -> steps.indexOfFirst { (it as? LessonStep.Exercise)?.question?.kind == QuizKind.Register } }
        val q = (r.step as LessonStep.Exercise).question as ChoiceQuestion
        vm.showLessonForTest(r, listOf(tutor(q.shown + (q.hint?.let { " To say “$it”." } ?: ""))))
        draw("07-formal-or-casual", vm)
    }

    @Test
    fun match() {
        val vm = AppViewModel(app)
        val r = run(vm, "answering") { steps -> steps.indexOfFirst { (it as? LessonStep.Exercise)?.question is MatchQuestion } }
        vm.showLessonForTest(r, listOf(LessonLine.Said("Bonsoir."), tutor("Right."), tutor("Match each one with the one it goes with.")))
        draw("08-match", vm)
    }

    /** Not answered yet: the chat can't be scrolled, and the padlock shows. */
    @Test
    fun recallLocked() {
        val vm = AppViewModel(app)
        val r = run(vm, "hello") { steps -> steps.indexOfLast { it is LessonStep.Recall } }
        vm.showLessonForTest(
            r,
            listOf(
                tutor("Right."),
                tutor("From memory now, in French. ${(r.step as LessonStep.Recall).prompt.prompt}"),
            ),
        )
        draw("09-quiz", vm)
    }

    @Test
    fun recallWrong() {
        val vm = AppViewModel(app)
        val r = run(vm, "hello") { steps -> steps.indexOfLast { it is LessonStep.Recall } }
        val result = QuizSamples.result("Bonne nuit.", wrong = setOf(1))
        vm.showLessonForTest(
            r,
            listOf(
                tutor("From memory now, in French. ${(r.step as LessonStep.Recall).prompt.prompt}"),
                LessonLine.Tried(ChatItem.Attempt("bonne nuit", "bɔn nɥi", result, "Bonne nuit.")),
                tutor("Not quite. You could say “Bonsoir”. We'll come back to it at the end.", play = "Bonsoir."),
            ),
            recalled = true,
        )
        draw("10-quiz-wrong", vm)
    }

    @Test
    fun done() {
        val vm = AppViewModel(app)
        val r = run(vm, "hello") { it.size }
        val learned = r.steps.filterIsInstance<LessonStep.Learn>().map { it.item.forms to it.item.meaning }
        vm.showLessonForTest(r, listOf(tutor("Right."), tutor("That's the lesson done. Here's what you learned:"), LessonLine.Learned(learned)))
        draw("11-done", vm)
    }
}
