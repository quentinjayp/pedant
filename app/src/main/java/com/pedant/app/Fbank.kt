package com.pedant.app

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Kaldi's log mel filterbank, as sherpa-onnx computes it for ZIPA (kaldi-native-fbank, Apache-2.0):
 * 25 ms frames every 10 ms, a Povey window, pre-emphasis 0.97, DC offset removed, no dither, frames
 * centred on their 10 ms step (snip_edges off, the edges mirrored), 80 mel bands from 20 Hz to 400 Hz
 * below the Nyquist frequency, power spectrum, natural log floored at the float epsilon.
 * Samples are in [-1, 1] at 16 kHz.
 */
class Fbank(
    private val sampleRate: Int = 16_000,
    private val bins: Int = 80,
    lowFreq: Float = 20f,
    highFreq: Float = -400f,
) {
    private val shift = (sampleRate * 0.001f * 10f).toInt()
    private val length = (sampleRate * 0.001f * 25f).toInt()
    private val padded = Integer.highestOneBit(length - 1) shl 1
    private val window = FloatArray(length) { i ->
        (0.5 - 0.5 * cos(2 * PI / (length - 1) * i)).pow(0.85).toFloat()
    }
    private val fft = RealFft(padded)

    /** Each mel band's first FFT bin and weights. */
    private val banks: List<Pair<Int, FloatArray>> = run {
        val nyquist = 0.5f * sampleRate
        val high = if (highFreq > 0f) highFreq else nyquist + highFreq
        val binWidth = sampleRate.toFloat() / padded
        val melLow = mel(lowFreq)
        val delta = (mel(high) - melLow) / (bins + 1)
        List(bins) { bin ->
            val left = melLow + bin * delta
            val centre = melLow + (bin + 1) * delta
            val right = melLow + (bin + 2) * delta
            val weights = FloatArray(padded / 2)
            var first = -1
            var last = -1
            for (i in 0 until padded / 2) {
                val m = mel(binWidth * i)
                if (m > left && m < right) {
                    weights[i] = if (m <= centre) (m - left) / (centre - left) else (right - m) / (right - centre)
                    if (first == -1) first = i
                    last = i
                }
            }
            if (first == -1) 0 to FloatArray(0) else first to weights.copyOfRange(first, last + 1)
        }
    }

    /** The number of frames for [n] samples. */
    fun frames(n: Int): Int = (n + shift / 2) / shift

    /** The features of [samples]: one row of [bins] values for each 10 ms. */
    fun compute(samples: FloatArray): Array<FloatArray> {
        if (samples.isEmpty()) return emptyArray()
        val frame = FloatArray(padded)
        return Array(frames(samples.size)) { f ->
            frame.fill(0f)
            val start = shift * f + shift / 2 - length / 2
            for (s in 0 until length) {
                var i = s + start
                while (i < 0 || i >= samples.size) i = if (i < 0) -i - 1 else 2 * samples.size - 1 - i
                frame[s] = samples[i]
            }
            var sum = 0f
            for (s in 0 until length) sum += frame[s]
            val mean = sum / length
            for (s in 0 until length) frame[s] -= mean
            for (s in length - 1 downTo 1) frame[s] -= 0.97f * frame[s - 1]
            frame[0] -= 0.97f * frame[0]
            for (s in 0 until length) frame[s] *= window[s]
            val power = fft.power(frame)
            FloatArray(bins) { b ->
                val (first, weights) = banks[b]
                var energy = 0f
                for (k in weights.indices) energy += weights[k] * power[k + first]
                ln(max(energy, EPSILON))
            }
        }
    }

    private companion object {
        val EPSILON = Math.ulp(1f)
        fun mel(freq: Float) = 1127f * ln(1f + freq / 700f)
    }
}

