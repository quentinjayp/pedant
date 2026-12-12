package com.pedant.app

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

/** The lessons: their data (assets/lessons.json and each language's phrases), how a lesson is made of it, and quiz answers. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LessonsTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun load() {
        loadLanguages(context)
        Lessons.load(context)
    }

    private fun lang(code: String) = LANGUAGES.first { it.code == code }
    private fun texts(code: String) = checkNotNull(Lessons.texts(context, code)) { "no lessons/$code.json" }

    @Test
    fun theSourceHangsTogether() {
        val ids = Lessons.all.filterNot { it.tour }.flatMap { l -> l.phrases.map { it.id } }
        assertEquals("each phrase once", ids.size, ids.toSet().size)
        val tour = Lessons.all.single { it.tour }
        assertTrue("the tour is the first lesson", Lessons.all.first() == tour)
        assertTrue("the tour's phrases are taught in other lessons", tour.phrases.all { it.id in ids })
        for (lesson in Lessons.all) assertTrue("${lesson.id} says what it teaches", lesson.about.isNotBlank())
        for (lesson in Lessons.all) {
            assertTrue("${lesson.id} has a quiz", lesson.quiz.isNotEmpty())
            for (p in lesson.quiz) assertTrue("${lesson.id}: ${p.prompt}", p.answers.isNotEmpty() && p.answers.all { it in ids })
            for (p in lesson.phrases) assertTrue("${p.id}'s replies", p.replies.all { it in ids })
        }
    }

    @Test
    fun everyLanguageLearnedHasEveryPhrase() {
        for (lang in LANGUAGES.filter { it.bands.isNotEmpty() }) {
            val texts = texts(lang.code)
            for (lesson in Lessons.offered(lang)) for (p in lesson.phrases) {
                val where = "${lang.code} ${p.id}"
                val registers = texts.registers(p.id)
                assertTrue("$where is there", registers.isNotEmpty())
                if (p.addressed && lang.formal) {
                    assertEquals("$where has a formal and a casual form", setOf(Register.Formal, Register.Casual), registers.toSet())
                    assertFalse("$where: the two differ", texts.forms(p.id, Register.Formal) == texts.forms(p.id, Register.Casual))
                }
                for (r in registers) {
                    val forms = checkNotNull(texts.forms(p.id, r))
                    assertTrue("$where: two forms only in a gendered language", forms.size == 1 || (forms.size == 2 && lang.gendered))
                    assertTrue("$where: a personal phrase has its gap", p.personal == null || forms.all { '…' in it })
                }
            }
        }
    }

    @Test
    fun aLanguageWithoutAFormalYouSkipsTheFormalLesson() {
        assertTrue(Lessons.offered(lang("fr")).any { it.formalOnly })
        assertFalse(Lessons.offered(lang("sv")).any { it.formalOnly })
        val sv = Lessons.offered(lang("sv"))
        assertEquals("the lesson after the first skips it", "please-thanks", Lessons.next(lang("sv"), sv.first { it.id == "goodbye" })?.id)
    }

    @Test
    fun aPhraseSaidToSomeoneIsTaughtInBothRegistersCasualFirst() {
        val name = checkNotNull(Lessons.find("name"))
        val items = LessonMaker.items(name, lang("fr"), texts("fr"), texts("en"))
        val asked = items.filter { it.phraseId == "whats-your-name" }
        assertEquals(listOf(Register.Casual, Register.Formal), asked.map { it.register })
        val mine = items.first { it.phraseId == "my-name-is" }
        assertNotNull("personal", mine.personal)
        assertEquals("its meaning is the own language's", "My name is …", mine.meaning)
        // Swedish has one "you": the phrase once.
        assertEquals(1, LessonMaker.items(name, lang("sv"), texts("sv"), texts("en")).count { it.phraseId == "whats-your-name" })
    }

    @Test
    fun aGenderedPhraseHasBothForms() {
        val pleased = checkNotNull(Lessons.find("pleased"))
        val item = LessonMaker.items(pleased, lang("fr"), texts("fr"), texts("en")).first { it.phraseId == "pleased-to-meet-you" }
        assertEquals(listOf("Enchanté.", "Enchantée."), item.forms)
    }

    @Test
    fun aLessonIsItsOpeningThenPhrasesThenExercisesThenQuiz() {
        val hello = checkNotNull(Lessons.find("hello"))
        val steps = LessonMaker.steps(hello, lang("fr"), texts("fr"), texts("en"), Random(1))
        val kinds = steps.map { it::class }
        assertEquals(LessonStep.Opening::class, kinds.first())
        assertEquals(kinds.sortedBy { listOf(LessonStep.Opening::class, LessonStep.Learn::class, LessonStep.Exercise::class, LessonStep.Recall::class).indexOf(it) }, kinds)
        // "Bonjour." is hello and good morning: taught once, with both meanings.
        assertEquals(hello.phrases.size - 1, steps.count { it is LessonStep.Learn })
        assertEquals("Hello. / Good morning.", steps.filterIsInstance<LessonStep.Learn>().single { it.item.forms == listOf("Bonjour.") }.item.meaning)
        assertTrue(steps.any { it is LessonStep.Exercise })
        assertEquals(hello.quiz.size, steps.count { it is LessonStep.Recall })
        val greeting = steps.filterIsInstance<LessonStep.Recall>().first()
        assertTrue("any of the lesson's greetings answers it", "Bonsoir." in greeting.answers)
    }

    @Test
    fun exercisesRepeatTheirKindsWithoutTheSameKindTwiceInARow() {
        val hello = checkNotNull(Lessons.find("hello"))
        val questions = LessonMaker.steps(hello, lang("fr"), texts("fr"), texts("en"), Random(1)).mapNotNull { (it as? LessonStep.Exercise)?.question }
        val kinds = questions.map { it.kind }
        assertTrue("more than one of a kind", kinds.groupingBy { it }.eachCount().values.any { it > 1 })
        assertTrue("never the same kind twice in a row", kinds.zipWithNext().none { (a, b) -> a == b })
    }

    @Test
    fun formalOrCasualIsAskedOnlyWithAFormalYou() {
        for (id in listOf("formal-informal", "name", "asking")) {
            val lesson = checkNotNull(Lessons.find(id))
            val steps = LessonMaker.steps(lesson, lang("fr"), texts("fr"), texts("en"))
            assertTrue("$id in French", steps.any { (it as? LessonStep.Exercise)?.question?.kind == QuizKind.Register })
        }
        val name = checkNotNull(Lessons.find("name"))
        assertFalse(LessonMaker.steps(name, lang("sv"), texts("sv"), texts("en")).any { (it as? LessonStep.Exercise)?.question?.kind == QuizKind.Register })
    }

    @Test
    fun exercisesHaveTheirRightAnswerAmongDistinctOptions() {
        for (lang in LANGUAGES.filter { it.bands.isNotEmpty() }) for (lesson in Lessons.offered(lang)) {
            val steps = LessonMaker.steps(lesson, lang, texts(lang.code), texts("en"))
            for (q in steps.mapNotNull { (it as? LessonStep.Exercise)?.question }) {
                if (q is ChoiceQuestion) {
                    assertTrue("${lang.code} ${lesson.id}", q.answer in q.options.indices)
                    assertEquals("${lang.code} ${lesson.id}: options differ", q.options.size, q.options.toSet().size)
                }
                if (q is MatchQuestion) assertEquals("${lang.code} ${lesson.id}", q.words.size, q.meanings.toSet().size)
            }
        }
    }

    @Test
    fun anAnswerIsGradedAgainstTheTaughtPhraseItsClosestTo() {
        val answers = listOf("Bonjour.", "Bonsoir.", "Salut !")
        assertEquals("Bonsoir.", LessonMaker.closest("bonsoir", answers))
        assertEquals("a recognizer's slip", "Bonjour.", LessonMaker.closest("bon jours", answers))
        assertNull("not one taught: Gemma judges it", LessonMaker.closest("coucou tout le monde", answers))
        assertNull("nothing heard", LessonMaker.closest("", answers))
        assertNull("a personal phrase's gap isn't an answer", LessonMaker.closest("je m'appelle", listOf("Je m'appelle …")))
    }

    @Test
    fun gemmasVerdictIsReadFromItsFirstWord() {
        assertTrue(LessonMaker.judged("YES"))
        assertTrue(LessonMaker.judged(" yes."))
        assertTrue(LessonMaker.judged("**YES**"))
        assertFalse(LessonMaker.judged("NO"))
        assertFalse(LessonMaker.judged("No, it's English."))
    }

    @Test
    fun progressIsKeptPerLanguage() {
        val progress = LessonProgress(context.getSharedPreferences("lessons-test", Context.MODE_PRIVATE))
        progress.markDone("fr", "hello")
        progress.markDone("fr", "goodbye")
        assertEquals(setOf("hello", "goodbye"), progress.done("fr"))
        assertTrue(progress.done("es").isEmpty())
        progress.place = LessonProgress.Place("fr", "name", 3)
        assertEquals(LessonProgress.Place("fr", "name", 3), progress.place)
        progress.place = null
        assertNull(progress.place)
    }

    /** Every two-form phrase is written with the man's form first, so its labels say which is which. */
    @Test
    fun twoFormsAreLabelled() {
        assertEquals(listOf("The speaker is a man or boy", "The speaker is a woman or girl"), LessonMaker.formLabels(listOf("Désolé.", "Désolée."), null))
        assertEquals(listOf("When addressing a man", "When addressing a woman"), LessonMaker.formLabels(listOf("A pan?", "A pani?"), Register.Formal))
        assertEquals(null, LessonMaker.formLabels(listOf("Bonjour."), null))
    }
}
