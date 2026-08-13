# PA

PA is a private, local-first Android manager for a Samsung Galaxy S21+. It
combines an encrypted personal ledger, notification inbox, focus automation,
biometric application lock, and offline Google LiteRT-LM briefings.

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

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and
[docs/DEVICE_SETUP.md](docs/DEVICE_SETUP.md) for design and sideloading notes.
