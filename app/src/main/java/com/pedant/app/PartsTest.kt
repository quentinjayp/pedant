package com.pedant.app

import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * A one-off test, run from Settings with debug mode on: each part of the app loaded on its own,
 * with the memory it adds and how long it takes, and Gemma's translation with and without the copy
 * of its read translation instructions, to see whether the copy saves Gemma reading them again.
 * Whatever the app had loaded is given back before it runs (by the caller) and loaded again after.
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
    private var last = Memory.now()

    /** The phrase Gemma translated last, for its reply. */
    private var phrase = ""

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
            // Alternated, so neither comes first every time.
            repeat(ROUNDS) { round ->
                translate(tutor, copied = true, round)
                translate(tutor, copied = false, round)
            }
            val (_, replying) = timed { tutor.respond(Instructions.said(phrase, Register.Formal)).collect {} }
            measure("Gemma: a reply", replying)
        } finally {
            tutor.close()
        }
        measure("Gemma: closed")

        // The speech parts twice: with ONNX Runtime's memory pool (as the app runs them), then without.
        speechParts("pool on", onnx = null)
        speechParts("pool off", onnx = OnnxSettings.noPool(context.cacheDir))
        note("Done.")
        lines.joinToString("\n")
    }

    /**
     * Piper, the speech recognizer and ZIPA, each loaded, used twice and given back, with ONNX
     * Runtime set up by [onnx] (null for its defaults); [label] names the pass in the report.
     */
    private suspend fun speechParts(label: String, onnx: OnnxSettings?) {
        note("Speech parts, $label:")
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

    /** Translates [SENTENCE], with or without the copy, noting when Gemma's first word came. */
    private suspend fun translate(tutor: Tutor, copied: Boolean, round: Int) {
        val start = SystemClock.elapsedRealtime()
        var first = 0L
        var during: Memory? = null
        val onText: (String) -> Unit = {
            if (first == 0L) {
                first = SystemClock.elapsedRealtime()
                during = Memory.now()
            }
        }
        val raw = if (copied) tutor.translate(language, Register.Formal, SENTENCE, onText)
        else tutor.translateUncopied(language, Register.Formal, SENTENCE, onText)
        val done = (SystemClock.elapsedRealtime() - start) / 1000.0
        if (copied) phrase = Tutor.parseSay(raw)
        val firstWord = if (first == 0L) "no words" else "first word after %.1f s".format((first - start) / 1000.0)
        val memory = during?.let { "; as it wrote, app ${it.rss} MB + ${it.swap} MB swapped" }.orEmpty()
        note("Gemma: translate ${if (copied) "with" else "without"} the copy, ${round + 1} of $ROUNDS: $firstWord, done in %.1f s$memory.".format(done))
        measure("  Afterwards")
    }

    companion object {
        /** What's translated: a line in the learner's own language (English, in the usual case). */
        private const val SENTENCE = "I would like a return ticket to the city centre for tomorrow morning, please."

        private const val ROUNDS = 2

        /** How long to wait after a step before measuring, so its memory has settled. */
        private const val SETTLE_MS = 1_000L
    }
}
