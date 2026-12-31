# Ridevox

**A hands-free motorcycle voice assistant for GrapheneOS.**

Ridevox is an independent hard fork of [Sovervox](https://github.com/JCKGH/Sovervox) (GPL-3.0-only). It keeps Sovervox's private assistant core and adds headset-microphone capture, in-app control, and a deny-by-default app allowlist for riding with a Cardo Spirit or similar Bluetooth intercom.

Ridevox does not require Google Play services. Point it at your own OpenAI-compatible LLM, STT, and TTS servers. Each of those has its own base URL, API key, and model.

Package id: `app.ridevox.assistant`. It installs beside upstream Sovervox.

## What this fork adds

- **Headset button.** `ACTION_VOICE_COMMAND` from the Cardo voice-dial button starts a session, opens the Bluetooth voice link, records from the headset microphone, plays replies to the headset, then releases SCO so music can resume. There is no always-on headset wake word.
- **Screen control.** An AccessibilityService can read the current allowed app and tap, type, scroll, go back, or go home. The loop is capped at 12 steps and 90 seconds, and Stop stays available.
- **Allowlist.** Nothing is allowed until you pick it in Settings, unless Allow all apps is on. An allowed app gets full read, launch, and control with no extra prompt. Enforcement is in code, not only in the prompt.
- **Direct commands first.** Music, media keys, and navigation still use the existing tools. UI automation is the fallback.
- **Lock screen.** Screen control stays off while locked. Media keys, allowed music/podcast playback, and allowed maps navigation can still run when Android permits it. Other actions ask you to unlock.

## Providers

Set separate OpenAI-compatible endpoints in Settings:

| Role | Settings |
|---|---|
| LLM | Base URL, API key, chat model, optional vision model |
| STT | Base URL, API key (falls back to the LLM key), model |
| TTS | Base URL, API key (falls back to the LLM key), model, voice |

On-device Parakeet / Kokoro remain optional. Settings can also use TinyASR (on-device, Telegram): pick a language pack, download it once, then recognition stays offline. A missing pack falls back to the existing STT path. No vendor is hardcoded.

## Allowlist and direct tools

- **Deny by default.** An empty list blocks launching apps, reading their screens, taking their screenshots, and UI automation, unless Allow all apps is on.
- **Allowed apps.** Any allowlisted app can be read and operated with no confirmation, including screen text. Sensitive-name patterns only withhold auto-attached screen text for apps that are not allowlisted.
- **`media_control`** uses system media keys and does not need an allowlisted app. That is the riding pause/next path.
- **`play_music` / `play_podcast` / `navigate_to` / `open_app`** require the target package to be allowed.
- **System UI, permission dialogs, and keyboards** can be operated so a task can finish. The launcher stays hidden unless you allow it. Home is a global action.
- **Ridevox itself and Android Settings** cannot be operated by the model. The model cannot change the allowlist.
- Password fields are masked. Tap, type, scroll, back, home, and open-app run without a confirmation card. Calls, texts, and message replies still ask. Untrusted screen and web text is still wrapped as data.

Google Maps turn-by-turn uses `google.navigation:` with `mode=l` when motorcycle routing is preferred. Two-wheeler routes are only available in regions Google supports; otherwise Maps falls back on its own.

## Install on the phone

1. Build or copy the arm64 APK and sideload it.
2. Open Ridevox → Grant Phone Perms, including Bluetooth and microphone.
3. Set Ridevox as the Default Digital Assistant.
4. Turn on **Use text from screen** and **Use screenshot** if you want assist snapshots.
5. Sideloaded accessibility: App info → three-dot menu → **Allow restricted settings**, then enable Ridevox screen control.
6. Pick allowed apps (Maps, music, and anything you want operated).
7. Enter your LLM / STT / TTS endpoints.
8. Pair the Cardo, then use its voice-dial button.

The assistant service is **not** `directBootAware`.

## Build

JDK 21, Android SDK platform 37.0, build-tools 35.0.0.

```bash
./tools/fetch_voice_assets.sh
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

The APK is `app/build/outputs/apk/debug/app-debug.apk`. Native voice libraries are arm64-v8a only.

## License and credit

Ridevox is **GPL-3.0-only**. See [`LICENSE`](LICENSE).

This project is a hard fork of Sovervox by JCKGH and contributors. Original copyright notices stay with that code. See [`docs/credits.md`](docs/credits.md) and [`NOTICE`](NOTICE).

Sovervox itself adapted parts of Robot (GPL-3.0-only). Ridevox does not reuse Freedive code.