/**
 * The power spectrum of a real signal of even length [n], bins 0 to n/2 − 1, computed in single
 * precision exactly as kaldi-native-fbank does it, with KissFFT (BSD-3-Clause; commit febd4ca):
 * the same twiddles, radices and order of float operations, so the features round the same way.
 */
private class RealFft(private val n: Int) {
    private val half = n / 2
    private val twRe = FloatArray(half)
    private val twIm = FloatArray(half)
    private val superRe = FloatArray(half / 2)
    private val superIm = FloatArray(half / 2)
    private val factors = mutableListOf<Int>()
    private val outRe = FloatArray(half)
    private val outIm = FloatArray(half)

    init {
        val pi = 3.141592653589793238462643383279502884197169399375105820974944
        for (i in 0 until half) {
            val phase = -2 * pi * i / half
            twRe[i] = cos(phase).toFloat(); twIm[i] = sin(phase).toFloat()
        }
        for (i in 0 until half / 2) {
            val phase = -3.14159265358979323846264338327 * ((i + 1).toDouble() / half + .5)
            superRe[i] = cos(phase).toFloat(); superIm[i] = sin(phase).toFloat()
        }
        var m = half
        var p = 4
        val floorSqrt = floor(kotlin.math.sqrt(m.toDouble()))
        do {
            while (m % p != 0) {
                p = when (p) { 4 -> 2; 2 -> 3; else -> p + 2 }
                if (p > floorSqrt) p = m
            }
            m /= p
            factors += p; factors += m
        } while (m > 1)
    }

    fun power(signal: FloatArray): FloatArray {
        // The real signal read as half as many complex values: even samples real, odd imaginary.
        work(0, signal, 0, 1, 0)
        val power = FloatArray(half)
        val dcR = outRe[0]; val dcI = outIm[0]
        power[0] = (dcR + dcI) * (dcR + dcI)
        for (k in 1..half / 2) {
            val pkR = outRe[k]; val pkI = outIm[k]
            val pnkR = outRe[half - k]; val pnkI = -outIm[half - k]
            val f1R = pkR + pnkR; val f1I = pkI + pnkI
            val f2R = pkR - pnkR; val f2I = pkI - pnkI
            val twR = f2R * superRe[k - 1] - f2I * superIm[k - 1]
            val twI = f2R * superIm[k - 1] + f2I * superRe[k - 1]
            val aR = (f1R + twR) * .5f; val aI = (f1I + twI) * .5f
            power[k] = aR * aR + aI * aI
            // At k = half/2 both write the same bin, and KissFFT keeps the second.
            val bR = (f1R - twR) * .5f; val bI = (twI - f1I) * .5f
            power[half - k] = bR * bR + bI * bI
        }
        return power
    }

    /** kf_work: the DFT of the complex input starting at [f] (step [stride]) into out[at...]. */
    private fun work(at: Int, signal: FloatArray, f: Int, stride: Int, factor: Int) {
        val p = factors[factor]
        val m = factors[factor + 1]
        if (m == 1) {
            var src = f
            for (k in 0 until p) {
                outRe[at + k] = signal[2 * src]; outIm[at + k] = signal[2 * src + 1]
                src += stride
            }
        } else {
            var src = f
            for (k in 0 until p) {
                work(at + k * m, signal, src, stride * p, factor + 2)
                src += stride
            }
        }
        when (p) {
            2 -> butterfly2(at, stride, m)
            4 -> butterfly4(at, stride, m)
            else -> error("radix $p not supported")
        }
    }

    private fun butterfly2(at: Int, stride: Int, m: Int) {
        var tw = 0
        for (k in 0 until m) {
            val a = at + k; val b = a + m
            val tR = outRe[b] * twRe[tw] - outIm[b] * twIm[tw]
            val tI = outRe[b] * twIm[tw] + outIm[b] * twRe[tw]
            tw += stride
            outRe[b] = outRe[a] - tR; outIm[b] = outIm[a] - tI
            outRe[a] += tR; outIm[a] += tI
        }
    }

