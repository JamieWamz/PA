# Architecture

PA is a single application module organized by feature, with explicit domain,
data, and platform boundaries. `AppContainer` is the composition root; it keeps
construction visible and makes services replaceable in tests without a runtime
dependency-injection framework.

## Data flow

1. Android services convert platform events to domain values.
2. Repositories own persistence and expose cold `Flow` streams.
3. ViewModels combine streams into immutable UI state.
4. Compose renders state and sends intent-like callbacks back to ViewModels.

The encrypted database is the source of truth. WorkManager jobs can recompute
briefings, but no job requires a network connection.

## Encryption boundary

A random 256-bit database secret is generated once. Android Keystore wraps the
secret using AES-GCM, and only wrapped bytes are stored in preferences. The
unwrapped secret is passed to SQLCipher during database construction and then
cleared when possible. The Keystore key requires an unlocked device but is not
tied to each biometric prompt: background notification capture and scheduled
briefings must keep working after the user has unlocked Android.

BiometricPrompt is therefore an application-access gate, not the database-key
provider. Setting a delayed lock changes only the access gate.

## Root boundary

Only sealed `RootCommand` values can reach `su`. Package names are validated,
commands have a short timeout, stdout is bounded, and operations return a
structured result. PA never accepts raw shell entered by the UI.

## Model packaging

LiteRT-LM requires the model on a filesystem path. `AssetModelInstaller` copies
`assets/models/pa-manager.litertlm` to private no-backup storage, then inference is
created lazily. A production model file is intentionally outside Git history
because of model size and license terms.
