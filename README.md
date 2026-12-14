# وادي الموت (Death Valley OS)

A native Android pixel-art IT helpdesk & startup survival game: 60 in-game months across 4 chapters, played through deterministic 3-ticket helpdesk shifts (SOP binder, simulated device terminal, 4-field resolution notes, and policy escalations) alongside company finance, team promises, product sprints, and quarterly boardrooms. Arabic-first (Neutral Modern Standard Arabic), right-to-left, offline.

## What this repository is

This is the Android source of the Death Valley OS game (`وادي الموت`), written in Kotlin + Jetpack Compose with a pure 2D Compose pixel-art office floor (`ui/office/`) replacing the earlier 3D view.

## Current stage

- Offline-first native Android build (`com.deathvalleyos.game`).
- Saves are local only (`run_v1.json`, `settings_v1.json`, `archive_v1.json`, `SCHEMA_VERSION = 5`). `AndroidManifest.xml` requests only `VIBRATE` and zero `INTERNET` permission, so the app makes no network calls.
- Not verified on a physical device. Real-device frame timings, audio output, and outdoor daylight readability are marked unverified in `DEVIATIONS.md`.

## Requirements

- JDK 21 (Robolectric 4.16.1 needs Java 21 to run the SDK 36 tests; the app itself targets Java 11 source compatibility)
- Android SDK with API 36 (`compileSdk 36`, `minSdk 24`, `targetSdk 36`)
- Gradle 9.3.1 (the wrapper in `gradle/wrapper` pins this version)

Toolchain versions live in `gradle/libs.versions.toml` (Android Gradle Plugin 9.1.1, Kotlin 2.4.21).

## Build and test

```bash
./gradlew :app:assembleDebug      # debug APK -> app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest  # JVM + Robolectric (360x640 & 800x400 RTL) tests
./verify.sh                       # both of the above, then prints the APK size
```

The debug build uses `./debug.keystore`, which is gitignored and not part of the repository, so a fresh clone needs that file before `assembleDebug` will succeed. Generate it with the `keytool` command in `docs/RELEASE.md`; CI does the same on every run.

A release build reads the keystore from the environment: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` (`app/build.gradle.kts`). How to create the keystore, which secrets are needed and how to keep them out of git: `docs/RELEASE.md`.

## Continuous integration

`.github/workflows/android-ci.yml` runs on every push and pull request to `main` (and on manual dispatch):

1. checks out the repository, sets up JDK 21, Gradle (with build caching) and the Android SDK;
2. generates a throwaway `debug.keystore` with `keytool` - no keystore is committed;
3. runs `./gradlew :app:testDebugUnitTest`;
4. builds `./gradlew :app:assembleDebug` and uploads the APK as the `death-valley-os-debug-apk` workflow artifact (14-day retention).

The build is debug-only. There is no release signing and no publishing step in CI.

## Layout

- `app/src/main/java/com/deathvalleyos/game/sim/` - Pure Kotlin deterministic simulation, ticket catalog (36 tickets), `FakeShell`, `TicketGrader`, `NoteGrader`, `ShiftPolicyBot`, `CalibrationAndRepro`
- `app/src/main/java/com/deathvalleyos/game/state/` - `GameViewModel`, atomic `SaveCodec` (Schema v5), synthesized `GameAudioAndHaptics`
- `app/src/main/java/com/deathvalleyos/game/ui/` - Jetpack Compose RTL UI, `PixelChrome`, `ui/helpdesk/` shift screens, `ui/office/` pixel-art office sprites & floor overlay
- `app/src/main/java/com/deathvalleyos/game/i18n/` - Centralized `TagAr` strings, Bidi isolation, and `RegisterRules` MSA audit
- `app/src/test/` - 80 JVM, SHA-256 determinism, 1,200-run calibration, and Robolectric RTL tests
- `app/src/main/res/` - resources, fonts, adaptive launcher icons

## Documentation

- `docs/HELPDESK.md` - Pixel-art IT helpdesk architecture, grading formula, 20 shell commands, 36 tickets, Schema v5 notes
- `DEPS.md` - dependency ledger (zero dependency or permission changes)
- `DEVIATIONS.md` - design record and unverified physical-device checklist
- `LICENSES.md` - third-party licenses
- `docs/RELEASE.md` - debug and release keystores, signing environment variables, CI secrets

There is no `LICENSE` file in this repository; it is private and all rights are reserved by the owner.
