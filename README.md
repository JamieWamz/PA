# PA: private, on-device personal manager for Android

**An encrypted personal ledger, notification inbox and offline AI briefings that
never leave the phone.** PA reads mobile-money SMS and notification alerts,
turns them into a searchable encrypted ledger, and generates daily briefings with
an on-device LLM. There is no cloud, telemetry or analytics.

![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF)
![Android](https://img.shields.io/badge/Android-API%2028%E2%80%9336-3DDC84)
![SQLCipher](https://img.shields.io/badge/storage-SQLCipher%20%2B%20Keystore-blue)
![LiteRT-LM](https://img.shields.io/badge/AI-on--device%20LiteRT--LM-orange)

---

## Download

[**⬇ PA v0.2.0 APK**](https://github.com/JamieWamz/PA/raw/refs/heads/main/PA-v0.2.0-sideload.apk)
(minified ARM64 sideload build, debug-signed for personal installation)

SHA-256: `f6bf509d33b6b7fa6471aa249d3a04b8b23292d06f3857a67d50fafee9f60bb1`

## Features

- **Encrypted ledger** built from mobile-money transaction alerts, with
  contact-name matching, search and filters, and export to a paginated PDF
  statement or CSV.
- **Notification inbox** with opt-in capture, backfill of active notifications,
  and search.
- **SMS indexing.** Opt-in and read-only, capped at 2,000 received messages,
  deduplicated in the encrypted database.
- **Offline AI briefings** via Google LiteRT-LM, scheduled with WorkManager and
  never requiring a network connection.
- **Biometric app lock** and focus automation.

## Engineering highlights

- **Encryption boundary.** A random 256-bit database secret is wrapped with an
  AES-GCM Android Keystore key, and only the wrapped bytes are stored. SQLCipher
  receives the unwrapped secret at construction. Biometrics gate app access
  without blocking background capture after device unlock.
- **Safe root operations.** Only sealed `RootCommand` values reach `su`. Package
  names are validated, commands time out, and output is bounded. Raw shell
  never crosses the UI boundary.
- **Clean architecture without a DI framework.** Platform services emit domain
  values, repositories expose cold `Flow` streams, and ViewModels produce
  immutable UI state rendered by Jetpack Compose. `AppContainer` is the single
  composition root, so services are easy to swap in tests.
- **Privacy by construction.** Every sensitive permission (notifications, SMS,
  contacts) is separately opt-in, and all content stays on the device.

## Build

Android Studio with JDK 21 and Android SDK 36, or:

```shell
./gradlew testDebugUnitTest assembleDebug   # → app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleSideload                  # smaller personal-distribution APK
```

The LiteRT-LM model is not in Git because of its size and license. To enable
generation, add a license-compatible `pa-manager.litertlm` under
`app/src/main/assets/models/` before building. Everything else works without it.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and
[docs/DEVICE_SETUP.md](docs/DEVICE_SETUP.md).

## Author

Built by **Mundia Wamuyuwa**, a software engineer in Kitwe, Zambia.
Contact: [wamuyuwamundia@gmail.com](mailto:wamuyuwamundia@gmail.com)
