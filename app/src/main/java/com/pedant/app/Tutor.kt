package com.pedant.app

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File

/** One tutor answer, split into its labelled parts: the reply, its translation into the learner's own language, or a phrase to say. */
data class TutorTurn(
    val reply: String = "",
    val translation: String? = null,
    val say: String? = null,
)

/** Gemma 4 E4B: the tutor that talks with the learner, and translates and explains for them. */
class Tutor(context: Context, modelFile: File) {

    // The CPU loads faster and responds better than the GPU.
    private val engine: Engine = Engine(
        EngineConfig(
            modelPath = modelFile.path,
            // Four threads leave the phone's other cores free for the screen and the system.
            backend = Backend.CPU(threadCount = 4),
            // For hearing the learner's recordings (see [transcribe]).
            audioBackend = Backend.CPU(threadCount = 4),
            maxNumTokens = 2048,
            cacheDir = context.cacheDir.path,
        ),
    ).also { Profile.section("Gemma: load") { it.initialize() } }
    private var conversation: Conversation? = null

    /** One message in the main conversation: from the learner, or Gemma's answer. */
    data class Turn(val fromLearner: Boolean, val text: String)

    private val turns = mutableListOf<Turn>()

    /** The learner's own language in the conversation under way: what translations and explanations are in. */
    private var own: Language = LANGUAGES.first { it.code == DEFAULT_OWN }

    /** The conversation's band, which its translations follow too. */
    private var band: Band = Band.Basic

    /**
     * What has been said in the main conversation, in the language being learned only (no English
     * translations), so it can be picked up again later.
     */
    val history: List<Turn> get() = synchronized(turns) { turns.toList() }

