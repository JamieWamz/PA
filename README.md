# PA

PA is a private, local-first Android manager for a Samsung Galaxy S21+. It
combines an encrypted personal ledger, notification inbox, focus automation,
biometric application lock, and offline Google LiteRT-LM briefings.

The encrypted ledger can be exported on demand as a paginated PDF statement or
standards-compatible CSV through Android's system file picker.

## Download

[**⬇ Download PA v0.1.0 APK**](https://github.com/JamieWamz/PA/raw/refs/heads/main/PA-v0.1.0-sideload.apk)

This is the verified, minified ARM64 sideload build for the Galaxy S21+.
It is signed with the standard Android debug certificate for personal installation.

**SHA-256:** `329d0bacb0ce892cb65b29af678a89e428b4c2167be92312112bdd6108e4cf01`

The large LiteRT-LM model is not embedded in this download. All other features
work offline; AI generation becomes available in builds containing the licensed
`pa-manager.litertlm` asset.

## Principles

- Internet capability is available, but there is no analytics, advertising,
  telemetry, automatic upload, or cloud sync.
- SQLCipher-encrypted Room database with a random key wrapped by Android
  Keystore.
- Typed and allow-listed root operations; arbitrary shell text never crosses
  the UI boundary.
- Notification access is opt-in and content stays on device.
- Existing SMS import is separately opt-in, read-only, bounded to 2,000 received
  messages, and deduplicated in the encrypted database. Android or the device
  installer may refuse this restricted permission.
- Contacts access is opt-in and used only to attach local names to phone numbers
  found in mobile-money transaction alerts.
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
