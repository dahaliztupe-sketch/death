# Release builds and signing

The CI workflow (`.github/workflows/android-ci.yml`) builds **debug** APKs only. There is no
release signing in CI, no publishing step, and no Play Store upload.

## Debug keystore

`app/build.gradle.kts` signs the debug build with `<repo>/debug.keystore` (password `android`,
alias `androiddebugkey`). That file is gitignored, so it is never committed. CI generates a
throwaway one on every run with `keytool`. To build locally, generate your own the same way:

```bash
keytool -genkeypair -v -keystore debug.keystore -storetype JKS \
  -storepass android -keypass android -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

## Release keystore (one-time, kept offline)

Generate the upload key **outside** this repository, for example in `~/keys/`:

```bash
keytool -genkeypair -v -keystore ~/keys/my-upload-key.jks -storetype JKS \
  -storepass '<store-password>' -keypass '<key-password>' \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Death Valley OS, O=Death Valley OS, C=EG"
```

Rules:

- The key alias must be `upload`: `app/build.gradle.kts` hard-codes it.
- Keep the `.jks` and both passwords out of the repository. `.gitignore` already excludes
  `*.jks`, `*.keystore` and `debug.keystore`.
- Back the keystore up somewhere safe. If it is lost, an app already published under this
  `applicationId` cannot be updated (Play requires the same signing key, or a registered
  upload-key reset).
- `applicationId` is `com.deathvalleyos.game`. Change it before the first release if you want a
  different id; it cannot be changed for an app that is already published.

## Environment variables the release build reads

`app/build.gradle.kts` reads three variables:

| Variable | Meaning |
| --- | --- |
| `KEYSTORE_PATH` | Path to the `.jks` file. Defaults to `<repo>/my-upload-key.jks` if unset. |
| `STORE_PASSWORD` | Keystore password. |
| `KEY_PASSWORD` | Key password (for the `upload` alias). |

Build locally:

```bash
KEYSTORE_PATH=~/keys/my-upload-key.jks \
STORE_PASSWORD='<store-password>' \
KEY_PASSWORD='<key-password>' \
./gradlew :app:assembleRelease
```

The signed APK lands in `app/build/outputs/apk/release/`. Verify it with
`apksigner verify --print-certs app/build/outputs/apk/release/*.apk`.

## If release builds ever move to GitHub Actions

Store the keystore as a base64 secret, write it to a file inside the job, and point
`KEYSTORE_PATH` at that file; store `STORE_PASSWORD` and `KEY_PASSWORD` as separate repository
secrets. Suggested secret names: `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`.

```bash
echo "$RELEASE_KEYSTORE_BASE64" | base64 -d > "$RUNNER_TEMP/upload-key.jks"
export KEYSTORE_PATH="$RUNNER_TEMP/upload-key.jks"
```

Never echo a secret, never commit a keystore, and never print the decoded file in a workflow log.
No such workflow exists yet; add one only when a release is actually being cut.
