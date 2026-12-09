# Dependencies Ledger (`DEPS.md`)

All dependencies are native Android / Jetpack / Moshi / Coroutines libraries pre-declared in `gradle/libs.versions.toml`. Zero third-party network, analytics, or paid SDKs are enabled in the APK (`firebase-ai`, `firebase-firestore`, `retrofit`, `okhttp`, `room` are explicitly commented out in `app/build.gradle.kts`).

| Dependency | Version | Purpose | Why Platform Built-In Alone Is Insufficient |
|---|---|---|---|
| `androidx.compose.material3` + `ui` + `material-icons-extended` | BOM `2024.09.00` | Declarative RTL UI, M3 NavigationBar, accessible touch targets | Core Android Compose UI framework |
| `androidx.activity:activity-compose` | `1.10.1` | `enableEdgeToEdge()`, `BackHandler` | Required for Compose Activity lifecycle & predictive/subscreen back |
| `androidx.lifecycle:lifecycle-viewmodel-compose` & `runtime-compose` | `2.8.7` | `ViewModel` + `collectAsStateWithLifecycle` | Lifecycle-safe `StateFlow` collection |
| `com.squareup.moshi:moshi-kotlin` (+ KSP `moshi-kotlin-codegen`) | `1.15.2` | Compile-time JSON adapters for `SaveCodec` (`RunState` + `SettingsState`) | Android `org.json` lacks compile-time type-safe Kotlin data-class serialization |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.10.2` | Deliberate `280ms` stillness pause & off-main-thread `AudioTrack` synthesis | Structured concurrency for UI timing & PCM audio |
| `junit`, `robolectric`, `androidx.compose.ui:ui-test-junit4` | `4.13.2` / `4.16.1` | Test-only JVM simulation, reproducibility, calibration, and `360x640` RTL UI tests | Never shipped in release APK (`testImplementation`) |
