package com.pedant.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import kotlin.random.Random

/**
 * The Pre-A1 lessons: topics, their lessons, and each lesson's phrases and quiz, from
 * assets/lessons.json (the English source, written for Pedant), with each language's phrases in
 * assets/lessons/<code>.json. See docs/plans/pre-a1-lessons.md.
 */
data class LessonTopic(val id: String, val title: String, val lessons: List<Lesson>)

data class Lesson(
    val id: String,
    val title: String,
    /** What it teaches, on its opening page. */
    val about: String,
    /** The tour of how lessons work: tips at each stage. */
    val tour: Boolean,
    /** Only for a language with a formal "you" (languages.json's formal): the formal and casual greetings. */
    val formalOnly: Boolean,
    val phrases: List<LessonPhrase>,
    val quiz: List<LessonPrompt>,
)

data class LessonPhrase(
    val id: String,
    /** The English source. */
    val en: String,
    /** Said to someone ("What's your name?"): a formal and a casual form in a language with a formal "you". */
    val addressed: Boolean,
    /**
     * Something about the learner (their name, age, where they're from): what to say about
     * themselves, and they say their own version, which Gemma translates. Null for a fixed phrase.
     */
    val personal: String?,
    /** The register the phrase itself is in (the formal-and-casual lesson's greetings), if it's one. */
    val register: Register?,
    /** The phrases that answer it, by id. */
    val replies: List<String>,
)

/** A quiz question: a task to do from memory, and the phrases taught that do it, by id. */
data class LessonPrompt(val prompt: String, val answers: List<String>)

/** The lessons, read once from assets/lessons.json. */
object Lessons {
    lateinit var topics: List<LessonTopic>
        private set

    fun load(context: Context) {
        if (!::topics.isInitialized) topics = parse(context.assets.open("lessons.json").bufferedReader().use { it.readText() })
    }

    fun parse(json: String): List<LessonTopic> {
        val topics = JSONObject(json).getJSONArray("topics")
        return List(topics.length()) { t ->
            val topic = topics.getJSONObject(t)
            val lessons = topic.getJSONArray("lessons")
            LessonTopic(
                topic.getString("id"),
                topic.getString("title"),
                List(lessons.length()) { l ->
                    val lesson = lessons.getJSONObject(l)
                    val phrases = lesson.getJSONArray("phrases")
                    val quiz = lesson.getJSONArray("quiz")
                    Lesson(
                        lesson.getString("id"),
                        lesson.getString("title"),
                        lesson.optString("about"),
                        lesson.optBoolean("tour"),
                        lesson.optBoolean("formalLanguagesOnly"),
                        List(phrases.length()) { p ->
                            val o = phrases.getJSONObject(p)
                            LessonPhrase(
                                o.getString("id"),
                                o.getString("en"),
                                o.optBoolean("addressed"),
                                o.optString("personal").ifEmpty { null },
                                when (o.optString("register")) {
                                    "formal" -> Register.Formal
                                    "informal" -> Register.Casual
                                    else -> null
                                },
                                o.optJSONArray("replies").strings(),
                            )
                        },
                        List(quiz.length()) { q ->
                            val o = quiz.getJSONObject(q)
                            LessonPrompt(o.getString("prompt"), o.getJSONArray("answers").strings())
                        },
                    )
                },
            )
        }
    }

    /** All the lessons, in order. */
    val all: List<Lesson> get() = topics.flatMap { it.lessons }

    fun find(id: String): Lesson? = all.firstOrNull { it.id == id }

    /** The topic [lesson] is in. */
    fun topicOf(lesson: Lesson): LessonTopic? = topics.firstOrNull { lesson in it.lessons }

    /** The lessons [lang] has: all of them, but the formal-and-casual one only with a formal "you". */
    fun offered(lang: Language, lessons: List<Lesson> = all): List<Lesson> = lessons.filter { !it.formalOnly || lang.formal }

    /** The lesson after [lesson] for [lang], if there is one. */
    fun next(lang: Language, lesson: Lesson): Lesson? = offered(lang).let { list -> list.getOrNull(list.indexOf(lesson) + 1) }

    /** [code]'s phrases, or null if it has none (assets/lessons/<code>.json). */
    fun texts(context: Context, code: String): LessonTexts? = runCatching {
        LessonTexts.parse(context.assets.open("lessons/$code.json").bufferedReader().use { it.readText() })
    }.getOrNull()
}

/**
 * One language's lesson phrases, by id: each a text, or both forms of a gendered one (the speaker's
 * gender, "Enchanté" / "Enchantée"), and for a phrase said to someone in a language with a formal
 * "you", a form for each register.
 */
