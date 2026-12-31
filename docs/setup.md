# Phone setup

Target: Pixel 10a on current GrapheneOS, no root, Cardo Spirit Bluetooth intercom.

## Sideload

1. Install the arm64 APK. Ridevox uses `app.ridevox.assistant`, so it can sit beside Sovervox.
2. Open the app and grant microphone, Bluetooth, and the other phone permissions you want.

## Assistant role

Set Ridevox as the Default Digital Assistant. The Cardo voice-dial button sends `ACTION_VOICE_COMMAND` to that role.

## Restricted accessibility settings

Sideloaded apps on Android 13 and later cannot turn on accessibility until restricted settings are allowed:

1. Open Android Settings → Apps → Ridevox.
2. Open the three-dot menu → **Allow restricted settings**.
3. Open Accessibility and enable **Ridevox**.

Without this, direct music and navigation tools still work for allowlisted apps, but tap/type/scroll will not.

## Allowlist

Settings → Allowed apps. The list starts empty. Add Google Maps, your music app, and any other app you want the assistant to open or operate. Allow all apps treats every installed app as allowed. Ridevox and Android Settings stay closed either way.

## Endpoints

Enter your own OpenAI-compatible LLM, STT, and TTS base URLs, keys, and models. Leave a speech key blank to reuse the LLM key.

Optional: Settings → Speech recognition → **TinyASR (on-device, Telegram)**. The default pack is English (`en-ru-uk`). Download it once; it is stored in app-private storage and checked against the published SHA-256. If the pack is missing, Ridevox says so and uses Parakeet or the STT server instead.

## Riding

Press the Cardo voice-dial button. Ridevox should open the headset microphone, listen, answer in the helmet, then drop the voice link so music returns. While it listens or speaks it ducks music by default; Settings can pause music or leave it alone, and Test speak checks the level. Say Stop, or tap the Stop chip during screen control, to cancel.

Screen control does not run on the lock screen. Unlock if Ridevox asks.