    /**
     * Starts a new conversation. [earlier] (a saved opening, or a conversation being continued) is
     * given to Gemma as already said: as much of the most recent part as fits. [mood] is Gemma's
     * mood in it, if it has one (see [Instructions.moods]), and [twist] what goes wrong in it, if
     * anything (see [Scenario.drawTwist]).
     */
    fun startConversation(
        language: Language, scenario: Scenario, own: Language, band: Band,
        earlier: List<Turn> = emptyList(), mood: String? = null, twist: String? = null,
    ) {
        this.own = own
        this.band = band
        conversation?.close()
        conversation = null
        // A new language, band or own language translates differently: read again when it's wanted.
        dropTranslation()
        replyTranslating.drop()
        val kept = fitting(earlier.map { if (it.fromLearner) it else Turn(false, compact(it.text)) })
        synchronized(turns) {
            turns.clear()
            turns += kept
        }
        // Gemma reads the instructions (and what was said before) now, not on the first message.
        conversation = Profile.section("Gemma: read the conversation's instructions") {
            engine.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(Instructions.system(language, scenario, own, band, mood, twist)),
                    initialMessages = kept.map { if (it.fromLearner) Message.user(it.text) else Message.model(it.text) },
                    samplerConfig = SamplerConfig(topK = 40, topP = 0.95, temperature = 0.7),
                    prefillPrefaceOnInit = true,
                ),
            )
        }
    }

    /** The most recent [turns] that fit Gemma's memory, starting with one of the learner's. */
    private fun fitting(turns: List<Turn>): List<Turn> {
        var total = 0
        val kept = turns.asReversed().takeWhile { total += it.text.length; total <= HISTORY_CHARS }.asReversed()
        return kept.dropWhile { !it.fromLearner }
    }

    /** Gemma's answer reduced to its reply in the language being learned. */
    private fun compact(raw: String): String = "REPLY: ${parse(raw).reply}"

    /**
     * Streams the tutor's raw answer to [userText] as it is generated (cumulative text). Once the
     * answer is complete, the message and the reply are added to [history].
     */
    fun respond(userText: String): Flow<String> {
        val conv = checkNotNull(conversation) { "No conversation started" }
        val sb = StringBuilder()
        val timing = Timing("Gemma: reply")
        return conv.sendMessageAsync(Message.user(userText))
            .onStart { timing.start() }
            .map { chunk ->
                timing.wrote()
                sb.append(chunk.toString())
                sb.toString()
            }
            .onCompletion { error ->
                timing.done()
                if (error == null) synchronized(turns) {
                    turns += Turn(true, userText)
                    turns += Turn(false, compact(sb.toString()))
                }
            }
            // Gemma's work stays off the main thread; only the collector sees each step on it.
            .flowOn(Dispatchers.Default)
    }

    /**
     * Translates what the learner wants to say, in its own short conversation so the main one only
     * ever holds the language being learned. [onText] gets the answer as it is written.
     */
    suspend fun translate(language: Language, register: Register, said: String, onText: (String) -> Unit): String =
        askIn("Gemma: translate", Message.user(said), onText) { translation(language, register).clone() }

    /**
     * Instructions already read by Gemma, copied for each answer so it doesn't read them again each
     * time (they're long, with their examples). One is kept: different instructions replace it.
     * [name] is the reading's name in a profile.
     */
    private inner class Kept(private val name: String) {
        private var kept: Pair<String, Conversation>? = null

        @Synchronized
        fun get(instruction: String): Conversation = kept?.takeIf { it.first == instruction }?.second ?: run {
            kept?.second?.close()
            Profile.section(name) { engine.createConversation(oneOff(instruction, prefill = true)) }
                .also { kept = instruction to it }
        }

        /** Gives back the instructions' memory. */
        @Synchronized
        fun drop() {
            val had = kept != null
            kept?.second?.close()
            kept = null
            if (had) NativeMemory.giveBack()
        }
    }

    /** The translation instructions, kept: a new language, register or band replaces them. */
    private val translating = Kept("Gemma: read the translation instructions")

    private fun translation(language: Language, register: Register) =
        translating.get(Instructions.translate(language, register, own, band))

    /** Has Gemma read the translation instructions ahead, so the first translation doesn't wait for them. */
    suspend fun prepareTranslation(language: Language, register: Register) {
        withContext(oneAtATime) { translation(language, register) }
    }

    /** Gives back the translation instructions' memory, when nothing will be translated for now (Free talk). */
    fun dropTranslation() = translating.drop()

    /**
     * Translates Gemma's [reply] into the learner's own language, in a copy of the reply translation's
     * instructions, already read (as [translate] does), so the translation is never kept in the main
     * conversation. The copy saved about 1 s per reply, and next to no memory: a translation set up
     * fresh left as much behind until Gemma's next step. See [parseTranslation].
     */
    suspend fun translateReply(language: Language, reply: String, onText: (String) -> Unit): String =
        askIn("Gemma: translate the reply", Message.user(reply), onText) { replyTranslation(language).clone() }

    /**
     * The reply translation's instructions, kept as [translating] is for the learner's lines, in
     * every mode (Free talk's replies are translated too).
     */
    private val replyTranslating = Kept("Gemma: read the reply translation instructions")

    private fun replyTranslation(language: Language) = replyTranslating.get(Instructions.replyTranslate(language, own))

    /** Has Gemma read the reply translation's instructions ahead, so the first reply's translation doesn't wait for them. */
    suspend fun prepareReplyTranslation(language: Language) {
        withContext(oneAtATime) { replyTranslation(language) }
    }

    /** The one-off conversation in progress (a lookup or translation), so it can be stopped. */
    @Volatile private var lookupConversation: Conversation? = null

    /**
     * Looks up one [word] as used in [sentence], explained in [own] (the conversation's own language
     * unless given). Returns the raw answer; see [parseLookup].
     */
    suspend fun lookUp(language: Language, word: String, sentence: String, own: Language = this.own): String =
        ask("Gemma: look up a word", Instructions.lookup(language, own), "Word: $word\nSentence: $sentence")

    /** For the quiz: a word of [sentence] and wrong forms of it. Returns the raw answer; see [QuizMaker.parseForms]. */
    suspend fun quizForms(language: Language, own: Language, sentence: String): String =
        ask("Gemma: quiz forms", Instructions.quizForms(language, own), sentence)

    /** For the quiz: whether [meaning] is what [word] means in [sentence]. Returns the raw answer, YES or NO. */
    suspend fun quizMeaningCheck(language: Language, own: Language, word: String, sentence: String, meaning: String): String =
        ask("Gemma: check a quiz meaning", Instructions.quizMeaningCheck(language, own), "Word: $word\nSentence: $sentence\nMeaning: $meaning")

    /** For the quiz: words that look or sound like [word]. Returns the raw answer; see [QuizMaker.parseAlike]. */
    suspend fun quizAlike(language: Language, own: Language, word: String): String =
        ask("Gemma: quiz look-alikes", Instructions.quizAlike(language, own), word)

    /** For the quiz: the nouns of [sentence] and their articles. Returns the raw answer; see [QuizMaker.parseArticles]. */
    suspend fun quizArticles(language: Language, own: Language, sentence: String): String =
        ask("Gemma: quiz articles", Instructions.quizArticles(language, own), sentence)

    /**
     * For a lesson: what the learner said about themselves in [own] ([said]: "My name is Sam"),
     * translated into [language] as a Basic translation is. Returns the raw answer; see [parseSay].
     */
    suspend fun translateForLesson(language: Language, own: Language, said: String, onText: (String) -> Unit = {}): String =
        ask("Gemma: translate a lesson line", Instructions.translate(language, Register.Formal, own, Band.Basic), said, onText)

    /** For a lesson's quiz: whether [said] (in [language]) does [task]. Returns the raw answer; see [LessonMaker.judged]. */
    suspend fun judgeLessonAnswer(language: Language, own: Language, task: String, said: String): String =
        ask("Gemma: judge a lesson answer", Instructions.lessonJudge(language, own), "Task: $task\nWhat they said: $said")

    /** Explains every word of [sentence] at once. Returns the raw answer; see [parseSentenceLookup]. */
    suspend fun lookUpSentence(language: Language, sentence: String): String =
        ask("Gemma: look up a sentence", Instructions.sentenceLookup(language, own), sentence)

    /**
     * Asks a one-off question in its own short conversation, so the main one is left untouched.
     * Stops early if the coroutine is cancelled.
     */
    private suspend fun ask(name: String, instruction: String, question: String, onText: (String) -> Unit = {}): String =
        askIn(name, Message.user(question), onText) { engine.createConversation(oneOff(instruction)) }

    /**
     * What the learner said in [audio], written down by Gemma hearing the recording, in a one-off
     * conversation: in [language], or, when [mixed] (Free talk), in [language] with words of their
     * own language ([own]) written as said. For showing what the learner said; grading uses the
     * speech recognizer and ZIPA. See [parseTranscript].
     */
    suspend fun transcribe(audio: Audio, language: Language, own: Language = this.own, mixed: Boolean = false): String {
        val instruction = if (mixed) Instructions.transcribeMixed(language, own) else Instructions.transcribe(language)
        val message = Message.user(Contents.of(Content.AudioBytes(audio.wav()), Content.Text(instruction)))
        // A transcript stuck repeating itself is cut off well past anything the recording could hold.
        val limit = TRANSCRIPT_CHARS_PER_SECOND * audio.samples.size / audio.sampleRate + TRANSCRIPT_CHARS_EXTRA
        return parseTranscript(askIn("Gemma: transcribe", message, {}, limit) { engine.createConversation(heard()) })
    }

    /** A transcription's setup: no instructions (they come with the recording), always the likeliest next word. */
    private fun heard() = ConversationConfig(samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0))

    /** A one-off conversation's setup: [instruction], always the likeliest next word, read now if [prefill]. */
    private fun oneOff(instruction: String, prefill: Boolean = false) = ConversationConfig(
        systemInstruction = Contents.of(instruction),
        samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
        prefillPrefaceOnInit = prefill,
    )

    /**
     * Where one-off conversations (and the translation instructions) are set up and closed, one at
     * a time and in order, so a conversation is set up only once the last one has closed and two
     * are never in memory at once. Off the main thread, where it would hold up the screen and
     * touches, and apart from whoever asked: setting one up and closing it reserves and frees
     * memory, which can take seconds when the phone is short of it, and a lookup stopped for the
     * learner's tap shouldn't make the tap wait for that.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val oneAtATime = Dispatchers.Default.limitedParallelism(1)
    private val setup = CoroutineScope(SupervisorJob() + oneAtATime)

    /**
     * Sends [message] in the one-off conversation [make] sets up, which is closed afterwards.
     * [name] is the step's name in a profile. An answer longer than [limit] characters is stopped
     * there.
     */
    private suspend fun askIn(
        name: String, message: Message, onText: (String) -> Unit, limit: Int = Int.MAX_VALUE, make: () -> Conversation,
    ): String {
        val making = setup.async { Profile.section("Gemma: set up a one-off conversation") { make() } }
        val conv = try {
            making.await()
        } catch (e: CancellationException) {
            // Stopped while it was being set up: it's closed once it's ready, without waiting here.
            setup.launch {
                runCatching { making.await().close() }
                NativeMemory.giveBack()
            }
            throw e
        }
        lookupConversation = conv
        val timing = Timing(name)
        try {
            currentCoroutineContext().ensureActive()
            val answer = StringBuilder()
            timing.start()
            conv.sendMessageAsync(message).flowOn(Dispatchers.Default).takeWhile { answer.length <= limit }.collect {
                timing.wrote()
                answer.append(it.toString())
                onText(answer.toString())
            }
            if (answer.length > limit) conv.cancelProcess()
            return answer.toString()
        } catch (e: CancellationException) {
            conv.cancelProcess()
            throw e
        } finally {
            timing.done()
            lookupConversation = null
            setup.launch {
                Profile.section("Gemma: close a one-off conversation") { conv.close() }
                NativeMemory.giveBack()
            }
        }
    }

    /**
     * One answer's two blocks in a profile: [name] reading (until Gemma's first word) and writing
     * (until its last).
     */
    private class Timing(private val name: String) {
        private var reading: Int? = null
        private var writing: Int? = null

        fun start() {
            reading = Profile.begin("$name: reading")
        }

        fun wrote() {
            reading?.let { Profile.end("$name: reading", it) }
            reading = null
            if (writing == null) writing = Profile.begin("$name: writing")
        }

        fun done() {
            reading?.let { Profile.end("$name: reading", it) }
            writing?.let { Profile.end("$name: writing", it) }
            reading = null
            writing = null
        }
    }

    /** Stops the main conversation's reply in progress. */
    fun cancelGeneration() {
        conversation?.cancelProcess()
    }

    /** Stops a lookup in progress so the main conversation can use Gemma. */
    fun cancelLookup() {
        lookupConversation?.cancelProcess()
    }

    fun close() {
        // One-off conversations still being set up or closed are finished with first.
        runBlocking { checkNotNull(setup.coroutineContext[Job]).children.toList().joinAll() }
        conversation?.close()
        translating.drop()
        replyTranslating.drop()
        engine.close()
    }

    companion object {
        /**
         * How much earlier conversation Gemma is given, in characters: roughly half of its 2,048
         * tokens, leaving room for the instructions and the next reply.
         */
        private const val HISTORY_CHARS = 2500

        /**
         * Names the opening for these choices. The openings for English speakers ship with the app
         * (assets/openings.json, written by Claude); any other is written on the phone the first time
         * and saved under the same name.
         */
        fun openingKey(language: Language, scenario: Scenario, register: Register, own: Language, band: Band): String =
            "${language.code}-${own.code}-${scenario.id}-${register.name}-${band.name}"

        /** Splits a sentence lookup into word (lower case) → meaning. */
        fun parseSentenceLookup(raw: String): Map<String, String> =
            raw.lines().mapNotNull { line ->
                val parts = line.split('|').map { it.trim().trim('*', '-', '•').trim() }
                if (parts.size < 2 || parts[0].isEmpty() || parts[1].isEmpty()) null
                else parts[0].lowercase() to parts[1]
            }.toMap()


        /** The meaning from a single-word lookup answer. */
        fun parseLookup(raw: String): String? =
            raw.substringAfter("MEANING:", "").trim().lines().firstOrNull()?.trim()?.ifEmpty { null }

        private val LABELS = listOf("REPLY:", "TRANSLATION:", "SAY:")

        /** A short label at the start of an answer, however it's written ("САЙ:", "Spre:"). */
        private val LOOSE_LABEL = Regex("^[\\p{L}\\p{N}_]{1,10}\\s*:\\s*")

        /**
         * The phrase in a finished translation answer. Gemma sometimes writes the SAY: label another
         * way (E2B writes "САЙ:" in Russian and Ukrainian) or leaves it out. The answer is then taken
         * as the phrase, without a short label at its start. Only for finished answers: one still
         * being written would show the label's first letters as the phrase.
         */
        fun parseSay(raw: String): String = parse(raw).say ?: raw.trim().replace(LOOSE_LABEL, "").trim()

        /**
         * The translation in a finished answer to [translateReply]: the text after TRANSLATION:, or,
         * when the label is left out or written another way, the answer without a short label at
         * its start (E2B leaves it out often when the learner's own language isn't English).
         */
        fun parseTranslation(raw: String): String? =
            parse(raw).translation ?: raw.trim().replace(LOOSE_LABEL, "").trim().ifEmpty { null }

        /**
         * Text in brackets, with the space before it: Gemma's stage directions ("(soupir)",
         * "[Il sourit]"), which the voice would read out. One still open at the end counts too, so
         * a reply being written doesn't show it before it closes.
         */
        private val STAGE_DIRECTION = Regex("\\s*(\\([^()]*(\\)|$)|\\[[^\\[\\]]*(]|$))")

        /** [reply] without stage directions. */
        private fun withoutStageDirections(reply: String): String = reply.replace(STAGE_DIRECTION, "").trim()

        /**
         * The transcript in Gemma's answer to [transcribe]: without a short label at its start
         * ("Transcript:") or quotes around it.
         */
        fun parseTranscript(raw: String): String =
            raw.trim().replace(LOOSE_LABEL, "").trim().removeSurrounding("\"").removeSurrounding("“", "”").removeSurrounding("«", "»").trim()

        /** At most this many characters of transcript per second of recording, more than anyone says. */
        private const val TRANSCRIPT_CHARS_PER_SECOND = 40
        private const val TRANSCRIPT_CHARS_EXTRA = 100

        /**
         * Splits the raw answer into its labelled parts, the reply without stage directions. Works
         * on partial (streaming) text too.
         */
        fun parse(raw: String): TutorTurn {
            val found = LABELS.mapNotNull { label -> raw.indexOf(label).takeIf { it >= 0 }?.let { label to it } }
                .sortedBy { it.second }
            fun part(label: String): String? {
                val i = found.indexOfFirst { it.first == label }
                if (i < 0) return null
                val start = found[i].second + label.length
                val end = found.getOrNull(i + 1)?.second ?: raw.length
                return raw.substring(start, end).trim()
            }
            return TutorTurn(
                reply = withoutStageDirections(part("REPLY:") ?: ""),
                translation = part("TRANSLATION:")?.ifEmpty { null },
                say = part("SAY:")?.ifEmpty { null },
            )
        }
    }
}
