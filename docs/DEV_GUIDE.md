# StrikeMotion Developer Guide

Technical documentation for building, testing, extending, and releasing **StrikeMotion** (`com.kodersoft` / `com.aistudio.strikemotion.vxrkqp`).

---

## Table of Contents

1. [Tech Stack & Toolchain](#tech-stack--toolchain)
2. [Local Environment Setup](#local-environment-setup)
3. [Building & Running](#building--running)
4. [Testing & Static Analysis](#testing--static-analysis)
5. [Architecture Overview](#architecture-overview)
6. [Motion & External TV Pipelines](#motion--external-tv-pipelines)
7. [Persistence, Auth & Cloud Firestore](#persistence-auth--cloud-firestore)
8. [Adding a New Game](#adding-a-new-game)
9. [Versioning & CI/CD Release Pipeline](#versioning--cicd-release-pipeline)

---

## Tech Stack & Toolchain

Defined in [gradle/libs.versions.toml](file:///c:/repo/strike-motion/gradle/libs.versions.toml) and [app/build.gradle.kts](file:///c:/repo/strike-motion/app/build.gradle.kts):

- **Android Gradle Plugin**: `9.1.1`
- **Kotlin**: `2.4.21` (with `kotlin-compose` plugin and KSP `2.3.14`)
- **SDK Targets**: `compileSdk` 36 (minor API 1), `targetSdk` 36, `minSdk` 24
- **Java Compatibility**: Source/Target `VERSION_11` (CI builds with JDK 21 Temurin)
- **UI**: Jetpack Compose (BOM `2024.09.00`), Material 3, Navigation Compose `2.8.9`
- **Camera & ML**: CameraX `1.5.0` (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`), ML Kit Pose Detection `18.0.0-beta5`
- **Local Storage**: Room `2.7.0` (with KSP compiler), DataStore Preferences `1.1.7`
- **Backend & Auth**: Firebase BoM `35.1.0` (`firebase-auth`, `firebase-firestore`), AndroidX Credential Manager `1.5.0`, Google Identity (`googleid` `1.1.1`)
- **Testing**: JUnit 4 `4.13.2`, Robolectric `4.16.1`, `kotlinx-coroutines-test` `1.10.2`, Compose UI Test, Espresso `3.7.0`, `@firebase/rules-unit-testing` (`firestore.test.js`)

---

## Local Environment Setup

### 1. Prerequisites
- **Android Studio** (or Android SDK Platform 36 + Build-Tools)
- **JDK 21** (recommended, matching CI) or JDK 11+
- **Node.js** *(optional, for running Firestore security rules tests against the Firebase Emulator)*

### 2. Secrets & `.env`
The project uses the Secrets Gradle Plugin (`com.google.android.libraries.mapsplatform.secrets-gradle-plugin`) configured in [app/build.gradle.kts](file:///c:/repo/strike-motion/app/build.gradle.kts) to read `.env` (falling back to `.env.example`):

```bash
cp .env.example .env
```

- `GEMINI_API_KEY`: Optional placeholder in `.env.example` (commented out by default).
- `FIREBASE_APPCHECK_DEBUG_TOKEN`: Listed in `secrets.ignoreList`.

### 3. Firebase Configuration (`google-services.json`)
`app/google-services.json` is not required for local compilation. [app/build.gradle.kts](file:///c:/repo/strike-motion/app/build.gradle.kts) uses `MissingGoogleServicesStrategy.WARN` and injects an empty `default_web_client_id` string resource fallback if `google-services.json` is absent.

To enable live Google Sign-In and Cloud Firestore sync locally, place your Firebase `google-services.json` in `app/`.

### 4. Signing Keystores
- **Debug**: Uses `debug.keystore` at the repo root (`storePassword`/`keyPassword`: `"android"`, `keyAlias`: `"androiddebugkey"`).
- **Release**: Configured via environment variables:
  - `KEYSTORE_PATH` (defaults to `${rootDir}/my-upload-key.jks`)
  - `STORE_PASSWORD`
  - `KEY_PASSWORD`
  - `keyAlias` is `"upload"`

---

## Building & Running

```bash
# Build Debug APK
./gradlew :app:assembleDebug

# Install Debug APK on a connected device/emulator
./gradlew :app:installDebug

# Build Release APK and AAB (requires release signing env vars)
./gradlew :app:assembleRelease :app:bundleRelease
```

---

## Testing & Static Analysis

### Android Unit Tests
The suite includes 30+ unit and Robolectric tests covering game physics engines, scoring serializers, gesture helpers, and dashboard builders:

```bash
./gradlew :app:testDebugUnitTest
```

### Android Instrumented Tests
Requires a connected device or Android emulator:

```bash
./gradlew :app:connectedDebugAndroidTest
```

### Firestore Security Rules Tests
[firebase.json](file:///c:/repo/strike-motion/firebase.json) configures the Firestore emulator on `127.0.0.1:8085` and points to [firestore.rules](file:///c:/repo/strike-motion/firestore.rules). Run [firestore.test.js](file:///c:/repo/strike-motion/firestore.test.js) with the emulator running:

```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

### Code Formatting & Detekt
- Editor formatting rules are defined in `.editorconfig`.
- Detekt rules are configured in `config/detekt/detekt.yml`.

---

## Architecture Overview

### Entry Point & Navigation
- `MainActivity` sets edge-to-edge UI, applies `ScreenOrientationOption` (`AUTO`, `LANDSCAPE_TV`, `PORTRAIT`), and hosts `StrikeMotionAuthGate`.
- `StrikeMotionApp` (`app/src/main/java/com/kodersoft/StrikeMotionApp.kt`) sets up the `NavHost`, manages the shared `PoseCameraView`, `ExternalTvDisplayManager`, and hands-free lobby check-in (`LobbyGestureTracker`).
- Routes are defined in [AppRoutes.kt](file:///c:/repo/strike-motion/app/src/main/java/com/kodersoft/AppRoutes.kt) and wired across three navigation graphs:
  - `BowlingAndCoreNavGraph.kt` (Home, Bowling, Calibration, Settings, Hall of Fame, Play History, Pro Shop, Tutorial)
  - `ArcadeGamesNavGraph.kt`
  - `ArcadeStarterPackNavGraph.kt`

### Dependency Injection
Manual app-scoped DI is implemented in [AppContainer.kt](file:///c:/repo/strike-motion/app/src/main/java/com/kodersoft/core/di/AppContainer.kt), providing lazy singletons for:
- `BowlingDatabase` (Room)
- `ScoreRepository`
- `SettingsRepository`
- `strikeMotionViewModelFactory` (for `StrikeMotionViewModel`)

### Package Layout (`com.kodersoft`)
- `core/audio/`: `ArcadeAudioDirector`, `ArcadeSoundEngine`, `ArcadeVoiceAnnouncer`
- `core/auth/`: `AuthScreen`, `GoogleAuthHelper`, `StrikeMotionAuthSession`
- `core/data/`: `BowlingDatabase`, `BowlingMigrations`, `BowlingDao`, `ScoreRepository`, `SettingsRepository`, `SpecialLaneRepository`, `CloudSyncRepository`, `CloudSyncViewModel`, `FirestoreErrorHandler`, `ScorecardSerializer`
- `core/model/`: `GameModels`, `ProgressionModels`, `RewardModels`, `CloudModels`
- `core/motion/`: `PoseCameraView`, `BodyCalibrationProcessor`, `DashboardMotionProcessor`, `HandsFreeMenuGestureHelper`, `OneEuroFilter`, `PlayerBiometricMatcher`
- `core/tv/`: `ExternalTvDisplayManager`, `TvAlleyPresentation`, `TvBroadcastRegistry`, and per-group TV broadcast content composables
- `core/ui/`: Shared arcade components, bowler avatar canvas, overlays, and theme
- `games/dashboard/`: `HomeScreen`
- `games/registry/`: `GameCatalog` (single source of truth for all 28 games)
- `games/<game_name>/`: Self-contained game physics, state, and Compose UI

---

## Motion & External TV Pipelines

### Pose Tracking (`core/motion/`)
- `PoseCameraView` binds CameraX to ML Kit Pose Detection and emits `PoseSnapshot` streams.
- `OneEuroFilter` smooths landmark coordinates to balance responsiveness and jitter reduction.
- `BodyCalibrationProcessor` validates framing and body visibility.
- `PlayerBiometricMatcher` identifies returning/checked-in players in the hands-free lobby.
- `HandsFreeMenuGestureHelper` & `DashboardMotionProcessor` translate hand dwell/cursor movement into hub navigation.

### External TV Display (`core/tv/`)
- `ExternalTvDisplayManager` detects secondary displays and manages `TvAlleyPresentation`.
- `TvBroadcastRegistry` & `TvLobbyContextFlows` coordinate what is rendered on the TV (standby lobby, hub mirror, or active game broadcast).

---

## Persistence, Auth & Cloud Firestore

- **Local Persistence**:
  - `BowlingDatabase` (Room) stores match history and arcade game records (`BowlingEntities.kt`, `ArcadeMatchEntities.kt`).
  - `SettingsRepository` (DataStore) stores user preferences, dashboard layout/sort/theme, and orientation settings.
- **Cloud Sync**:
  - Authenticated via Firebase Auth + AndroidX Credential Manager (`GoogleAuthHelper`).
  - Offline play uses `OFFLINE_LOCAL_USER_ID` (`"local_offline"`).
  - Firestore schema is documented in [firebase-blueprint.json](file:///c:/repo/strike-motion/firebase-blueprint.json) (`UserCloudProfile`, match history, and leaderboard entries) and enforced by [firestore.rules](file:///c:/repo/strike-motion/firestore.rules).

---

## Adding a New Game

As documented in [GameCatalog.kt](file:///c:/repo/strike-motion/app/src/main/java/com/kodersoft/games/registry/GameCatalog.kt):

1. Add a `GameId` enum entry and `GameCatalogEntry` in `GameCatalog.kt`.
2. Create a package under `app/src/main/java/com/kodersoft/games/<yourgame>/` for your engine/physics, state, setup screen, and arena screen.
3. Add setup and arena route constants in [AppRoutes.kt](file:///c:/repo/strike-motion/app/src/main/java/com/kodersoft/AppRoutes.kt).
4. Register the game in `TvLobbyGame`, `SETUP_ROUTE_TO_GAME`, and `maxLobbyPlayers()` in [StrikeMotionApp.kt](file:///c:/repo/strike-motion/app/src/main/java/com/kodersoft/StrikeMotionApp.kt), plus TV broadcast content in `core/tv/` if applicable.
5. Bind the setup and arena routes in `ArcadeGamesNavGraph.kt` (or `ArcadeStarterPackNavGraph.kt`).
6. Add unit tests for your game's physics/engine under `app/src/test/java/com/kodersoft/games/<yourgame>/`.

---

## Versioning & CI/CD Release Pipeline

- **Versioning**: Managed by **Nerdbank.GitVersioning** via [version.json](file:///c:/repo/strike-motion/version.json) (base `1.0`). In [app/build.gradle.kts](file:///c:/repo/strike-motion/app/build.gradle.kts), `versionName` and `versionCode` resolve from Gradle properties (`-PversionName`, `-PversionCode`), environment variables (`VERSION_NAME`, `VERSION_CODE`, `NBGV_*`), or fall back to `version.json`.
- **GitHub Actions ([.github/workflows/release.yml](file:///c:/repo/strike-motion/.github/workflows/release.yml))**:
  - **Triggers**: Pushes to `main` (always publishes a GitHub **pre-release**) or manual `workflow_dispatch` with `release_type` (`prerelease`, `release`, or `none`) and optional `release_notes`.
  - **Steps**: Computes NBGV version → decodes CI secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`, `GOOGLE_SERVICES_JSON` / `GOOGLE_SERVICES_JSON_BASE64`) → runs `:app:testDebugUnitTest` → builds signed release APK & AAB (or falls back to debug APK if signing secrets are absent) → generates `SHA256SUMS.txt` → uploads workflow artifacts and publishes the GitHub Release.
