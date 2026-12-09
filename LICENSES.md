# Asset & Font Licenses (`LICENSES.md`)

Every font, icon, sound, and graphic asset is self-hosted inside the Android APK (`app/src/main/res/`) with zero external runtime fetches.

| Asset / Resource | Location | Source | License |
|---|---|---|---|
| **Noto Sans Arabic** (Variable TTF) | `app/src/main/res/font/noto_sans_arabic.ttf` | Google Fonts (installed via `font-util`) | SIL Open Font License 1.1 (`SIL OFL-1.1`) |
| **App Emblem Launcher Icon** | `app/src/main/res/drawable/img_dvos_icon_1796559010907.jpg` & `res/mipmap-*/ic_launcher*.png` | Generated via Google AI Studio image tool for this project | Commercial-use project asset (original generation) |
| **Modern Age Desert Strategy Map** | `app/src/main/res/drawable/img_modern_desert_map_1796562022840.jpg` | Generated via Google AI Studio image tool for this project | Commercial-use project asset (original generation) |
| **Founder Executive Portrait** | `app/src/main/res/drawable/img_founder_portrait_1796562023683.jpg` | Generated via Google AI Studio image tool for this project | Commercial-use project asset (original generation) |
| **Decision Card Artwork (Growth / Stability / Crisis)** | `app/src/main/res/drawable/img_card_growth_1796562023566.jpg`, `img_card_stability_1796562024035.jpg`, `img_card_crisis_1796562024637.jpg` | Generated via Google AI Studio image tool for this project | Commercial-use project asset (original generation) |
| **Material Icons (Core & Extended)** | Bundled via `androidx.compose.material:material-icons-*` | Google Material Symbols / AndroidX | Apache License 2.0 |
| **6 Procedural Sound Cues** | `com.deathvalleyos.game.state.GameAudioAndHaptics` (`AudioTrack` PCM sine synthesis) | Synthesized mathematically at runtime in Kotlin | Original project code (Apache-2.0 compatible / zero external samples) |
| **2D & 3D World Geometry** | `World2DCanvas.kt` (Compose Canvas) & `World3DGLView.kt` (GLES 2.0 primitives) | Procedural Kotlin geometry & shaders | Original project code |
