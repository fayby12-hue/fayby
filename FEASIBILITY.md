# Feasibility Report — Real-Time WhatsApp Voice Changer on Android

**Date:** 2026-11-27
**Question:** Can a normal Android app change my voice in real time *inside* a WhatsApp voice/video call on the same phone?
**Short answer: No — not without root or external hardware. This is an Android platform restriction, not a coding problem. Any app that promises it on a single stock phone is misleading you.**

Below is the evidence, what *is* possible, and what this MVP does instead.

---

## 1. Why direct injection is impossible on stock Android

1. **No virtual-microphone API.** Windows lets software register a virtual mic that other apps select. Android does not expose any public API for a third-party app to publish a virtual microphone. Each app captures the *hardware* mic directly in its own sandbox via `AudioRecord`.
2. **WhatsApp captures the mic itself.** WhatsApp (like Telegram, Discord, Zoom) opens the hardware microphone in its own process using `VOICE_COMMUNICATION`. A second app cannot sit between the mic and WhatsApp, and cannot substitute WhatsApp's input stream.
3. **Call audio is privileged.** `VOICE_CALL` / `VOICE_UPLINK` / `VOICE_DOWNLINK` sources require the system-only `CAPTURE_AUDIO_OUTPUT` permission, which a Play-distributed app cannot obtain. Android 10+ gives an active call priority; a competing recorder gets silence.
4. **Background mic was tightened, not loosened.** Since Android 12, Google has restricted background microphone access further. The gap is closing, not opening — this is a deliberate anti-impersonation / anti-eavesdropping design.

### Sources
- "Android simply does not let a normal app rewrite the audio of a carrier phone call… there is no virtual input device for a normal app to publish." — Dubbing AI, *Can You Use a Voice Changer During an Android Phone Call?* https://shop.dubbingai.io/blog/android-phone-call-voice-changer
- "Real-time voice changing during a live WhatsApp call on Android or iOS is not reliably possible without root/jailbreak… On Windows PC, a virtual microphone is the reliable path." — VoxBooster, *Voice Changer for WhatsApp* https://voxbooster.com/blog/voice-changer-for-whatsapp/
- "One app cannot inject a modified audio stream into another app's microphone input… you cannot install a voice changer that WhatsApp will automatically use." — Dubbing AI, *Can You Change Your Voice on WhatsApp Calls?* https://shop.dubbingai.io/blog/whatsapp-voice-changer
- "Android has no system-wide virtual microphone, so true real-time voice changing across all apps is not possible the same way it is on Windows… no public API for registering a system-level virtual microphone." — VoxBooster, *Real-Time Voice Changer for Android* https://voxbooster.com/blog/real-time-voice-changer-android/
- "`VOICE_CALL`… requires restricted `CAPTURE_AUDIO_OUTPUT`… a normal installation cannot request and receive it." — *Android Call Recording with AudioRecord: What Actually Works* https://blog.rottenwifi.com/can-you-bypass-android-call-recording-restrictions-with-audiorecord/

## 2. The routes that DO work (ranked for Fayasin)

| # | Route | Live WhatsApp call? | Cost | Difficulty | Notes |
|---|---|---|---|---|---|
| A | **2 phones + TRRS cable** (this MVP) | ✅ Yes | ~KES 500–1,500 cable | Medium | Processor phone runs this app; its output feeds WhatsApp phone's mic input. No root, no fees. **Recommended.** |
| B | **1 phone + voice notes** | ❌ Not live (notes only) | $0 | Easy | Record changed voice in app, share file to WhatsApp. Works today, single phone. |
| C | **Windows PC + WhatsApp Desktop/Web** | ✅ Yes | $0 (free virtual cable) | Medium | PC *does* allow virtual mics. Best quality if you have a laptop. |
| D | **Voice-changing earbuds** (e.g. Dubbing AI) | ✅ Yes | $$ hardware + subscription | Easy | Hardware changes voice *before* the phone mic. Real, but paid and cloud-dependent. Not $0. |
| E | **Rooted phone + Magisk audio module** | ⚠️ Sometimes | $0 | Hard / risky | Breaks Play Integrity → banking/WhatsApp may fail. Device-specific, unstable. **Not recommended.** |
| F | Speakerphone acoustic loop (1 phone) | ⚠️ Barely | $0 | Easy | Play changed voice on speaker, WhatsApp mic picks it up. Echo, feedback, terrible quality. Emergency only. |

## 3. Voice science: sounding like a mature 35-year-old man

- **Pitch (F0):** Adult men average ~100–130 Hz. Lowering pitch 3–5 semitones (×0.71–0.84) moves a younger voice into that range.
- **Formants:** The resonances of the vocal tract signal body size/age. Lower formants → perceived larger/older speaker. A true formant shift needs spectral-envelope (LPC/cepstral) processing; this MVP approximates it with warmth EQ (low-shelf boost, presence trim) which sounds natural and avoids robotic artefacts.
- **Tone:** Gentle compression + de-harsh EQ gives the "warm, calm, confident" quality without sounding processed.
- **What this is NOT:** AI voice conversion (RVC / voice cloning) would replace your vocal identity with a trained model's. That needs a target voice dataset, a GPU-class model, 300 ms+ latency, and usually a cloud server (privacy + cost). It also risks sounding *less* like you. For "my voice, but mature," DSP is the right tool.

## 4. Latency budget (Route A)

| Stage | Typical |
|---|---|
| Mic capture (16 kHz, 1024-frame buffer) | ~64 ms |
| Phase vocoder (FFT 1024 / hop 256) | ~64 ms |
| Output + cable (analog) | ~5–20 ms |
| WhatsApp Opus encode + network | ~50–150 ms (network-dependent) |
| **Total added by this app** | **~80–150 ms** — acceptable for conversation |

SoundTouch-class real-time pitch shifting is documented at ≤ ~100 ms input/output latency, consistent with the above.

## 5. What was built (MVP) and what was NOT tested here

**Built:** Complete Android project (Kotlin, min SDK 26) with real-time DSP chain, foreground service, Bluetooth SCO support via `VOICE_COMMUNICATION`, noise suppression + echo cancellation, Original/Changed toggle, pitch/warmth/clarity sliders, Mature-35 preset, and WAV voice-note recording + share. No network code.

**Not tested on a physical WhatsApp call in this environment:** This workspace has no physical Android phone and no WhatsApp account, so a real call test cannot be run here. Claiming otherwise would be dishonest. [TEST_PLAN.md](TEST_PLAN.md) is the exact checklist to run on Fayasin's Galaxy A16 + a second phone. The DSP code is complete and buildable; the remaining risk is device-specific audio routing (USB-C dongle vs 3.5 mm, mic bias voltage), which the test plan covers step by step.

## 6. Privacy & safety

- All processing on-device; no audio leaves the phone.
- No recording unless the user taps Record; files stay in app cache until shared by the user.
- Use responsibly: changing your voice on calls can mislead the other party. This tool is for your own voice presentation; do not use it to impersonate another real person or for fraud. WhatsApp's Terms still apply to your account.
