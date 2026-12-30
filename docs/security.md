# Security model

Ridevox keeps Sovervox's lock-screen, confirmation, and prompt-injection rules, and adds an allowlist plus accessibility control.

## Allowlist

The allowlist starts empty. Code refuses to read UI or screenshots from, launch, or act in an app that is not allowed. Mid-task switches into a non-allowed app stop the UI loop. The model cannot edit the allowlist or operate Ridevox or Android Settings.

`media_control` uses system media keys and does not inspect another app. `play_music`, `play_podcast`, `navigate_to`, and `open_app` still require the target package to be allowed.

## Screen control

Accessibility automation is unavailable while the phone is locked. Password fields are reported as `[password]`. Taps whose labels look like send, pay, or delete ask for confirmation. The overlay collapses to Stop so it does not cover the app being operated.

## Lock screen

Android security is not bypassed. Riding-relevant direct actions that Android allows while locked — media keys, allowlisted playback, allowlisted navigation, flashlight, timers — can run. Anything that needs the unlocked UI gets a spoken unlock explanation.

## Headset

A headset session needs Bluetooth permission. After the session, Ridevox releases the voice link so music can resume. The optional wake word stays on the phone microphone.