class LessonTexts(private val phrases: Map<String, Map<Register?, List<String>>>) {

    /** [id]'s forms in [register] (null: its only register), or null if it has none there. */
    fun forms(id: String, register: Register? = null): List<String>? {
        val byRegister = phrases[id] ?: return null
        return byRegister[register] ?: byRegister[null]
    }

    /** The registers [id] has its own forms in: Formal and Casual, or just null. */
    fun registers(id: String): List<Register?> = phrases[id]?.keys?.toList().orEmpty()

    /** Every form of [id], in every register. */
    fun allForms(id: String): List<String> = phrases[id]?.values?.flatten()?.distinct().orEmpty()

    /** [id] as a meaning: in [register] if it has one (else casual, as most speech is), with both forms of a gendered one. */
    fun meaning(id: String, register: Register?): String? =
        (forms(id, register) ?: forms(id, Register.Casual) ?: phrases[id]?.values?.firstOrNull())?.joinToString(" / ")

    companion object {
        fun parse(json: String): LessonTexts {
            val o = JSONObject(json)
            val phrases = o.getJSONObject("phrases")
            fun forms(v: Any): List<String> = when (v) {
                is JSONArray -> v.strings()
                else -> listOf(v.toString())
            }
            val map = phrases.keys().asSequence().associateWith { id ->
                when (val v = phrases.get(id)) {
                    is JSONObject -> mapOf<Register?, List<String>>(Register.Casual to forms(v.get("informal")), Register.Formal to forms(v.get("formal")))
                    else -> mapOf<Register?, List<String>>(null to forms(v))
                }
            }
            return LessonTexts(map)
        }
    }
}

/**
 * A phrase as a lesson teaches it: one register of it, with both [forms] when it has a form for
 * each gender, its [meaning] in the learner's own language, and, for a personal one, what to say
 * about themselves ([personal], "Which country are you from?"), in their own language, asked on its
 * own card without [meaning], the model.
 */
data class LessonItem(
    val phraseId: String,
    val register: Register?,
    val forms: List<String>,
    val meaning: String,
    val personal: String?,
)

/** What a lesson is made of, page by page. */
sealed interface LessonStep {
    /** What the lesson teaches and what's in it, before its first phrase. */
    data object Opening : LessonStep


    /** A phrase to learn: its meaning, then said whole. */
    data class Learn(val item: LessonItem) : LessonStep

    /** An exercise made of the lesson's phrases, answered as a quiz question is. */
    data class Exercise(val question: QuizQuestion) : LessonStep

    /** A quiz question: [prompt] from memory, done by any of [answers] (the taught phrases' forms) or anything Gemma accepts. */
    data class Recall(val prompt: LessonPrompt, val answers: List<String>, val again: Boolean = false) : LessonStep
}

object LessonMaker {

    /**
     * What tells a two-form phrase's forms apart, in order: who says it, in a gendered language (the
     * man's form first, as the phrases are written), or, for a formal phrase, who it's said to
     * (Polish's "pan" / "pani"). Null for a phrase with one form.
     */
    fun formLabels(forms: List<String>, register: Register?): List<String>? = when {
        forms.size != 2 -> null
        register == Register.Formal -> listOf("When addressing a man", "When addressing a woman")
        else -> listOf("The speaker is a man or boy", "The speaker is a woman or girl")
    }

    /**
     * [lesson]'s phrases for [lang] ([texts]), with their meanings from [own] (the English source if
     * the own language has no phrases): a phrase said to someone, in a language with a formal "you",
     * once for each register, casual first. Phrases that are the same in [lang] (French "Bonjour"
     * for both hello and good morning) are taught once, with both meanings.
     */
    fun items(lesson: Lesson, lang: Language, texts: LessonTexts, own: LessonTexts?): List<LessonItem> =
        lesson.phrases.flatMap { p ->
            val registers = if (lang.formal) texts.registers(p.id).sortedBy { it?.ordinal?.let { o -> -o } ?: 0 } else listOf(null)
            registers.mapNotNull { r ->
                val forms = texts.forms(p.id, r) ?: return@mapNotNull null
                val register = r ?: p.register
                val meaning = own?.meaning(p.id, register) ?: p.en
                LessonItem(p.id, register, forms, meaning, p.personal)
            }
        }
            .groupBy { it.register to it.forms }.values
            .map { same -> same.first().copy(meaning = same.map { it.meaning }.distinct().joinToString(" / ")) }

