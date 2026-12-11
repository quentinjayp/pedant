package com.pedant.app

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app's filterbank gives the features sherpa-onnx's (kaldi-native-fbank's) gives ZIPA: checked
 * against tools/fbank_fixture.py's output for the same made-up signal.
 */
class FbankTest {

    private fun signal(n: Int = 20_800, rate: Int = 16_000): FloatArray {
        var state = 12345L
        return FloatArray(n) { i ->
            state = (state * 1103515245L + 12345L) and 0x7FFFFFFFL
            val noise = state / 2147483648.0 - 0.5
            val t = i.toDouble() / rate
            var x = 0.3 * sin(2 * PI * 220 * t) * (0.5 + 0.5 * sin(2 * PI * 3 * t))
            x += 0.1 * sin(2 * PI * 1830 * t) + 0.05 * noise
            x.toFloat()
        }
    }

    @Test
    fun matchesKaldiNativeFbank() {
        val json = javaClass.classLoader!!.getResource("fbank-fixture.json")!!.readText()
        val frames = Regex("\"frames\":(\\d+)").find(json)!!.groupValues[1].toInt()
        val rows = Regex("\"(\\d+)\":\\[([^\\]]*)]").findAll(json)
            .associate { it.groupValues[1].toInt() to it.groupValues[2].split(',').map(String::toFloat) }
        val mine = Fbank().compute(signal())
        assertEquals(frames, mine.size)
        var worst = 0f
        for ((i, expected) in rows) {
            assertEquals(80, expected.size)
            for (b in 0 until 80) worst = maxOf(worst, abs(mine[i][b] - expected[b]))
        }
        assertTrue("largest difference $worst", worst < 1e-4f)
    }

    @Test
    fun resamplingKeepsTheLengthAndATone() {
        val rate = 22_050
        val tone = FloatArray(rate) { sin(2 * PI * 440 * it / rate).toFloat() }
        val out = Resampler.resample(tone, rate, 16_000)
        assertTrue("${out.size} samples", abs(out.size - 16_000) <= 1)
        // Away from the edges, the tone comes out as the same tone at the new rate.
        for (i in 2_000 until 14_000 step 997) {
            assertEquals(sin(2 * PI * 440 * i / 16_000).toFloat(), out[i], 0.02f)
        }
    }
}