    private fun butterfly4(at: Int, stride: Int, m: Int) {
        var tw1 = 0; var tw2 = 0; var tw3 = 0
        for (k in 0 until m) {
            val f0 = at + k; val f1 = f0 + m; val f2 = f0 + 2 * m; val f3 = f0 + 3 * m
            val s0R = outRe[f1] * twRe[tw1] - outIm[f1] * twIm[tw1]
            val s0I = outRe[f1] * twIm[tw1] + outIm[f1] * twRe[tw1]
            val s1R = outRe[f2] * twRe[tw2] - outIm[f2] * twIm[tw2]
            val s1I = outRe[f2] * twIm[tw2] + outIm[f2] * twRe[tw2]
            val s2R = outRe[f3] * twRe[tw3] - outIm[f3] * twIm[tw3]
            val s2I = outRe[f3] * twIm[tw3] + outIm[f3] * twRe[tw3]
            val s5R = outRe[f0] - s1R; val s5I = outIm[f0] - s1I
            outRe[f0] += s1R; outIm[f0] += s1I
            val s3R = s0R + s2R; val s3I = s0I + s2I
            val s4R = s0R - s2R; val s4I = s0I - s2I
            outRe[f2] = outRe[f0] - s3R; outIm[f2] = outIm[f0] - s3I
            tw1 += stride; tw2 += stride * 2; tw3 += stride * 3
            outRe[f0] += s3R; outIm[f0] += s3I
            outRe[f1] = s5R + s4I; outIm[f1] = s5I - s4R
            outRe[f3] = s5R - s4I; outIm[f3] = s5I + s4R
        }
    }
}

/**
 * Kaldi's windowed-sinc resampler (LinearResample), as sherpa-onnx uses it when audio isn't at the
 * model's rate: cutoff 0.99 × half the lower rate, 6 zero crossings, the whole signal at once.
 */
object Resampler {
    fun resample(samples: FloatArray, from: Int, to: Int): FloatArray {
        if (from == to) return samples
        val cutoff = 0.99f * 0.5f * min(from, to)
        val zeros = 6
        val base = gcd(from, to)
        val outUnit = to / base
        val inUnit = from / base
        val width = zeros / (2.0 * cutoff)
        val firsts = IntArray(outUnit)
        val weights = Array(outUnit) { i ->
            val t = i / to.toDouble()
            val minIndex = ceil((t - width) * from).toInt()
            val maxIndex = floor((t + width) * from).toInt()
            firsts[i] = minIndex
            FloatArray(maxIndex - minIndex + 1) { j ->
                filter(((minIndex + j) / from.toDouble() - t).toFloat(), cutoff, zeros) / from
            }
        }
        val tick = from.toLong() / base * to
        val ticksIn = tick / from
        val ticksOut = tick / to
        val interval = samples.size * ticksIn
        if (interval <= 0) return FloatArray(0)
        var last = interval / ticksOut
        if (last * ticksOut == interval) last--
        val count = (last + 1).toInt()
        return FloatArray(count) { out ->
            val unit = out / outUnit
            val wrapped = out % outUnit
            val first = unit.toLong() * inUnit + firsts[wrapped]
            val w = weights[wrapped]
            var sum = 0f
            for (k in w.indices) {
                val index = first + k
                if (index >= 0 && index < samples.size) sum += w[k] * samples[index.toInt()]
            }
            sum
        }
    }

    private fun filter(t: Float, cutoff: Float, zeros: Int): Float {
        // As Kaldi: each part rounded to a float before they're multiplied.
        val window = if (kotlin.math.abs(t) < zeros / (2.0 * cutoff)) (0.5 * (1 + cos(2 * PI * cutoff / zeros * t))).toFloat() else 0f
        val sinc = if (t != 0f) (sin(2 * PI * cutoff * t) / (PI * t)).toFloat() else 2f * cutoff
        return sinc * window
    }

    private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
}