    /**
     * The exercises on [items], in the shapes courses use: hear a phrase and pick its meaning, pick
     * what was heard, match questions with their answers (or phrases with their meanings), put a
     * phrase's words in order, and (with a formal "you") which form to say to a friend. Each kind
     * is asked of several phrases where the lesson has them, and the kinds are mixed so the same
     * kind doesn't come twice in a row.
     */
    fun exercises(lesson: Lesson, lang: Language, items: List<LessonItem>, texts: LessonTexts, random: Random): List<QuizQuestion> {
        val fixed = items.filter { it.personal == null }
        val kinds = mutableListOf<MutableList<QuizQuestion>>()
        // Hear a phrase, pick its meaning: each phrase, up to MEANINGS of them.
        kinds += fixed.shuffled(random).take(MEANINGS).mapNotNull { item ->
            val others = fixed.map { it.meaning }.filter { it != item.meaning }.distinct().shuffled(random).take(CHOICES - 1)
            if (others.isEmpty()) null else QuizMaker.choice(QuizKind.PhraseMeaning, "", null, item.forms.first(), item.meaning, others, random)
        }.toMutableList()
        // Hear a phrase, pick it out from the others (numbers, days, months above all).
        kinds += fixed.shuffled(random).take(HEARD).mapNotNull { item ->
            val others = fixed.map { it.forms.first() }.filter { it != item.forms.first() }.distinct().shuffled(random).take(CHOICES - 1)
            if (others.size < MIN_HEARD_OTHERS) null else QuizMaker.choice(QuizKind.Heard, "", null, item.forms.first(), item.forms.first(), others, random)
        }.toMutableList()
        // Match questions with their answers, or else phrases with their meanings.
        val exchanges = lesson.phrases.flatMap { p ->
            p.replies.mapNotNull { r ->
                val q = texts.forms(p.id, Register.Casual)?.first() ?: return@mapNotNull null
                val a = texts.forms(r, Register.Casual)?.first() ?: return@mapNotNull null
                if ('…' in q || '…' in a) null else q to a
            }
        }.distinctBy { it.first }.distinctBy { it.second }.take(MATCH_PAIRS)
        val pairs = if (exchanges.size >= 2) exchanges else
            fixed.map { it.forms.first() to it.meaning }.distinctBy { it.first }.distinctBy { it.second }.shuffled(random).take(MATCH_PAIRS)
        if (pairs.size >= 2) {
            (1..20).map { pairs.indices.shuffled(random) }.firstOrNull { it != pairs.indices.toList() }?.let { order ->
                kinds += mutableListOf<QuizQuestion>(MatchQuestion(pairs.map { it.first }, pairs.map { it.second }, order))
            }
        }
        // Put a phrase's words in order: up to ORDERS phrases of more than one word.
        kinds += fixed.shuffled(random).mapNotNull { item ->
            QuizMaker.order(QuizSource(item.forms.first(), item.meaning), ORDER_WORDS, lang.capitalNouns, random)
        }.take(ORDERS).toMutableList()
        // To a friend, or to someone you don't know?
        if (lang.formal) {
            val byPhrase = items.groupBy { it.phraseId }.values.firstOrNull { forms -> forms.map { it.register }.toSet() == setOf(Register.Casual, Register.Formal) }
            val casual = byPhrase?.first { it.register == Register.Casual }
            val formal = byPhrase?.first { it.register == Register.Formal }
            if (casual != null && formal != null && casual.forms.first() != formal.forms.first()) {
                kinds += mutableListOf<QuizQuestion>(QuizMaker.choice(QuizKind.Register, "Which would you say to a friend?", casual.meaning, null, casual.forms.first(), listOf(formal.forms.first()), random))
            } else {
                // The formal-and-casual lesson: its phrases are each in one register.
                val c = items.filter { it.register == Register.Casual }.shuffled(random).firstOrNull()
                val f = items.filter { it.register == Register.Formal }.shuffled(random).firstOrNull()
                if (c != null && f != null) {
                    kinds += mutableListOf<QuizQuestion>(QuizMaker.choice(QuizKind.Register, "Which would you say to a friend?", null, null, c.forms.first(), listOf(f.forms.first()), random))
                }
            }
        }
        return mixed(kinds.filter { it.isNotEmpty() }, random)
    }

