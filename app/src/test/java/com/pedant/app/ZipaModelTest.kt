package com.pedant.app

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * ZIPA run directly ([ZipaModel]) hears what sherpa-onnx hears, clip by clip, including clips at
 * 22,050 Hz that both resample, apart from close calls that rounding moves (at most 1 sound in 100). Needs ZIPA and recordings that aren't in the repository, so it runs
 * only where PEDANT_ZIPA_DIR (model.int8.onnx, tokens.txt) and PEDANT_ZIPA_CLIPS (WAV files and
 * sherpa.json, sherpa-onnx's symbols for each) are set, and is skipped elsewhere.
 */
class ZipaModelTest {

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
    fun hearsWhatSherpaOnnxHears() {
        val model = System.getenv("PEDANT_ZIPA_DIR")?.let(::File)
        val clips = System.getenv("PEDANT_ZIPA_CLIPS")?.let(::File)
        assumeTrue(model != null && clips != null && File(clips, "sherpa.json").exists())
        val expected = Regex("\"([^\"]+\\.wav)\": \\[([^\\]]*)]").findAll(File(clips, "sherpa.json").readText())
            .associate { m -> m.groupValues[1] to Regex("\"((?:[^\"\\\\]|\\\\.)*)\"").findAll(m.groupValues[2]).map { it.groupValues[1] }.toList() }
        assertTrue(expected.isNotEmpty())
        ZipaModel(File(model, "model.int8.onnx"), File(model, "tokens.txt"), JvmOnnx).use { zipa ->
            var edits = 0
            var total = 0
            for ((name, sounds) in expected) {
                val (samples, rate) = wav(File(clips, name))
                val heard = zipa.scores(samples, rate).greedy().map { it.trim() }.filter { it.isNotEmpty() }
                if (heard != sounds) println("ZIPADIFF $name\n  sherpa ${sounds.joinToString("")}\n  direct ${heard.joinToString("")}")
                edits += distance(sounds, heard)
                total += sounds.size
            }
            println("ZIPA direct vs sherpa-onnx: $edits sounds differ of $total")
            // Rounding in the features moves close calls between two sounds, as it would between
            // sherpa-onnx on a phone and on a computer; anything beyond that is a bug.
            assertTrue("$edits of $total sounds differ", edits * 100 <= total)
        }
    }

    private fun distance(a: List<String>, b: List<String>): Int {
        var previous = IntArray(b.size + 1) { it }
        for (i in a.indices) {
            val current = IntArray(b.size + 1)
            current[0] = i + 1
            for (j in b.indices) current[j + 1] = minOf(previous[j + 1] + 1, current[j] + 1, previous[j] + if (a[i] == b[j]) 0 else 1)
            previous = current
        }
        return previous[b.size]
    }
}
