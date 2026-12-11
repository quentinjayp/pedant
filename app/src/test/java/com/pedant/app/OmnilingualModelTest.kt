package com.pedant.app

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Omnilingual run directly ([OmnilingualModel]) writes what sherpa-onnx writes, clip by clip,
 * apart from close calls (at most 3 characters in 100). Here the two run on different builds of
 * ONNX Runtime (the JVM package and sherpa-onnx's own), and Omnilingual's close calls move with the
 * build: run in Python with ONNX Runtime 1.32, it differed from sherpa-onnx on 3 of 4 clips too.
 * On the phone both share one copy of ONNX Runtime. Needs the model and
 * recordings that aren't in the repository, so it runs only where PEDANT_OMNILINGUAL_DIR
 * (model.int8.onnx, tokens.txt) and PEDANT_ZIPA_CLIPS (WAV files and omnilingual.json,
 * sherpa-onnx's text for each) are set, and is skipped elsewhere.
 */
class OmnilingualModelTest {

    private fun wav(file: File): Pair<FloatArray, Int> {
        val bytes = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        var rate = 0
        while (pos + 8 <= bytes.limit()) {
            val id = String(ByteArray(4) { bytes.get(pos + it) })
            val size = bytes.getInt(pos + 4)
            if (id == "fmt ") rate = bytes.getInt(pos + 12)
            if (id == "data") return FloatArray(size / 2) { bytes.getShort(pos + 8 + 2 * it) / 32768f } to rate
            pos += 8 + size + (size and 1)
        }
        error("no data in $file")
    }

    @Test
    fun writesWhatSherpaOnnxWrites() {
        val model = System.getenv("PEDANT_OMNILINGUAL_DIR")?.let(::File)
        val clips = System.getenv("PEDANT_ZIPA_CLIPS")?.let(::File)
        assumeTrue(model != null && clips != null && File(clips, "omnilingual.json").exists())
        val expected = Regex("\"([^\"]+\\.wav)\": \"((?:[^\"\\\\]|\\\\.)*)\"").findAll(File(clips, "omnilingual.json").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
        assertTrue(expected.isNotEmpty())
        OmnilingualModel(File(model, "model.int8.onnx"), File(model, "tokens.txt"), JvmOnnx).use { omni ->
            var edits = 0
            var total = 0
            for ((name, text) in expected) {
                val (samples, rate) = wav(File(clips, name))
                val heard = omni.text(omni.scores(samples, rate))
                if (heard != text) println("OMNIDIFF $name\n  sherpa $text\n  direct $heard")
                edits += distance(text, heard)
                total += text.length
            }
            println("Omnilingual direct vs sherpa-onnx: $edits characters differ of $total")
            assertTrue("$edits of $total characters differ", edits * 100 <= 3 * total)
        }
    }

    private fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val current = IntArray(b.length + 1)
            current[0] = i + 1
            for (j in b.indices) current[j + 1] = minOf(previous[j + 1] + 1, current[j] + 1, previous[j] + if (a[i] == b[j]) 0 else 1)
            previous = current
        }
        return previous[b.length]
    }
}
