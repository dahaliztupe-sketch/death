# وادي الموت (Death Valley OS)

A native Android game about surviving as a startup founder: 60 in-game months, from a garage to a legacy, played through monthly decisions. Arabic-first, right-to-left, offline.

## What this repository is

This is the Android source of the Death Valley OS game, ported from the earlier web build to Kotlin + Jetpack Compose. It is the game's home repository.

## Current stage

- Two commits. The Android source was imported from a Google AI Studio Android workspace on 2026-12-09.
- Source only. CI builds and tests every push and pull request (see below); no release build is published and there is no APK in Releases.
- Not verified on a physical device. Real-device frame timings and outdoor readability are still marked unverified (see `DEVIATIONS.md`, item 5).
- Saves are local only. `AndroidManifest.xml` requests no `INTERNET` permission, so the app makes no network calls.

## Requirements

- JDK 21 (Robolectric 4.16 needs Java 21 to run the SDK 36 tests; the app itself still targets Java 11 source compatibility)
- Android SDK with API 36 (compileSdk 36, minSdk 24, targetSdk 36)
- Gradle 9.3.1 (the wrapper in `gradle/wrapper` pins this version)

Toolchain versions live in `gradle/libs.versions.toml` (Android Gradle Plugin 9.1.1, Kotlin 2.4.21).

## Build and test

```bash
./gradlew :app:assembleDebug      # debug APK -> app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest  # JVM + Robolectric tests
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

- `app/src/main/java/com/deathvalleyos/game/` - Compose UI, game state and saves, Arabic copy rules, audio
- `app/src/test/` - JVM, reproducibility and Robolectric (360x640 RTL) tests
- `app/src/main/res/` - resources, fonts, icons
- `public/assets/` - bundled offline art used by the game
- `gradle/libs.versions.toml` - dependency versions

## Documentation

- `DEPS.md` - dependency ledger and why each dependency is needed
- `DEVIATIONS.md` - every deviation from the original web brief, with the approval that covers it
- `LICENSES.md` - third-party licenses
- `docs/RELEASE.md` - debug and release keystores, signing environment variables, CI secrets

There is no `LICENSE` file in this repository; it is private and all rights are reserved by the owner.
