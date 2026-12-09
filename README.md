# وادي الموت (Death Valley OS)

A native Android game about surviving as a startup founder: 60 in-game months, from a garage to a legacy, played through monthly decisions. Arabic-first, right-to-left, offline.

## What this repository is

This is the Android source of the Death Valley OS game, ported from the earlier web build to Kotlin + Jetpack Compose. It is the game's home repository.

## Current stage

- Two commits. The Android source was imported from a Google AI Studio Android workspace on 2026-12-09.
- Source only. There is no CI workflow, no release build published, and no APK in Releases.
- Not verified on a physical device. Real-device frame timings and outdoor readability are still marked unverified (see `DEVIATIONS.md`, item 5).
- Saves are local only. `AndroidManifest.xml` requests no `INTERNET` permission, so the app makes no network calls.

## Requirements

- JDK 17 or newer
- Android SDK with API 36 (compileSdk 36, minSdk 24, targetSdk 36)
- Gradle 9.3.1 (the wrapper in `gradle/wrapper` pins this version)

Toolchain versions live in `gradle/libs.versions.toml` (Android Gradle Plugin 9.1.1, Kotlin 2.4.21).

## Build and test

```bash
./gradlew :app:assembleDebug      # debug APK -> app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest  # JVM + Robolectric tests
./verify.sh                       # both of the above, then prints the APK size
```

The debug build uses `./debug.keystore`, which is gitignored and not part of the repository, so a fresh clone needs that file (or a local signing config) before `assembleDebug` will succeed.

A release build reads the keystore from the environment: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` (`app/build.gradle.kts`).

## Layout

- `app/src/main/java/com/example/` - Compose UI, game state and saves, Arabic copy rules, audio
- `app/src/test/` - JVM, reproducibility and Robolectric (360x640 RTL) tests
- `app/src/main/res/` - resources, fonts, icons
- `public/assets/` - bundled offline art used by the game
- `gradle/libs.versions.toml` - dependency versions

## Documentation

- `DEPS.md` - dependency ledger and why each dependency is needed
- `DEVIATIONS.md` - every deviation from the original web brief, with the approval that covers it
- `LICENSES.md` - third-party licenses

There is no `LICENSE` file in this repository; it is private and all rights are reserved by the owner.
