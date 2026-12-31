Ridevox 0.1.1

Ridevox is distributed under GNU GPL version 3 only. See Ridevox-GPL-3.0.txt.

Ridevox is a hard fork of Sovervox (https://github.com/JCKGH/Sovervox),
imported from commit 31c40569394393817dd560e5fd8a8bc5bfd5a0f2.
Sovervox is Copyright (C) 2026 JCKGH and contributors, GPL-3.0-only.

Robot: Copyright (C) 2026 the Robot authors, GPL-3.0-only. In November 2026,
Sovervox adapted Robot v1.4.2's wake-phrase encoder, recent-audio buffer,
streaming speech callback and Kokoro/Kitten voice configuration. The assistant
popup and wake listener were also references. See docs/credits.md in the source.
Original source: https://github.com/picocryptfan/robot-assistant/tree/bf6aad757b212d9935d593daf73a2385053f6b2f

The bundled voice engine, models, phonetic data and Android dependencies retain
their own licenses. Optional speech and voiceprint models are separate downloads.

TinyASR (https://github.com/dkaraush/tinyasr, Apache-2.0) is an optional
on-device speech recognizer. Its language packs are downloaded on demand from
https://huggingface.co/TelegramMessenger/TinyASR and are not bundled.
See third-party/tinyasr-Apache-2.0.txt.
