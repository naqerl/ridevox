# Building from source

## Prerequisites

- JDK 21
- Android SDK with `compileSdk 37`, `buildToolsVersion 35.0.0`, `minSdk 34`
- `curl`, `tar`, `bzip2`, `sha256sum`

## Fetch the pinned native pieces

```bash
./tools/fetch_voice_assets.sh
```

## Test and build

```bash
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

The APK lands at `app/build/outputs/apk/debug/app-debug.apk`. Release builds stay unsigned unless `keystore.properties` is present. Ridevox does not use the upstream Sovervox signing key.
