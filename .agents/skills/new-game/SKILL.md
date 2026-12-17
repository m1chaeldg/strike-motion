---
name: new-game
description: >-
  Use this skill whenever implementing, scaffolding, or adding a new arcade game
  to StrikeMotion. Enforces modular architecture, GameCatalog/NavGraph/TV lobby
  registration, motion + touch dual input, audio, persistence, Detekt limits,
  unit tests, documentation updates, and Gradle verification.
---

# Implementing a New Game in StrikeMotion

Follow this checklist in order whenever adding a new game to StrikeMotion.

## 1. Plan Modular Package Layout

Create a dedicated package under `app/src/main/java/com/kodersoft/games/<yourgame>/` using the standard split so every class stays under Detekt's 400-line `LargeClass` and 20-function `TooManyFunctions` limits:

- `<Game>Models.kt`: Config, phase enum (`CALIBRATING`, `COUNTDOWN`, `PLAYING`, `GAME_OVER`), UI state, and entity data classes.
- `<Game>Physics.kt` (or `<Game>PhysicsEngine.kt`): Pure Kotlin game rules, collision, spawning, and scoring logic (no Android/Compose dependencies so it is fast to unit-test).
- `<Game>GestureProcessor.kt`: Consumes `PoseSnapshot`, smooths landmarks with `OneEuroFilter`, and emits game actions.
- `<Game>ViewModel.kt`: `AndroidViewModel` managing `StateFlow`, game loop, `SettingsRepository` / `ScoreRepository`, `ArcadeSoundEngine` / `ArcadeAudioDirector` / `ArcadeVoiceAnnouncer`, and `PostGameGestureTracker`.
- `<Game>SetupScreen.kt`: Mode/difficulty/player setup UI with hands-free/touch controls.
- `<Game>ArenaScreen.kt`: Main gameplay screen wiring camera pose stream, touch fallback, HUD, and post-game overlay.
- `<Game>ArenaCanvas.kt`: Compose `Canvas` rendering extracted to keep `ArenaScreen` under 400 lines.
- `<Game>ArenaOverlays.kt` *(optional)*: Calibration, countdown, and game-over overlays if `ArenaScreen` approaches 400 lines.

## 2. Register Game Identity & Routes

1. **`GameCatalog.kt`** (`app/src/main/java/com/kodersoft/games/registry/GameCatalog.kt`):
   - Add a `GameId` enum entry with a unique `storageKey`.
   - Add a `GameCatalogEntry` with title, subtitle, category, `playerCapacityLabel`, `controlHint`, theme colors, icon, `featuredOrder`, `supportsTvCast = true`, and `supportsMotion = true`.
2. **`AppRoutes.kt`** (`app/src/main/java/com/kodersoft/AppRoutes.kt`):
   - Add `internal const val ROUTE_<GAME>_SETUP = "<game>_setup"`
   - Add `internal const val ROUTE_<GAME>_ARENA = "<game>_arena"`

## 3. Wire Navigation & Dashboard

1. **Dashboard / Home**:
   - Wire `onPlay<Game> = { navController.navigate(ROUTE_<GAME>_SETUP) }` in `BowlingAndCoreNavGraph.kt` and `HomeScreen` (so the game tile launches the setup screen).
2. **NavGraph**:
   - Bind `ROUTE_<GAME>_SETUP` and `ROUTE_<GAME>_ARENA` in `ArcadeStarterPackNavGraph.kt` (or `ArcadeGamesNavGraph.kt`).

## 4. Wire External TV & Hands-Free Lobby

1. **`TvLobbyModels.kt`** (`app/src/main/java/com/kodersoft/core/tv/TvLobbyModels.kt`):
   - Add an entry to `TvLobbyGame(title, subtitle, accent)`.
2. **`StrikeMotionApp.kt`** (`app/src/main/java/com/kodersoft/StrikeMotionApp.kt`):
   - Map `ROUTE_<GAME>_SETUP to TvLobbyGame.<GAME>` in `SETUP_ROUTE_TO_GAME`.
   - Add the player capacity in `TvLobbyGame.maxLobbyPlayers()`.
3. **TV Broadcast (`core/tv/`)**:
   - Register the game's TV broadcast state/renderer in `TvBroadcastRegistry.kt` and the corresponding `Tv*BroadcastContent.kt` composable so connected external displays mirror the active match.

## 5. Implement Core Integrations

- **Motion + Touch Fallback**:
  - Smooth pose coordinates with `OneEuroFilter` (`com.kodersoft.core.motion.OneEuroFilter`).
  - Provide full touch/tap/drag fallback controls on `ArenaScreen` / `ArenaCanvas` so the game is playable without a camera.
- **Hands-Free Menu & Post-Game**:
  - Support `PostGameGestureTracker` (or `HandsFreeMenuGestureHelper`) for hands-free replay/exit on game over.
- **Audio & Voice**:
  - Trigger SFX and voice callouts via `ArcadeSoundEngine`, `ArcadeAudioDirector`, and `ArcadeVoiceAnnouncer` (`com.kodersoft.core.audio`).
- **Persistence**:
  - Save best scores and match records via `SettingsRepository` (`getGameBestScore` / `saveGameBestScore`) and `ScoreRepository` / `BowlingDatabase`, reusing existing Room and Firestore schemas (`firebase-blueprint.json`).

## 6. Write Unit Tests

Create unit tests under `app/src/test/java/com/kodersoft/games/<yourgame>/`:

- `<Game>PhysicsTest.kt`: Verify scoring, win/loss conditions, boundary clamping, and state transitions.
- `<Game>GestureProcessorTest.kt`: Verify pose-to-action mapping, smoothing/thresholding, and reset behavior.

## 7. Update Documentation

- Add the new game's controls, modes, and rules to `docs/USER_GUIDE.md`.
- Update `docs/DEV_GUIDE.md` if game count or package notes changed.

## 8. Quality & Verification Gate

Before finishing:

1. Check `.editorconfig` and `config/detekt/detekt.yml` compliance:
   - No wildcard imports (`*`), no trailing commas, max 120 chars/line.
   - Every class/file <= 400 lines, every method <= 60 lines, nesting <= 4, parameters <= 8, functions <= 20.
2. Run Gradle verification:

```powershell
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Confirm all unit tests pass and the debug APK builds cleanly.
