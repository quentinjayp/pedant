package com.pedant.app

import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * A one-off test, run from Settings with debug mode on: each part of the app loaded and used as the
 * app uses it, with the memory it adds and how long it takes. Whatever the app had loaded is given
 * back before it runs (by the caller) and loaded again after.
 * [onLine] gets each line of the report as it's written.
 */
class PartsTest(
    private val context: Context,
    private val store: ModelStore,
    private val language: Language,
    private val own: Language,
    private val onLine: (String) -> Unit,
) {
    private val lines = mutableListOf<String>()
    private val onnx = OnnxSettings(context.cacheDir)
    private var last = Memory.now()

    /** The phrase Gemma translated last, for its reply. */
    private var phrase = ""

    /** The last reply of a few sentences, for the reply translation's comparison. */
    private var lastReply = ""

    /**
     * The app's memory: in memory (RSS), its own working memory within that, and swapped out; what
     * its native code (the models) has allocated, which memory freed but kept for reuse doesn't hide;
     * and the phone's available memory. MB.
     */
    data class Memory(val rss: Long, val anon: Long, val swap: Long, val allocated: Long, val phoneAvailable: Long) {
        val files: Long get() = rss - anon

        companion object {
            fun now(): Memory {
                val app = kilobytes(File("/proc/self/smaps_rollup"), "Rss:", "Anonymous:", "Swap:")
                val phone = kilobytes(File("/proc/meminfo"), "MemAvailable:")
                val allocated = Debug.getNativeHeapAllocatedSize() / (1024 * 1024)
                return Memory(app[0] / 1024, app[1] / 1024, app[2] / 1024, allocated, phone[0] / 1024)
            }

            private fun kilobytes(file: File, vararg fields: String): LongArray {
                val found = LongArray(fields.size)
                runCatching {
                    file.forEachLine { line ->
                        val parts = line.trim().split(SPACES)
                        val i = fields.indexOf(parts.firstOrNull())
                        if (i >= 0) found[i] = parts.getOrNull(1)?.toLongOrNull() ?: 0
                    }
                }
                return found
            }

            private val SPACES = Regex("\\s+")
        }
    }

    private fun note(text: String) {
        lines += text
        onLine(text)
    }

    /** Waits for [step] to settle, then notes what it changed since the last measurement. */
    private suspend fun measure(step: String, seconds: Double? = null) {
        delay(SETTLE_MS)
        val now = Memory.now()
        val took = seconds?.let { " (%.1f s)".format(it) }.orEmpty()
        note(
            "$step$took: allocated ${signed(now.allocated - last.allocated)} MB; " +
                "${signed(now.rss - last.rss)} MB in memory " +
                "(working ${signed(now.anon - last.anon)}, files ${signed(now.files - last.files)}), " +
                "${signed(now.swap - last.swap)} MB swapped. " +
                "App ${now.rss} MB + ${now.swap} MB swapped, ${now.allocated} MB allocated; " +
                "phone ${now.phoneAvailable} MB available.",
        )
        last = now
    }

    private fun signed(mb: Long) = if (mb >= 0) "+$mb" else "$mb"

    private inline fun <T> timed(block: () -> T): Pair<T, Double> {
        val start = SystemClock.elapsedRealtime()
        val result = block()
        return result to (SystemClock.elapsedRealtime() - start) / 1000.0
    }

    suspend fun run(): String = withContext(Dispatchers.Default) {
        note(
            "Pedant parts test: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}; " +
                "${store.gemma.title}; ${language.englishName}, from ${own.englishName}.",
        )
        measure("Start, with the app's models given back")

        val (tutor, loading) = timed { Tutor(context, checkNotNull(store.gemmaFile()) { "Gemma model file is missing" }) }
        try {
            measure("Gemma: load", loading)
            val (_, starting) = timed { tutor.startConversation(language, Scenario.None, own, Band.Basic) }
            measure("Gemma: read the conversation's instructions", starting)
            val (_, preparing) = timed { tutor.prepareTranslation(language, Register.Formal) }
            measure("Gemma: read the translation instructions, kept", preparing)
            repeat(ROUNDS) { round -> translate(tutor, round) }
            val (_, replying) = timed { tutor.respond(Instructions.said(phrase, Register.Formal)).collect {} }
            measure("Gemma: a reply", replying)
            // A reply of a few sentences, as the app makes one.
            replyPart(tutor)
            val (_, preparingReply) = timed { tutor.prepareReplyTranslation(language) }
            measure("Gemma: read the reply translation instructions, kept", preparingReply)
            repeat(ROUNDS) { round -> translateReply(tutor, round) }
            // The tap for the learner's English line.
            val (_, rereading) = timed { tutor.prepareTranslation(language, Register.Formal) }
            measure("Gemma: read the translation instructions again, kept", rereading)
            englishTap(tutor)
        } finally {
            tutor.close()
        }
        measure("Gemma: closed")

        speechParts()
        note("Done.")
        lines.joinToString("\n")
    }

    /**
     * A reply of a few sentences, made as the app makes one: at the Independent band, whose replies
     * run to several sentences, with Piper loaded and ZIPA given back for the reply (as in Repeat
     * word and Repeat phrase). Piper makes each sentence's audio as soon as Gemma has written it,
     * then Gemma translates the reply while Piper finishes. Nothing is played. The learner's next
     * tap follows: the speech recognizer and ZIPA loaded while they speak.
     */
    private suspend fun replyPart(tutor: Tutor) = coroutineScope {
        note("A reply of a few sentences:")
        val voice = store.installedVoice(language)
        if (voice == null) {
            note("No ${language.englishName} voice downloaded, so not measured.")
            return@coroutineScope
        }
        val tts = TextToSpeech(store, voice, language::espeakText, context.cacheDir, onnx)
        val zipa = SoundRecognizer(store, loadNow = true, onnx = onnx)
        try {
            measure("Piper and ZIPA loaded")
            zipa.release()
            measure("ZIPA given back for the reply")
            val (_, starting) = timed { tutor.startConversation(language, Scenario.None, own, Band.Independent) }
            measure("Gemma: read the conversation's instructions, at Independent", starting)

            val start = SystemClock.elapsedRealtime()
            fun seconds(at: Long) = (at - start) / 1000.0
            val sentences = Channel<String>(Channel.UNLIMITED)
            // Each sentence's audio, made as soon as it's written: when it started, and how long it took.
            val making = async(Dispatchers.Default) {
                buildList {
                    for (sentence in sentences) {
                        val began = SystemClock.elapsedRealtime()
                        val (_, took) = timed { tts.synthesize(sentence.trim()) }
                        add(seconds(began) to took)
                    }
                }
            }
            var reply = ""
            var handed = 0
            var first = 0L
            var peak = Memory.now()
            var sampled = 0L
            fun sample() {
                val now = SystemClock.elapsedRealtime()
                if (now - sampled < SAMPLE_MS) return
                sampled = now
                Memory.now().let { if (it.rss + it.swap > peak.rss + peak.swap) peak = it }
            }
            try {
                tutor.respond(Instructions.said(phrase.ifBlank { SENTENCE }, Register.Formal)).collect { raw ->
                    if (first == 0L) first = SystemClock.elapsedRealtime()
                    reply = Tutor.parse(raw).reply
                    val end = AppViewModel.finishedSentencesEnd(reply, handed)
                    if (end > handed) {
                        sentences.trySend(reply.substring(handed, end))
                        handed = end
                    }
                    sample()
                }
                if (handed < reply.length) reply.substring(handed).takeIf { r -> r.any { it.isLetterOrDigit() } }?.let { sentences.trySend(it) }
            } finally {
                sentences.close()
            }
            val written = SystemClock.elapsedRealtime()
            lastReply = reply
            // The reply's translation, while Piper finishes, as in the app.
            val translated = async(Dispatchers.Default) {
                tutor.translateReply(language, reply) { sample() }
                SystemClock.elapsedRealtime()
            }
            val made = making.await()
            val translatedAt = translated.await()
            note(
                "Gemma: the reply, ${made.size} pieces, ${reply.length} characters: first word after %.1f s, written by %.1f s; "
                    .format(if (first == 0L) 0.0 else seconds(first), seconds(written)) +
                    "translated by %.1f s.".format(seconds(translatedAt)),
            )
            made.forEachIndexed { i, (at, took) ->
                note("  Piper: piece ${i + 1} started at %.1f s, took %.1f s.".format(at, took))
            }
            note("  At its fullest: app ${peak.rss} MB + ${peak.swap} MB swapped, ${peak.allocated} MB allocated; phone ${peak.phoneAvailable} MB available.")
            measure("  Afterwards")

            // The learner's next tap: the speech recognizer and ZIPA load while they speak.
            val stt = SpeechToText(store, onnx = onnx)
            val tapped = SystemClock.elapsedRealtime()
            val sttReady = async(Dispatchers.Default) {
                stt.expectSpeech()
                stt.warm()
                SystemClock.elapsedRealtime()
            }
            val zipaReady = async(Dispatchers.Default) {
                zipa.warm()
                SystemClock.elapsedRealtime()
            }
            val sttAt = sttReady.await()
            val zipaAt = zipaReady.await()
            note(
                "  Next tap: speech recognizer loaded after %.1f s, ZIPA after %.1f s."
                    .format((sttAt - tapped) / 1000.0, (zipaAt - tapped) / 1000.0),
            )
            measure("  With the speech recognizer loaded")
            stt.release()
        } finally {
            zipa.release()
            tts.release()
        }
        measure("Piper and ZIPA given back")
    }

    /** Piper, the speech recognizer and ZIPA, each loaded, used twice and given back. */
    private suspend fun speechParts() {
        note("Speech parts:")
        val voice = store.installedVoice(language)
        val tts = voice?.let {
            val (made, took) = timed { TextToSpeech(store, it, language::espeakText, context.cacheDir, onnx) }
            measure("Piper: load the $it voice", took)
            made
        }
        var spoken: Audio? = null
        tts?.let {
            repeat(2) { time ->
                val (audio, took) = timed { it.synthesize(phrase.ifBlank { SENTENCE }) }
                measure("Piper: make the phrase's audio, ${time + 1} of 2", took)
                spoken = audio
            }
        }
        if (tts == null) note("Piper: no ${language.englishName} voice downloaded, so not measured.")

        val stt = SpeechToText(store, onnx = onnx)
        val (_, sttLoading) = timed {
            stt.expectSpeech()
            stt.warm()
        }
        measure("Speech recognizer: load", sttLoading)
        val (_, transcribing) = timed { stt.transcribe(FloatArray(SAMPLE_RATE * 3)) }
        measure("Speech recognizer: transcribe 3 s, and given back", transcribing)

        val (zipa, zipaLoading) = timed { SoundRecognizer(store, loadNow = true, onnx = onnx) }
        measure("ZIPA: load", zipaLoading)
        val heard = spoken ?: Audio(FloatArray(SAMPLE_RATE * 3), SAMPLE_RATE)
        repeat(2) { time ->
            val (_, hearing) = timed { zipa.sounds(heard) }
            measure("ZIPA: hear the phrase, ${time + 1} of 2", hearing)
        }
        zipa.release()
        measure("ZIPA: given back")

        tts?.let {
            it.release()
            measure("Piper: given back")
        }
    }

    /**
     * The learner's English line, from their tap to the phrase's expected sounds, with Piper loaded
     * and ZIPA given back (as after a reply). ZIPA loads once Gemma has written the translation,
     * while Piper reads the phrase. The learner is taken to speak for [SPEAKING_MS]; nothing is
     * played, but the phrase's reading takes as long as its audio.
     */
    private suspend fun englishTap(tutor: Tutor) = coroutineScope {
        note("The English line's tap:")
        val voice = store.installedVoice(language)
        if (voice == null) {
            note("No ${language.englishName} voice downloaded, so not measured.")
            return@coroutineScope
        }
        val tts = TextToSpeech(store, voice, language::espeakText, context.cacheDir, onnx)
        val zipa = SoundRecognizer(store, loadNow = false, onnx = onnx)
        try {
            measure("Piper loaded, ZIPA given back")
            val stt = SpeechToText(store, onnx = onnx)
            val tapped = SystemClock.elapsedRealtime()
            stt.expectSpeech()
            stt.warm()
            val sttAt = SystemClock.elapsedRealtime()
            delay((SPEAKING_MS - (sttAt - tapped)).coerceAtLeast(0))
            note("  Tap: speech recognizer loaded after %.1f s.".format((sttAt - tapped) / 1000.0))
            measure("  The learner has spoken")
            val (_, transcribing) = timed { stt.transcribe(FloatArray(SAMPLE_RATE * 3)) }
            measure("  Transcribed, and the speech recognizer given back", transcribing)

            val start = SystemClock.elapsedRealtime()
            var first = 0L
            val raw = tutor.translate(language, Register.Formal, SENTENCE) {
                if (first == 0L) first = SystemClock.elapsedRealtime()
            }
            val written = SystemClock.elapsedRealtime()
            note(
                "  Gemma: translate: first word after %.1f s, done in %.1f s."
                    .format(if (first == 0L) 0.0 else (first - start) / 1000.0, (written - start) / 1000.0),
            )
            measure("  Afterwards")

            // The phrase read out, and its expected sounds worked out as it's read.
            val reading = SystemClock.elapsedRealtime()
            val audio = tts.synthesize(Tutor.parseSay(raw).ifBlank { SENTENCE })
            val made = SystemClock.elapsedRealtime()
            val readFor = audio.samples.size * 1000L / audio.sampleRate
            val expected = async(Dispatchers.Default) {
                zipa.sounds(audio)
                SystemClock.elapsedRealtime()
            }
            delay(readFor)
            val readAt = SystemClock.elapsedRealtime()
            val expectedAt = expected.await()
            note(
                "  The phrase: audio made in %.1f s, read for %.1f s; expected sounds ready %.1f s after the reading began (%.1f s after it ended)."
                    .format((made - reading) / 1000.0, readFor / 1000.0, (expectedAt - reading) / 1000.0, ((expectedAt - readAt) / 1000.0).coerceAtLeast(0.0)),
            )
            measure("  Afterwards")
        } finally {
            zipa.release()
            tts.release()
        }
        measure("Piper and ZIPA given back")
    }

    /** Translates the last reply into the learner's own language. */
    private suspend fun translateReply(tutor: Tutor, round: Int) {
        val reply = lastReply.ifBlank { phrase }
        val start = SystemClock.elapsedRealtime()
        var first = 0L
        val onText: (String) -> Unit = { if (first == 0L) first = SystemClock.elapsedRealtime() }
        tutor.translateReply(language, reply, onText)
        val done = (SystemClock.elapsedRealtime() - start) / 1000.0
        val firstWord = if (first == 0L) "no words" else "first word after %.1f s".format((first - start) / 1000.0)
        note("Gemma: translate the reply, ${round + 1} of $ROUNDS: $firstWord, done in %.1f s.".format(done))
        measure("  Afterwards")
    }

    /** Translates [SENTENCE], noting when Gemma's first word came. */
    private suspend fun translate(tutor: Tutor, round: Int) {
        val start = SystemClock.elapsedRealtime()
        var first = 0L
        var during: Memory? = null
        val onText: (String) -> Unit = {
            if (first == 0L) {
                first = SystemClock.elapsedRealtime()
                during = Memory.now()
            }
        }
        val raw = tutor.translate(language, Register.Formal, SENTENCE, onText)
        val done = (SystemClock.elapsedRealtime() - start) / 1000.0
        phrase = Tutor.parseSay(raw)
        val firstWord = if (first == 0L) "no words" else "first word after %.1f s".format((first - start) / 1000.0)
        val memory = during?.let { "; as it wrote, app ${it.rss} MB + ${it.swap} MB swapped" }.orEmpty()
        note("Gemma: translate, ${round + 1} of $ROUNDS: $firstWord, done in %.1f s$memory.".format(done))
        measure("  Afterwards")
    }

    companion object {
        /** What's translated: a line in the learner's own language (English, in the usual case). */
        private const val SENTENCE = "I would like a return ticket to the city centre for tomorrow morning, please."

        private const val ROUNDS = 2

        /** How long the learner is taken to speak for, after their tap. */
        private const val SPEAKING_MS = 3_000L

        /** How often the app's memory is sampled while a reply is written, at most. */
        private const val SAMPLE_MS = 500L

        /** How long to wait after a step before measuring, so its memory has settled. */
        private const val SETTLE_MS = 1_000L
    }
}
