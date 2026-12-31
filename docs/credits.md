# Credits

**Sovervox:** Ridevox is a hard fork of [Sovervox](https://github.com/JCKGH/Sovervox) at commit `31c40569394393817dd560e5fd8a8bc5bfd5a0f2`. Sovervox is Copyright (C) 2026 JCKGH and contributors, [GPL-3.0-only](https://github.com/JCKGH/Sovervox/blob/main/LICENSE). Ridevox keeps that license and the original notices.

**Robot:** In November 2026, Sovervox adapted parts of Robot v1.4.2's [wake-phrase encoder](https://github.com/picocryptfan/robot-assistant/blob/bf6aad757b212d9935d593daf73a2385053f6b2f/robot/core/src/main/java/app/heyrobot/core/SentencePiece.kt), [recent-audio buffer](https://github.com/picocryptfan/robot-assistant/blob/bf6aad757b212d9935d593daf73a2385053f6b2f/robot/voice/src/main/java/app/heyrobot/voice/WakeWord.kt#L340-L372), [streaming speech callback](https://github.com/picocryptfan/robot-assistant/blob/bf6aad757b212d9935d593daf73a2385053f6b2f/robot/voice/src/main/java/app/heyrobot/voice/TtsCallback.java) and [Kokoro/Kitten voice configuration](https://github.com/picocryptfan/robot-assistant/blob/bf6aad757b212d9935d593daf73a2385053f6b2f/robot/voice/src/main/java/app/heyrobot/voice/SherpaTextToSpeech.kt#L397-L418). Robot was also a reference for the assistant popup and wake listener. Original code: Copyright (C) 2026 the Robot authors, [GPL-3.0-only](https://github.com/picocryptfan/robot-assistant/blob/bf6aad757b212d9935d593daf73a2385053f6b2f/LICENSE).

**On-device inference:** [`sherpa-onnx`](https://github.com/k2-fsa/sherpa-onnx) and [ONNX Runtime](https://onnxruntime.ai/).

**Models:** NVIDIA NeMo [Parakeet](https://huggingface.co/nvidia/parakeet-tdt-0.6b-v3) (STT), [Kokoro](https://huggingface.co/hexgrad/Kokoro-82M) and Kitten TTS (speech), [TitaNet](https://huggingface.co/nvidia/speakerverification_en_titanet_large) (voiceprint), [Silero VAD](https://github.com/snakers4/silero-vad).

**TinyASR:** optional on-device speech recognition from Telegram. Runtime: [dkaraush/tinyasr](https://github.com/dkaraush/tinyasr). Language packs: [TelegramMessenger/TinyASR](https://huggingface.co/TelegramMessenger/TinyASR). Apache License 2.0. Ridevox does not bundle the packs; Settings downloads the selected pack and verifies its published SHA-256.

**Data and services:** [`espeak-ng`](https://github.com/espeak-ng/espeak-ng) phonetic tables, [Open-Meteo](https://open-meteo.com/), [OpenStreetMap Nominatim](https://nominatim.org/), [HERE WeGo](https://wego.here.com/).

**Protocols:** the Joplin E2EE (JED01/StringV1) notes format, CalDAV/CardDAV, and the OpenAI chat-completions shape that every compatible server implements.

**Plumbing:** AndroidX, Jetpack Compose, CameraX, Media3, OkHttp, Kotlin and Coroutines.

**Freedive:** [Freedive](https://github.com/LarryWg/freedive) (MIT) was an optional reference for accessibility-based control. Ridevox does not include Freedive code.

## License details

Ridevox itself is **GPL-3.0-only** — see [`LICENSE`](../LICENSE). Bundled notices are in [`app/src/main/assets/licenses/`](../app/src/main/assets/licenses/) and are included in the APK.
