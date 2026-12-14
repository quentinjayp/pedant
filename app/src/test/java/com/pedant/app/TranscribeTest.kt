package com.pedant.app

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Gemma writing down what the learner said: the recording as it's sent, the instructions, and the answer read. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranscribeTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun load() {
        loadLanguages(context)
        Instructions.load(context)
    }

    @Test
    fun theRecordingIsA16BitMonoWav() {
        val wav = Audio(floatArrayOf(0f, 1f, -1f, 0.5f), 16_000).wav()
        val b = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(wav, 0, 4))
        assertEquals(wav.size - 8, b.getInt(4))
        assertEquals("WAVE", String(wav, 8, 4))
        assertEquals(1.toShort(), b.getShort(22)) // mono
        assertEquals(16_000, b.getInt(24))
        assertEquals(16.toShort(), b.getShort(34)) // bits
        assertEquals(8, b.getInt(40)) // 4 samples of 2 bytes
        assertEquals(listOf<Short>(0, 32767, -32767, 16383), (0 until 4).map { b.getShort(44 + 2 * it) })
    }

    @Test
    fun theInstructionsGiveTheRecognizersTranscriptToCorrect() {
        val french = LANGUAGES.first { it.code == "fr" }
        val english = LANGUAGES.first { it.code == "en" }
        val mixed = Instructions.transcribe(french, english, "je cherche la tran station", mixed = true)
        assertTrue(mixed, mixed.startsWith("The speaker is an English speaker learning French, and may mix English words into their French. "))
        assertTrue(mixed, mixed.contains("A speech recognizer heard this recording and wrote: \"je cherche la tran station\"\n"))
        assertTrue(mixed, mixed.endsWith("Write only the corrected transcript."))
        val own = Instructions.transcribe(english, english, "i want to by a car")
        assertTrue(own, own.startsWith("This is a recording of someone speaking English. A speech recognizer heard"))
    }

    @Test
    fun theTranscriptIsReadWithoutLabelOrQuotes() {
        assertEquals("Je voudrais a cup of tea, s'il vous plaît.", Tutor.parseTranscript("Transcript: \"Je voudrais a cup of tea, s'il vous plaît.\"\n"))
        assertEquals("Bonjour.", Tutor.parseTranscript("« Bonjour. »".replace("« ", "«").replace(" »", "»")))
        assertEquals("C'est bon.", Tutor.parseTranscript("  C'est bon.  "))
    }
}
