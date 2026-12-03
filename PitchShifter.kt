package com.fayasin.voicechanger.audio

import kotlin.math.*

/**
 * Real-time phase vocoder pitch shifter (Laroche / Dolson).
 * Pitch shift without tempo change. Designed for speech at 16 kHz.
 *
 * FFT 1024, hop 256 => algorithmic latency ~64 ms at 16 kHz.
 * pitchFactor < 1.0 lowers pitch (e.g. 0.79 = -4 semitones).
 *
 * This is classic DSP, NOT AI voice conversion. It preserves your
 * pronunciation and identity while sounding deeper / more mature.
 * Formant (vocal-tract size) is approximated separately by EQ in
 * [VoiceProcessor] because a true formant shift needs spectral
 * envelope modelling; the EQ approximation avoids the "robot"
 * artefacts of a naive full-band shift.
 */
class PitchShifter(
    private val fftSize: Int = 1024,
    private val hop: Int = 256
) {
    @Volatile var pitchFactor: Double = 0.79 // -4 semitones default

    private val window = DoubleArray(fftSize) { 0.5 - 0.5 * cos(2.0 * PI * it / (fftSize - 1)) }
    private val inRe = DoubleArray(fftSize); private val inIm = DoubleArray(fftSize)
    private val outRe = DoubleArray(fftSize); private val outIm = DoubleArray(fftSize)
    private val lastPhase = DoubleArray(fftSize / 2 + 1)
    private val sumPhase = DoubleArray(fftSize / 2 + 1)
    private val outputAccum = DoubleArray(fftSize * 2)
    private val inputBuffer = DoubleArray(fftSize * 2)
    private var inputPos = 0
    private var outputPos = 0
    private var firstFrame = true

    fun reset() {
        lastPhase.fill(0.0); sumPhase.fill(0.0)
        outputAccum.fill(0.0); inputBuffer.fill(0.0)
        inputPos = 0; outputPos = 0; firstFrame = true
    }

    /** Process [input] (float -1..1) into [output], same length. Returns samples written. */
    fun process(input: FloatArray, output: FloatArray, count: Int): Int {
        var written = 0
        var readIdx = 0
        while (readIdx < count) {
            // fill input buffer up to fftSize
            val toCopy = min(fftSize - inputPos, count - readIdx)
            for (i in 0 until toCopy) inputBuffer[inputPos + i] = input[readIdx + i].toDouble()
            inputPos += toCopy; readIdx += toCopy
            if (inputPos >= fftSize) {
                processFrame()
                inputPos = 0
                // drain hop samples from outputAccum
                for (i in 0 until hop) {
                    if (written < output.size) {
                        output[written++] = outputAccum[i].toFloat().coerceIn(-1f, 1f)
                    }
                }
                // shift accumulator
                System.arraycopy(outputAccum, hop, outputAccum, 0, outputAccum.size - hop)
                outputAccum.fill(0.0, outputAccum.size - hop, outputAccum.size)
            }
        }
        return written
    }

    private fun processFrame() {
        val factor = pitchFactor.coerceIn(0.5, 2.0)
        // window + FFT
        for (i in 0 until fftSize) { inRe[i] = inputBuffer[i] * window[i]; inIm[i] = 0.0 }
        Fft.fft(inRe, inIm, false)
        val half = fftSize / 2
        val mag = DoubleArray(half + 1); val phase = DoubleArray(half + 1)
        for (k in 0..half) {
            mag[k] = hypot(inRe[k], inIm[k])
            phase[k] = atan2(inIm[k], inRe[k])
        }
        // phase vocoder time-stretch by 1/factor (then resample via bin mapping)
        val expectedAdvance = 2.0 * PI * hop / fftSize
        val newMag = DoubleArray(half + 1); val newPhase = DoubleArray(half + 1)
        for (k in 0..half) {
            var delta = phase[k] - lastPhase[k] - k * expectedAdvance
            delta -= 2.0 * PI * round(delta / (2.0 * PI))
            val trueFreq = k * expectedAdvance + delta
            val targetBin = (k * factor).roundToInt()
            if (targetBin in 0..half) {
                newMag[targetBin] += mag[k]
                if (firstFrame) sumPhase[targetBin] = phase[k]
                else sumPhase[targetBin] += trueFreq * factor
                newPhase[targetBin] = sumPhase[targetBin]
            }
            lastPhase[k] = phase[k]
        }
        firstFrame = false
        outRe.fill(0.0); outIm.fill(0.0)
        for (k in 0..half) {
            outRe[k] = newMag[k] * cos(newPhase[k])
            outIm[k] = newMag[k] * sin(newPhase[k])
            if (k > 0 && k < half) {
                outRe[fftSize - k] = outRe[k]
                outIm[fftSize - k] = -outIm[k]
            }
        }
        Fft.fft(outRe, outIm, true)
        // overlap-add with window, gain compensation for Hann 75% overlap
        for (i in 0 until fftSize) {
            outputAccum[i] += outRe[i] * window[i] * 1.33
        }
    }

    companion object {
        fun semitonesToFactor(semitones: Double): Double = 2.0.pow(semitones / 12.0)
    }
}
