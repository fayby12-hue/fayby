package com.fayasin.voicechanger.audio

import kotlin.math.*

/**
 * "Natural Mature Male ~35" voice processor.
 *
 * Chain: noise gate -> pitch shift (phase vocoder) -> warmth EQ
 * (formant approximation) -> compressor/limiter.
 *
 * Preset rationale (speech science, not magic):
 * - Adult male fundamental frequency (F0) averages ~100-130 Hz;
 *   a younger/higher voice may sit at 150-220 Hz. Lowering pitch
 *   by 3-5 semitones moves F0 into the mature range without
 *   crossing into unnatural "monster" territory.
 * - Perceived age/size also comes from formants (vocal-tract
 *   resonances). Lower formants = larger tract = older/larger
 *   speaker. True formant shifting needs LPC/cepstral envelope
 *   work; here we approximate it with a low-shelf boost + gentle
 *   presence reduction + low-pass warmth, which listeners hear
 *   as "warmer, calmer, more mature" and avoids robotic artefacts.
 * - Gentle compression evens out level = confident, steady tone.
 *
 * Adjust [pitchSemitones] to your natural voice: if you already
 * have a deep voice use -2..-3; if higher use -4..-6. Going past
 * -7 usually sounds artificial on speech.
 */
class VoiceProcessor(private val sampleRate: Int = 16000) {

    @Volatile var enabled: Boolean = true
    @Volatile var pitchSemitones: Double = -4.0
        set(value) { field = value; shifter.pitchFactor = PitchShifter.semitonesToFactor(value) }
    /** 0 = neutral, 100 = maximum warmth (bass + formant approximation). */
    @Volatile var warmth: Double = 60.0
        set(value) { field = value; updateEq() }
    @Volatile var clarityDb: Double = 0.0
        set(value) { field = value; updateEq() }

    private val shifter = PitchShifter()
    private val gate = NoiseGate()
    private val lowShelf = Biquad()
    private val presence = Biquad()
    private val highShelf = Biquad()
    private val warmthLowPass = Biquad()
    private val compressor = Compressor(sampleRate)

    private val shifted = FloatArray(4096)

    init {
        shifter.pitchFactor = PitchShifter.semitonesToFactor(pitchSemitones)
        updateEq()
    }

    private fun updateEq() {
        val w = warmth.coerceIn(0.0, 100.0) / 100.0
        // Low shelf: up to +6 dB at 180 Hz (chest warmth)
        lowShelf.setLowShelf(sampleRate, 180.0, 6.0 * w)
        // Presence: slight cut at 3.5 kHz when warm (less harsh/young), plus user clarity
        presence.setPeaking(sampleRate, 3500.0, -3.0 * w + clarityDb, 1.0)
        // High shelf: gentle roll-off above 6 kHz for warmth
        highShelf.setHighShelf(sampleRate, 6000.0, -4.0 * w)
        // Warmth low-pass only engages at high warmth
        warmthLowPass.setLowPass(sampleRate, if (w > 0.7) 7500.0 else 16000.0)
    }

    fun reset() { shifter.reset() }

    /**
     * Process in-place. [buf] holds [count] mono float samples.
     * Returns number of valid samples (pitch shifter may emit
     * fewer on the first frames while its buffer fills).
     */
    fun process(buf: FloatArray, count: Int): Int {
        if (!enabled || count <= 0) return count
        gate.processBlock(buf, count)
        val n = shifter.process(buf, shifted, count)
        if (n <= 0) return 0
        // EQ chain on shifted audio
        lowShelf.processBlock(shifted, n)
        presence.processBlock(shifted, n)
        highShelf.processBlock(shifted, n)
        warmthLowPass.processBlock(shifted, n)
        compressor.processBlock(shifted, n)
        System.arraycopy(shifted, 0, buf, 0, n)
        return n
    }

    companion object {
        /** Preset: Natural Mature Male ~35 years. */
        fun applyMature35(p: VoiceProcessor) {
            p.pitchSemitones = -4.0
            p.warmth = 60.0
            p.clarityDb = 1.0
        }
    }
}
