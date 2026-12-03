# Physical Device Test Plan

Run these on a real phone (emulators cannot test real mic/call routing). Tick each box; note phone model + Android version.

**Devices:** Phone A (WhatsApp): __________ Android: ____  |  Phone B (processor): __________ Android: ____

## 1. Install & permissions
- [ ] Install APK on Phone B (allow unknown sources if sideloading)
- [ ] App asks for microphone permission; denying shows a clear message
- [ ] Notification permission (Android 13+) granted; service notification appears on START

## 2. Single-phone live preview (headphones)
- [ ] Wired headset plugged in → START → speak → hear deeper/warmer voice with < ~0.3 s delay
- [ ] Changed Voice toggle OFF → hear original voice; ON → changed again (no restart needed)
- [ ] Pitch slider: -2 (slightly deep), -4 (mature), -6 (very deep) all audible and stable
- [ ] Warmth slider changes bass/fullness; Clarity slider changes brightness
- [ ] Preset button resets to Pitch -4 / Warmth 60 / Clarity +1
- [ ] Level meter moves when speaking; silent room shows near-zero
- [ ] Screen off for 2 min → voice still processing (foreground service)
- [ ] STOP → mic indicator off, notification gone

## 3. Voice note → WhatsApp (single phone)
- [ ] Record 15 s note → Stop → share sheet → WhatsApp → send to a test chat
- [ ] Playback in WhatsApp sounds mature, words clear, no clipping
- [ ] File is WAV, plays in other players too

## 4. Bluetooth (optional)
- [ ] Bluetooth headset connected → START → speak → hear changed voice (expect more delay)
- [ ] Disconnect Bluetooth mid-run → app keeps running on phone mic or stops cleanly (note behaviour)

## 5. Two-phone WhatsApp live call (the main test)
Setup per WHATSAPP_ROUTING.md Option A.
- [ ] Phone A detects headset mic (icon in call screen)
- [ ] Test call to a friend/family member who knows you're testing
- [ ] They confirm: voice sounds like a mature adult man, natural, not robotic
- [ ] They confirm words are clear at normal speaking volume
- [ ] Conversation turn-taking feels natural (delay not annoying)
- [ ] 5-minute call: no dropouts, no growing delay, no crash on either phone
- [ ] Video call: same checks pass
- [ ] Toggle Changed OFF on Phone B mid-call → they hear original voice (proves routing)
- [ ] Note best settings found: Pitch ____ Warmth ____ Clarity ____ Phone B volume ____%

## 6. Edge cases
- [ ] Incoming call/notification on Phone B during processing → app recovers after
- [ ] Low battery / battery saver on Phone B → note if service is killed (set Unrestricted if so)
- [ ] Noisy room (fan/TV) → noise suppression keeps voice understandable

## Pass criteria
- Sections 1–3 all pass = MVP works as a voice changer + voice-note tool.
- Section 5 passes = MVP works for live WhatsApp calls via cable.
- If Section 5 fails only on mic detection, try the cross-bridge cable / USB interface variant before changing code — that failure is electrical, not software.

## Report back
Send Muse: phone models, Android versions, which boxes failed, and a 10-second voice note (original + changed) if you're comfortable sharing it. That is enough to tune the preset to your natural voice.
