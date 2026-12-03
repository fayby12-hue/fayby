# WhatsApp Routing Guide — How to Use the Changed Voice on Live Calls

Android blocks direct injection (see FEASIBILITY.md), so the changed voice must enter the WhatsApp phone through its **microphone input** — exactly like a headset mic. These setups do that.

---

## Option A — Two phones + cable (RECOMMENDED, cheapest, no root)

**You need:**
1. **Phone A — WhatsApp phone** (your main phone, e.g. Galaxy A16 with WhatsApp)
2. **Phone B — Processor phone** (any old Android 8+ phone; this app installed)
3. **Wired headset with mic** for Phone B (you talk into this)
4. **TRRS Y-splitter** (3.5 mm 4-pole male → headphone + mic female) — ~KES 549 in Nairobi (e.g. Vention adapter)
5. **3.5 mm aux cable** (male-to-male) — connects Phone B output → Phone A mic input
6. If a phone has **no 3.5 mm jack**: USB-C to 3.5 mm adapter **with mic support** (must be the DAC type that supports headset mic — test it with a normal headset first)

**Wiring:**
```
Your mouth
   |
[Wired headset mic] --> Phone B (this app: START, Mature 35 preset)
                              |
                        headphone OUT (aux cable, volume ~40%)
                              |
                        TRRS splitter MIC input
                              |
                        Phone A (WhatsApp call)  <-- WhatsApp thinks this is a headset mic
                              |
                        You hear the other person on Phone A earpiece/speaker
```

**Steps:**
1. On Phone B: plug in wired headset, open app, tap **Preset**, tap **START**. Speak and confirm you hear the deep voice in the headset (keep headset volume low to avoid feedback).
2. Connect Phone B headphone output → aux cable → splitter **mic** socket → splitter plug into Phone A.
3. Set Phone B media volume to ~40% (too loud = distortion on Phone A; too quiet = hiss).
4. On Phone A: start a WhatsApp voice/video call to a test contact. WhatsApp should show the headset icon.
5. Talk into the Phone B headset mic. The other person hears the mature voice.
6. Listen to them on Phone A (earpiece or speaker — keep Phone A away from Phone B's mic to prevent echo).

**If Phone A doesn't detect a mic:** Phone mic inputs need a bias voltage / impedance load. Some splitters need a headset plugged into the headphone side too. Plug any earphones into the splitter's headphone socket as well. If still nothing, use a "TRRS cross-bridge" cable (speaker-out → mic-in crossed, e.g. Bonrix BNX-AUX-VOX-AI style) or a small USB audio interface (below).

**Better quality variant (still cheap):** Replace the splitter with a USB-C audio interface / phone mixer with mic input (e.g. iRig-type or Yamaha AG-series class device). Phone B output → mixer line-in → mixer phone output → Phone A. Cleaner levels, less hiss. Only buy this if the simple cable is too noisy for you.

## Option B — One phone, voice notes (works today, $0)

1. Open app → START → **Record Voice Note** → speak → Stop.
2. Share sheet opens → choose **WhatsApp** → pick chat → send.
The other person receives your mature voice as a voice note file. Not live, but zero extra hardware.

## Option C — Windows PC + WhatsApp Desktop/Web (best if you have a laptop)

Windows *does* allow virtual microphones:
1. Install a free virtual cable (VB-CABLE) on the PC.
2. Run a PC voice changer (or feed this Android app's output into the PC mic-in via cable), set its output to the virtual cable.
3. In WhatsApp Desktop/Web settings, select the virtual cable as microphone.
4. Call as normal. This is the setup streamers use; latency is lowest here.

## Option D — Bluetooth headset notes

- Bluetooth headsets **work** with this app for mic + listening, but SCO audio adds 150–300 ms delay and 8 kHz narrowband quality. Fine for testing your voice, poor for the cable setup (you can't cable a Bluetooth output).
- For live calls, wired always wins. Use Bluetooth only for Option B (voice notes) if you prefer.

## Troubleshooting

| Problem | Fix |
|---|---|
| Other person hears nothing | Check splitter mic socket (not headphone), Phone B volume up a bit, Phone A shows headset icon |
| Distorted / crackling | Lower Phone B volume to 30%; keep mic 5–10 cm from mouth |
| Echo of their voice | Move Phone A speaker away from Phone B mic; lower Phone A speaker volume; use earpiece |
| Robotic / too deep | Raise pitch to -3 or -2.5; lower Warmth to 40 |
| Still sounds young | Lower pitch to -5 or -6; raise Warmth to 70–80 |
| Delay feels big | Use wired everything; close other apps on Phone B; keep phones on same Wi-Fi / good signal |
| App stops when screen off | Allow battery "Unrestricted" for the app; keep the notification (foreground service) running |

## Shopping list (Kenya)

- TRRS Y-splitter (headphone + mic): ~KES 500–800 (Jumia / Nairobi electronics shops)
- 3.5 mm aux cable 1 m: ~KES 200–400
- USB-C to 3.5 mm adapter **with mic** (only if no jack): ~KES 600–1,200 — verify mic support before buying
- Wired headset with mic (if you don't have one): ~KES 500–1,500
- **Total: roughly KES 1,200–2,700 one-time. No subscriptions.**

Prices are estimates — check current listings before buying. Do not buy "voice-changing earbuds" subscriptions for this project; the cable route is free to run.
