# StrikeMotion Agent Guidelines

Project rules and architectural conventions for **StrikeMotion** (`com.kodersoft` / `com.aistudio.strikemotion.vxrkqp`), an Android Jetpack Compose motion-tracking arcade game collection powered by CameraX, ML Kit Pose Detection, Room, DataStore, Firebase, and External TV Display.

## New Game Rule (Mandatory)

Whenever you are asked to **create, add, or implement a new game**, you MUST read and follow the [new-game skill](.agents/skills/new-game/SKILL.md) before writing code. Do not skip any registration, integration, testing, or verification step defined there.

---

## Code Style & Detekt Rules

Strictly adhere to `.editorconfig` and `config/detekt/detekt.yml` (`maxIssues: 0`):

- **Formatting (`.editorconfig`)**:
  - Kotlin (`.kt`, `.kts`): 4-space indentation, UTF-8, LF line endings, final newline, trim trailing whitespace.
  - Config/Data (`.gradle.kts`, `.toml`, `.json`, `.xml`, `.yml`, `.yaml`): 2-space indentation.
  - **No trailing commas** (`ij_kotlin_allow_trailing_comma = false`, `ij_kotlin_allow_trailing_comma_on_call_site = false`).
- **Complexity & Style (`config/detekt/detekt.yml`)**:
  - `MaxLineLength`: **120 characters** (excluding package, import, and comment statements).
  - `WildcardImport`: **Forbidden** — always use explicit imports (never `import foo.*`).
  - `LargeClass`: **<= 400 lines** per class/file. Split large screens or engines into focused files (e.g., `*Models.kt`, `*Physics.kt`, `*GestureProcessor.kt`, `*ViewModel.kt`, `*SetupScreen.kt`, `*ArenaScreen.kt`, `*ArenaCanvas.kt`, `*ArenaOverlays.kt`).
  - `LongMethod`: **<= 60 lines** per function/composable. Extract sub-composables and helper functions.
  - `LongParameterList`: **<= 8 parameters** for functions and constructors. Group related state or callbacks into data classes.
  - `NestedBlockDepth`: **<= 4 levels** of nesting. Use early returns and helper functions.
  - `TooManyFunctions`: **<= 20 functions** per file, class, or object.

---

## Architecture & Core Systems

- **Package Root**: `app/src/main/java/com/kodersoft/`
  - `core/audio/`: `ArcadeAudioDirector`, `ArcadeSoundEngine`, `ArcadeVoiceAnnouncer`
  - `core/auth/`: `AuthScreen`, `GoogleAuthHelper`, `StrikeMotionAuthSession`
  - `core/data/`: `BowlingDatabase`, `ScoreRepository`, `SettingsRepository`, `CloudSyncRepository`
  - `core/model/`: `GameModels`, `ProgressionModels`, `RewardModels`, `CloudModels`
  - `core/motion/`: `PoseCameraView`, `OneEuroFilter`, `BodyCalibrationProcessor`, `HandsFreeMenuGestureHelper`, `PostGameGestureTracker`, `PlayerBiometricMatcher`
  - `core/tv/`: `ExternalTvDisplayManager`, `TvAlleyPresentation`, `TvBroadcastRegistry`, `TvLobbyModels`
  - `games/registry/`: `GameCatalog` (single source of truth for all games)
  - `games/<game_name>/`: Self-contained game package
- **Motion + Touch Dual Input**:
  - All motion-tracked games must smooth pose landmarks with `OneEuroFilter`, consume `PoseSnapshot`, and provide a **responsive touch/tap fallback** so the game works without a camera and during testing.
- **External TV & Hands-Free Lobby**:
  - Every game must register in `TvLobbyGame`, `SETUP_ROUTE_TO_GAME`, `maxLobbyPlayers()`, and `TvBroadcastRegistry` so external TV mirroring and hands-free lobby navigation work seamlessly.
- **Persistence & Security**:
  - Reuse existing `ScoreRepository`, `SettingsRepository`, `BowlingDatabase`, and Firestore schemas (`firebase-blueprint.json`).
  - Never commit secrets, API keys, `.env`, or `google-services.json` credentials.
  - Do not modify `firestore.rules` unless explicitly requested (and if modified, verify with `firestore.test.js`).

---

## Verification Gate

Before declaring any code change complete, run and verify:

```powershell
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

All unit tests and the debug build must pass with zero errors.
