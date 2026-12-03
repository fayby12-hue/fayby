"""
DSP validation: mirrors the Kotlin phase-vocoder pitch shifter logic
on a synthetic vowel-like signal to prove F0 lowering works.
Synthetic voice: harmonic stack at F0=180 Hz (young/high) -> target -4 semitones = ~143 Hz... 
actually mature target: 180 * 2^(-4/12) = 142.8 Hz. With -5 st = 134.8 Hz.
We measure dominant frequency via FFT peak before/after.
"""
import numpy as np

SR = 16000
FFT = 1024
HOP = 256

def pitch_shift(x, factor):
    window = np.hanning(FFT)
    out = np.zeros(len(x) + FFT)
    last_phase = np.zeros(FFT//2+1)
    sum_phase = np.zeros(FFT//2+1)
    first = True
    expected = 2*np.pi*HOP/FFT
    for start in range(0, len(x)-FFT, HOP):
        frame = x[start:start+FFT] * window
        spec = np.fft.rfft(frame, FFT)
        mag = np.abs(spec); phase = np.angle(spec)
        new_mag = np.zeros_like(mag); new_phase = np.zeros_like(phase)
        for k in range(len(mag)):
            delta = phase[k] - last_phase[k] - k*expected
            delta -= 2*np.pi*np.round(delta/(2*np.pi))
            true_freq = k*expected + delta
            target = int(round(k*factor))
            if 0 <= target < len(mag):
                new_mag[target] += mag[k]
                if first: sum_phase[target] = phase[k]
                else: sum_phase[target] += true_freq * factor
                new_phase[target] = sum_phase[target]
            last_phase[k] = phase[k]
        first = False
        new_spec = new_mag * np.exp(1j*new_phase)
        frame_out = np.fft.irfft(new_spec, FFT) * window * 1.33
        out[start:start+FFT] += frame_out
    return out[:len(x)]

def dominant_freq(x):
    spec = np.abs(np.fft.rfft(x * np.hanning(len(x))))
    freqs = np.fft.rfftfreq(len(x), 1/SR)
    # search 60-400 Hz (voice F0 range)
    mask = (freqs >= 60) & (freqs <= 400)
    return freqs[mask][np.argmax(spec[mask])]

# synthetic vowel: F0 180 Hz + harmonics with formant-ish envelope
t = np.arange(SR*2)/SR
f0 = 180.0
sig = sum((1.0/h) * np.sin(2*np.pi*f0*h*t) for h in range(1, 12)) * 0.3
sig *= (0.7 + 0.3*np.sin(2*np.pi*3*t))  # slight vibrato/amplitude

for st in [-3, -4, -5, -6]:
    factor = 2**(st/12)
    shifted = pitch_shift(sig.copy(), factor)
    f_in = dominant_freq(sig[SR//2:SR])
    f_out = dominant_freq(shifted[SR//2:SR])
    expected = f0 * factor
    print(f"semitones={st:+d} factor={factor:.3f}  F0 in={f_in:.1f} Hz  out={f_out:.1f} Hz  expected={expected:.1f} Hz  error={abs(f_out-expected):.1f} Hz")

print("\nInterpretation: 180 Hz (young/high) -> ~143 Hz at -4 st, ~135 Hz at -5 st = mature adult male range (100-140 Hz).")
