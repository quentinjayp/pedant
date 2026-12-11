package com.pedant.app

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer

/**
 * A CTC model's scores for a recording: for every frame (20 ms for ZIPA), the log probability of
 * each of its [symbols]. Symbol 0 is the blank. This is what goodness of pronunciation is computed
 * from; sherpa-onnx keeps it to itself and returns only [greedy]'s result.
 */
class FrameScores(val logProbs: Array<FloatArray>, val symbols: List<String>) {
    /**
     * The symbols heard, as sherpa-onnx's greedy search reads them: each frame's most likely symbol,
     * repeats in a row counted once, blanks dropped. "▁" (between words) becomes a space, as
     * sherpa-onnx's symbol table does; callers that trim drop it.
     */
    fun greedy(): List<String> {
        val out = mutableListOf<String>()
        var previous = -1
        for (frame in logProbs) {
            var best = 0
            for (i in 1 until frame.size) if (frame[i] > frame[best]) best = i
            if (best != 0 && best != previous) out += symbols[best].let { if (it.startsWith("▁")) " " + it.substring(1) else it }
            previous = best
        }
        return out
    }
}

/** How many insertions, deletions and substitutions turn [a] into [b]. */
fun <T> editDistance(a: List<T>, b: List<T>): Int {
    var previous = IntArray(b.size + 1) { it }
    for (i in a.indices) {
        val current = IntArray(b.size + 1)
        current[0] = i + 1
        for (j in b.indices) current[j + 1] = minOf(previous[j + 1] + 1, current[j] + 1, previous[j] + if (a[i] == b[j]) 0 else 1)
        previous = current
    }
    return previous[b.size]
}

/**
 * ZIPA run with ONNX Runtime directly, for its [FrameScores]. Takes the features sherpa-onnx makes
 * for it ([Fbank], audio resampled to 16 kHz by [Resampler]), so the symbols it hears are the same.
 * Threads and memory as for the other speech models: 2 threads, ONNX Runtime's memory pool off.
 */
class ZipaModel(model: File, tokens: File) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession = OrtSession.SessionOptions().use { options ->
        options.setIntraOpNumThreads(2)
        options.setCPUArenaAllocator(false)
        options.setMemoryPatternOptimization(false)
        env.createSession(model.path, options)
    }
    val symbols: List<String> = readTokens(tokens)
    private val fbank = Fbank()

    /** ZIPA's scores for [samples] (in [-1, 1]) at [sampleRate]. */
    fun scores(samples: FloatArray, sampleRate: Int): FrameScores {
        val audio = if (sampleRate == RATE) samples else Resampler.resample(samples, sampleRate, RATE)
        val features = fbank.compute(audio)
        val frames = features.size
        val flat = FloatBuffer.allocate(frames * BINS)
        features.forEach { flat.put(it) }
        flat.rewind()
        OnnxTensor.createTensor(env, flat, longArrayOf(1, frames.toLong(), BINS.toLong())).use { x ->
            OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(frames.toLong())), longArrayOf(1)).use { lengths ->
                session.run(mapOf("x" to x, "x_lens" to lengths)).use { result ->
                    val logProbs = result[0] as OnnxTensor
                    val length = ((result[1] as OnnxTensor).longBuffer.get(0)).toInt()
                    val width = logProbs.info.shape[2].toInt()
                    val data = logProbs.floatBuffer
                    return FrameScores(Array(length) { t -> FloatArray(width) { data.get(t * width + it) } }, symbols)
                }
            }
        }
    }

    override fun close() = session.close()

    companion object {
        private const val RATE = 16_000
        private const val BINS = 80

        /** A sherpa-onnx tokens file ("symbol id" on each line) as a list indexed by id. */
        fun readTokens(file: File): List<String> {
            val byId = file.readLines().filter { it.isNotBlank() }.associate { line ->
                val at = line.lastIndexOf(' ')
                line.substring(at + 1).trim().toInt() to line.substring(0, at)
            }
            return List((byId.keys.maxOrNull() ?: -1) + 1) { byId[it] ?: "" }
        }
    }
}

/**
 * Omnilingual's speech recognizer run with ONNX Runtime directly, for its [FrameScores]: for every
 * 20 ms frame, the log probability of each of its 9,812 letters and other symbols (symbol 0 the
 * blank). It reads the audio as sherpa-onnx gives it: resampled to 16 kHz by [Resampler], then
 * scaled to a mean of 0 and a variance of 1. The model gives raw scores (logits), turned into log
 * probabilities here; the most likely symbol in each frame is the same either way.
 */
class OmnilingualModel(model: File, tokens: File) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession = OrtSession.SessionOptions().use { options ->
        options.setIntraOpNumThreads(2)
        options.setCPUArenaAllocator(false)
        options.setMemoryPatternOptimization(false)
        env.createSession(model.path, options)
    }
    val symbols: List<String> = ZipaModel.readTokens(tokens)

    /** Omnilingual's scores for [samples] (in [-1, 1]) at [sampleRate]. */
    fun scores(samples: FloatArray, sampleRate: Int): FrameScores {
        val audio = if (sampleRate == 16_000) samples.copyOf() else Resampler.resample(samples, sampleRate, 16_000)
        var sum = 0f
        for (x in audio) sum += x
        val mean = sum / audio.size
        var squares = 0f
        for (x in audio) squares += (x - mean) * (x - mean)
        val scale = 1f / kotlin.math.sqrt(maxOf(squares / audio.size, 0f) + 1e-5f)
        for (i in audio.indices) audio[i] = (audio[i] - mean) * scale
        OnnxTensor.createTensor(env, FloatBuffer.wrap(audio), longArrayOf(1, audio.size.toLong())).use { x ->
            session.run(mapOf("x" to x)).use { result ->
                val logits = result[0] as OnnxTensor
                val shape = logits.info.shape
                val frames = shape[1].toInt()
                val width = shape[2].toInt()
                val data = logits.floatBuffer
                return FrameScores(Array(frames) { t -> logSoftmax(FloatArray(width) { data.get(t * width + it) }) }, symbols)
            }
        }
    }

    /** The text Omnilingual heard, as sherpa-onnx writes it. */
    fun text(scores: FrameScores): String = scores.greedy().joinToString("").trim()

    override fun close() = session.close()

    private fun logSoftmax(row: FloatArray): FloatArray {
        val top = row.max()
        var total = 0.0
        for (v in row) total += kotlin.math.exp((v - top).toDouble())
        val shift = top + kotlin.math.ln(total).toFloat()
        for (i in row.indices) row[i] -= shift
        return row
    }
}

