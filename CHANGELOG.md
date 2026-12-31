# Changelog

## 0.1.2 — 2026-12-31

- App-control actions (tap, type, scroll, back, home, open app) no longer ask for confirmation, including after untrusted screen or web text. Calls, texts, and message replies still do.
- An allowlisted app gets full read, launch, and automate access, including screen text. Allow all apps treats every installed app as allowlisted. Ridevox and Android Settings stay closed.
- Assistant speech and listening duck or pause music, play on the assistant stream to the headset, and offer a volume slider plus a test-speak button.
- OptChat memory keeps an append-only log and a constant-size summary view across sessions, with zoom, search, and date tools.

## 0.1.1 — 2026-12-31

- Model catalog now treats unknown `/models` types such as `chat`, `model`, `llm`, and `language` as chat models. Embedding models stay out of the chat and vision lists. If nothing is classified as chat, the picker falls back to every non-embedding id.
- Optional on-device TinyASR (Telegram) speech recognition. Language packs download on demand, default English, and a missing pack falls back to the existing STT path.

## 0.1.0 — 2026-12-30

Hard fork of Sovervox `31c40569394393817dd560e5fd8a8bc5bfd5a0f2` as Ridevox.

- Distinct app name, package `app.ridevox.assistant`, and branding so the app installs beside upstream.
- Headset `ACTION_VOICE_COMMAND` sessions open the Bluetooth voice link, capture from the headset mic, play to the headset, and release SCO afterwards.
- AccessibilityService UI control with a 12-step / 90-second bound and an always-available Stop chip.
- Deny-by-default app allowlist enforced in code for screen reads, screenshots, launches, and mid-task switches.
- Direct music, media-key, and navigation tools stay first. Google Maps can request two-wheeler `mode=l`.
- Separate OpenAI-compatible LLM, STT, and TTS base URLs, keys, and models. No vendor default.
- Assistant service is not directBootAware.
- Wake phrase, keystore aliases, and settings files use Ridevox names only.
