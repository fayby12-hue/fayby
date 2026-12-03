# Mature Voice 35 — Real-Time Voice Changer (Android MVP)

A functional Android app that changes your voice in real time to sound like a natural, mature ~35-year-old man (deep, warm, calm, confident), and feeds that changed voice into WhatsApp calls using an external audio-routing setup.

> **Honest headline:** Android does **not** allow any normal app to inject changed audio directly into WhatsApp's microphone on the same phone. This app does the real voice changing; a cheap cable + second phone (or a PC) carries the changed voice into WhatsApp. See [docs/FEASIBILITY.md](docs/FEASIBILITY.md) — read it before buying anything.

## What works

| Use case | Works? | How |
|---|---|---|
| Hear your changed voice live (headphones) | ✅ Yes, 1 phone | Tap START, speak |
| WhatsApp **voice notes** with changed voice | ✅ Yes, 1 phone | Record in app → Share to WhatsApp |
| WhatsApp **live voice/video call** | ✅ Yes, with cable setup | 2 phones + TRRS cable (see guide) |
| WhatsApp live call, 1 phone, no cable, no root | ❌ Impossible on Android | Blocked by Android sandbox — no app can do this |
| WhatsApp Desktop/Web on Windows PC | ✅ Yes | Virtual mic on PC (see guide, Option C) |

## Voice profile: Natural Mature Male ~35

- Pitch: **-4 semitones** (adjustable -8 to +4)
- Warmth: **60** (bass warmth + formant approximation)
- Clarity: **+1 dB**
- Gentle compression for a calm, even, confident level
- Noise suppression + echo cancellation (Android `VOICE_COMMUNICATION`)
- 16 kHz mono pipeline (matches WhatsApp), ~80–150 ms latency

This is classic DSP (phase-vocoder pitch shift + EQ + compression), **not** AI voice cloning. Your words, accent and pronunciation stay yours — you just sound deeper and more mature. That is intentional: AI cloning (RVC etc.) needs a trained model, heavy compute, and usually cloud upload (privacy + cost + 300 ms+ delay).

## Build the APK

### Option 1 — Android Studio (easiest)
1. Open this folder in Android Studio.
2. Let it sync (it will download Gradle 8.7 + SDK 34).
3. Run on a real phone, or **Build → Build APK(s)**.

### Option 2 — GitHub Actions (no PC setup)
1. Push this folder to a GitHub repo.
2. Go to **Actions → Build APK → Run workflow**.
3. Download `MatureVoice35-debug-apk` artifact, unzip, install `app-debug.apk` on the phone (allow "install from unknown sources").

### Option 3 — Command line
```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Use it

1. Plug in **wired headphones with a mic** (Bluetooth adds delay; wired is best).
2. Open app → tap **Preset: Natural Mature Male** → tap **START**.
3. Speak — you should hear a deeper, warmer voice in your headphones.
4. Adjust Pitch/Warmth until it sounds natural (start at -4; try -3 if too deep, -5/-6 if still young-sounding).
5. Toggle **Changed Voice OFF** anytime to hear your original voice.
6. For WhatsApp calls, follow [docs/WHATSAPP_ROUTING.md](docs/WHATSAPP_ROUTING.md).

## Privacy

- No internet permission, no network code, no analytics.
- Microphone runs only while the service is ON (notification shows it).
- Recording happens **only** when you tap Record, saved locally as WAV, shared only by you.

## Project structure

```
app/src/main/java/com/fayasin/voicechanger/
  MainActivity.kt          UI (Start/Stop, preset, sliders, record/share)
  audio/
    AudioEngine.kt         Mic -> processor -> output, AEC/NS, WAV recording
    VoiceProcessor.kt      Mature-35 chain (gate -> pitch -> EQ -> compressor)
    PitchShifter.kt        Phase-vocoder pitch shift (real-time)
    Filters.kt             Biquad EQ, compressor, noise gate
    Fft.kt                 FFT for the vocoder
    VoiceChangerService.kt Foreground service (keeps running, screen off)
docs/
  FEASIBILITY.md           Why direct WhatsApp injection is impossible (with sources)
  WHATSAPP_ROUTING.md      Cable setups that actually work + shopping list
  TEST_PLAN.md             Physical-device test checklist
```

## Limitations (read these)

- Latency ~80–150 ms in the 2-phone setup — fine for calls, noticeable if you listen to yourself. Use headphones on the processor phone only at low volume, or monitor on the WhatsApp phone.
- Bluetooth headsets work for listening/mic but add 150–300 ms delay and lower quality (SCO). Wired is strongly recommended.
- Speakerphone without headphones will echo/feed back — the app has echo cancellation, but physics wins. Use headphones.
- Pitch shifting past about -7 semitones sounds artificial on speech.
- This app cannot be tested on an emulator for real calls — use a physical phone.

## License / cost

Built for Fayasin. $0 paid services. All processing on-device.