    /**
     * The questions of [kinds] (one list per kind) in one list: each time from the kind with the most
     * left that isn't the last one's (at random among equals), so the same kind comes twice in a row
     * only when nothing else is left.
     */
    private fun mixed(kinds: List<MutableList<QuizQuestion>>, random: Random): List<QuizQuestion> {
        val left = kinds.map { it.toMutableList() }.toMutableList()
        val out = mutableListOf<QuizQuestion>()
        var last: MutableList<QuizQuestion>? = null
        while (left.any { it.isNotEmpty() }) {
            val open = left.filter { it.isNotEmpty() }
            val choices = open.filter { it !== last }.ifEmpty { open }
            val most = choices.maxOf { it.size }
            val pick = choices.filter { it.size == most }.random(random)
            out += pick.removeAt(0)
            last = pick
        }
        return out
    }

    /** A lesson's pages: its opening, its phrases, then its exercises, then its quiz. */
    fun steps(lesson: Lesson, lang: Language, texts: LessonTexts, own: LessonTexts?, random: Random = Random(lesson.id.hashCode())): List<LessonStep> {
        val items = items(lesson, lang, texts, own)
        return listOf(LessonStep.Opening) +
            items.map { LessonStep.Learn(it) } +
            exercises(lesson, lang, items, texts, random).map { LessonStep.Exercise(it) } +
            lesson.quiz.map { prompt -> LessonStep.Recall(prompt, prompt.answers.flatMap { texts.allForms(it) }.distinct()) }
    }

    /** [text] for comparing what was said: lower case, without accents, punctuation or spacing. */
    private fun plain(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).filter { it.isLetterOrDigit() }

    /**
     * Of [answers], the one closest to what the speech recognizer heard ([transcript]), if it's
     * close enough to be the one meant; else null (an answer that wasn't taught).
     */
    fun closest(transcript: String, answers: List<String>): String? {
        val heard = plain(transcript)
        if (heard.isEmpty()) return null
        return answers.filter { '…' !in it }
            .map { it to similarity(heard, plain(it)) }
            .filter { it.second >= CLOSE_ENOUGH }
            .maxByOrNull { it.second }?.first
    }

    /** 1 for the same text, 0 for nothing alike: 1 - the edit distance over the longer length. */
    private fun similarity(a: String, b: String): Double {
        if (a.isEmpty() && b.isEmpty()) return 1.0
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return 1.0 - prev[b.length].toDouble() / maxOf(a.length, b.length)
    }

    /** Gemma's verdict on an answer not taught: whether it starts with YES. */
    fun judged(raw: String): Boolean = raw.trim().trimStart('*', '"', '\'').uppercase().startsWith("YES")

    private const val CHOICES = 4
    /** The most phrases asked "what does it mean?" in a lesson. */
    private const val MEANINGS = 4
    /** The most phrases asked "what did you hear?", each with at least [MIN_HEARD_OTHERS] others to pick from. */
    private const val HEARD = 2
    private const val MIN_HEARD_OTHERS = 2
    /** The most phrases put in order. */
    private const val ORDERS = 2
    private const val MATCH_PAIRS = 5
    /** The longest phrase put in order, in words. */
    private const val ORDER_WORDS = 8
    /** How alike what was heard and a taught answer must be (see [similarity]) to be graded as that answer. */
    const val CLOSE_ENOUGH = 0.6
}

/**
 * Which lessons are done, per language, and the lesson to continue: the last left unfinished (with
 * the page reached), or the next one after the last finished.
 */
class LessonProgress(private val prefs: SharedPreferences) {
    fun done(code: String): Set<String> = prefs.getStringSet("done-$code", emptySet()).orEmpty()

    fun markDone(code: String, lessonId: String) {
        prefs.edit().putStringSet("done-$code", done(code) + lessonId).apply()
    }

    /** The lesson to continue: language, lesson and page. */
    data class Place(val code: String, val lessonId: String, val position: Int)

    var place: Place?
        get() {
            val parts = prefs.getString("place", null)?.split(':') ?: return null
            if (parts.size != 3) return null
            return Place(parts[0], parts[1], parts[2].toIntOrNull() ?: 0)
        }
        set(value) {
            prefs.edit().apply { if (value == null) remove("place") else putString("place", "${value.code}:${value.lessonId}:${value.position}") }.apply()
        }

    /** Whether the tour of how lessons work has opened by itself, which it does once. */
    var tourShown: Boolean
        get() = prefs.getBoolean("tour-shown", false)
        set(value) = prefs.edit().putBoolean("tour-shown", value).apply()

    /** The language last chosen on the Lessons page. */
    var languageCode: String?
        get() = prefs.getString("language", null)
        set(value) = prefs.edit().putString("language", value).apply()
}
