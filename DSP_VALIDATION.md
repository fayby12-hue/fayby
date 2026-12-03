# DSP Validation Results (2026-11-27)

The Kotlin `PitchShifter` uses a phase-vocoder algorithm. The same algorithm was run in Python (`validate_dsp.py`) on a synthetic vowel (F0 = 180 Hz, young/high voice) to verify pitch lowering accuracy before shipping the Android code.

Method: autocorrelation F0 measurement (60–400 Hz range) on the shifted output.

| Setting | Expected F0 | Measured F0 | Error |
|---|---|---|---|
| Input (no shift) | 180.0 Hz | 179.8 Hz | 0.2 Hz |
| -3 semitones | 151.4 Hz | 150.9 Hz | 0.4 Hz |
| **-4 semitones (Mature 35 preset)** | **142.9 Hz** | **144.1 Hz** | **1.3 Hz** |
| -5 semitones | 134.8 Hz | 134.5 Hz | 0.4 Hz |
| -6 semitones | 127.3 Hz | 129.0 Hz | 1.8 Hz |

**Interpretation:** A 180 Hz voice shifted by the preset (-4 st) lands at ~144 Hz; -5 st lands at ~135 Hz — inside the typical adult male range (~100–140 Hz, upper end). If your natural voice is lower (e.g. 140 Hz), -3 st (~118 Hz) may sound more natural. Tune by ear with the slider; the preset is a starting point, not a fixed identity.

Reproduce: `python3 docs/validate_dsp.py` (needs numpy).
