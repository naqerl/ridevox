# Architecture

```text
app/src/main/java/app/ridevox/assistant/
├── assistant/      AssistantController (turn loop, lock/taint/allowlist gates), OfflineFastPath
├── config/         ConfigStore, SecretStore
├── control/        AppAllowlist, AgentLoopGuard, RidevoxAccessibilityService, UiTree
├── integrations/   Home Assistant, CalDAV, notes, weather, geocode
├── llm/            OpenAiClient, ToolDefinitions
├── security/       SecurityPolicy
├── system/         Device actions, media, maps
├── ui/             MainActivity, overlay, settings
└── voice/          VoiceInteraction session, headset link, SpeechEngine, optional wake word
```

A headset button starts `ACTION_VOICE_COMMAND`. Ridevox opens the HFP/SCO voice link, records from the headset microphone, then releases the link when the session ends so A2DP can resume. The optional wake listener stays on the phone microphone and is not used as a headset wake word.

Direct tools run first. UI automation is the fallback and always re-checks the allowlist, including after the foreground app changes. Screen control is refused while the keyguard is locked. App-control actions do not show a confirmation card. When memory is on, each unlocked turn sends a stable system prompt, the OptChat view, then only the current turn.
