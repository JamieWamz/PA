# PA

PA is a private, local-first Android manager for a Samsung Galaxy S21+. It
combines an encrypted personal ledger, notification inbox, focus automation,
biometric application lock, and offline Google LiteRT-LM briefings.

## Download

[**⬇ Download PA v0.1.0 APK**](https://github.com/JamieWamz/PA/raw/refs/heads/main/PA-v0.1.0-sideload.apk)

This is the verified, minified ARM64 sideload build for the Galaxy S21+.
It is signed with the standard Android debug certificate for personal installation.

**SHA-256:** `db2512b62e3bdcbc1434648e0714a0d5717da653afd6242f22c2eee3ca295217`

The large LiteRT-LM model is not embedded in this download. All other features
work offline; AI generation becomes available in builds containing the licensed
`pa-manager.litertlm` asset.

## Principles

- No network permission, analytics, advertising, telemetry, or cloud sync.
- SQLCipher-encrypted Room database with a random key wrapped by Android
  Keystore.
- Typed and allow-listed root operations; arbitrary shell text never crosses
  the UI boundary.
- Notification access is opt-in and content stays on device.
- AI inference is offline. The user supplies a license-compatible LiteRT-LM
  `.litertlm` asset before producing a release build.

## Build

Use Android Studio with JDK 21 and Android SDK 36, or run:

```shell
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`. The
smaller personal-distribution APK can be built with `./gradlew assembleSideload`.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and
[docs/DEVICE_SETUP.md](docs/DEVICE_SETUP.md) for design and sideloading notes.
