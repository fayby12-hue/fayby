package com.fayasin.voicechanger.audio

import kotlin.math.*

/** RBJ biquad filter (low-shelf / peaking / high-shelf / low-pass). */
class Biquad {
    private var b0 = 1.0; private var b1 = 0.0; private var b2 = 0.0
    private var a1 = 0.0; private var a2 = 0.0
    private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0

    fun setLowShelf(sampleRate: Int, freq: Double, gainDb: Double, q: Double = 0.707) {
        val A = 10.0.pow(gainDb / 40.0)
        val w = 2.0 * PI * freq / sampleRate
        val cosW = cos(w); val sinW = sin(w)
        val alpha = sinW / (2.0 * q)
        val sqrtA = sqrt(A)
        b0 = A * ((A + 1) - (A - 1) * cosW + 2 * sqrtA * alpha)
        b1 = 2 * A * ((A - 1) - (A + 1) * cosW)
        b2 = A * ((A + 1) - (A - 1) * cosW - 2 * sqrtA * alpha)
        val a0 = (A + 1) + (A - 1) * cosW + 2 * sqrtA * alpha
        a1 = -2 * ((A - 1) + (A + 1) * cosW)
        a2 = (A + 1) + (A - 1) * cosW - 2 * sqrtA * alpha
        normalize(a0)
    }

    fun setPeaking(sampleRate: Int, freq: Double, gainDb: Double, q: Double = 1.0) {
        val A = 10.0.pow(gainDb / 40.0)
        val w = 2.0 * PI * freq / sampleRate
        val cosW = cos(w); val alpha = sin(w) / (2.0 * q)
        b0 = 1 + alpha * A; b1 = -2 * cosW; b2 = 1 - alpha * A
        val a0 = 1 + alpha / A; a1 = -2 * cosW; a2 = 1 - alpha / A
        normalize(a0)
    }

    fun setHighShelf(sampleRate: Int, freq: Double, gainDb: Double, q: Double = 0.707) {
        val A = 10.0.pow(gainDb / 40.0)
        val w = 2.0 * PI * freq / sampleRate
        val cosW = cos(w); val sinW = sin(w)
        val alpha = sinW / (2.0 * q); val sqrtA = sqrt(A)
        b0 = A * ((A + 1) + (A - 1) * cosW + 2 * sqrtA * alpha)
        b1 = -2 * A * ((A - 1) + (A + 1) * cosW)
        b2 = A * ((A + 1) + (A - 1) * cosW - 2 * sqrtA * alpha)
        val a0 = (A + 1) - (A - 1) * cosW + 2 * sqrtA * alpha
        a1 = 2 * ((A - 1) - (A + 1) * cosW)
        a2 = (A + 1) - (A - 1) * cosW - 2 * sqrtA * alpha
        normalize(a0)
    }

    fun setLowPass(sampleRate: Int, freq: Double, q: Double = 0.707) {
        val w = 2.0 * PI * freq / sampleRate
        val cosW = cos(w); val alpha = sin(w) / (2.0 * q)
        b0 = (1 - cosW) / 2; b1 = 1 - cosW; b2 = (1 - cosW) / 2
        val a0 = 1 + alpha; a1 = -2 * cosW; a2 = 1 - alpha
        normalize(a0)
    }

    private fun normalize(a0: Double) {
        b0 /= a0; b1 /= a0; b2 /= a0; a1 /= a0; a2 /= a0
    }

    fun process(x: Float): Float {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x.toDouble(); y2 = y1; y1 = y
        return y.toFloat()
    }

    fun processBlock(buf: FloatArray, count: Int) {
        for (i in 0 until count) buf[i] = process(buf[i])
    }
}

/** Gentle feed-forward compressor + limiter for a calm, confident level. */
class Compressor(
    private val sampleRate: Int,
    var thresholdDb: Double = -18.0,
    var ratio: Double = 3.0,
    var makeupDb: Double = 4.0
) {
    private var envelope = 0.0
    private val attackCoeff = exp(-1.0 / (0.005 * sampleRate))
    private val releaseCoeff = exp(-1.0 / (0.120 * sampleRate))

    fun processBlock(buf: FloatArray, count: Int) {
        val threshold = 10.0.pow(thresholdDb / 20.0)
        val makeup = 10.0.pow(makeupDb / 20.0)
        for (i in 0 until count) {
            val x = buf[i].toDouble()
            val level = abs(x)
            envelope = if (level > envelope) attackCoeff * envelope + (1 - attackCoeff) * level
                       else releaseCoeff * envelope + (1 - releaseCoeff) * level
            var gain = 1.0
            if (envelope > threshold && envelope > 1e-6) {
                val overDb = 20 * log10(envelope / threshold)
                val gainDb = -overDb * (1.0 - 1.0 / ratio)
                gain = 10.0.pow(gainDb / 20.0)
            }
            var y = x * gain * makeup
            // soft limiter
            y = tanh(y * 1.2) / tanh(1.2)
            buf[i] = y.toFloat().coerceIn(-0.98f, 0.98f)
        }
    }
}

/** Simple noise gate to reduce room noise between words. */
class NoiseGate(var threshold: Float = 0.012f) {
    private var gain = 0f
    fun processBlock(buf: FloatArray, count: Int) {
        for (i in 0 until count) {
            val target = if (abs(buf[i]) > threshold) 1f else 0f
            gain += (target - gain) * 0.02f
            buf[i] *= gain
        }
    }
}
