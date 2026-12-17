# StrikeMotion

**StrikeMotion** is a camera motion-controlled arcade and sports game suite for Android. Powered by live on-device ML Kit pose tracking and CameraX, it turns your phone or tablet into a full-body motion gaming console—supporting solo play, local 1–6 player & AI matches, and dual-screen TV-cast mode.

---

## Highlights

- **28 Motion-Controlled Games**: From 10-frame Bowling, Tennis & Badminton, and Soccer Shootout to Rhythm slashing, Reflex drills, Party mini-games, Puzzles, and Kids' active games.
- **On-Device Pose Tracking**: Real-time body, arm, hand, head, and leg tracking via CameraX + Google ML Kit Pose Detection (no extra controllers required).
- **TV-Cast / External Display Mode**: Connect your device to a TV or monitor for a dedicated broadcast arena view while your phone acts as the motion camera.
- **Hands-Free Lobby & Navigation**: Calibrate your play space, check in with biometric pose matching, and navigate menus with motion gestures.
- **Progression & Customization**: Earn Strike Coins, unlock Mystery Gift tiles, complete achievements, climb the Hall of Fame, and customize your bowler avatar, lanes, and pin sets in the Pro Shop.
- **Offline-First with Optional Cloud Sync**: Play completely offline or sign in with Google to sync your profile, wallet, match history, and leaderboards to Cloud Firestore.

---

## Documentation

- **[User Guide](docs/USER_GUIDE.md)** — Setup, calibration, TV-cast mode, complete 28-game catalog, controls, progression, and troubleshooting.
- **[Developer Guide](docs/DEV_GUIDE.md)** — Tech stack, project architecture, local build setup, environment/Firebase configuration, testing, and CI/CD release pipeline.

---

## Quick Start (Developers)

```bash
# Clone the repository
git clone <repository-url>
cd strike-motion

# Run unit tests
./gradlew :app:testDebugUnitTest

# Build a debug APK
./gradlew :app:assembleDebug
```

For full build, signing, Firebase emulator, and architecture details, see [docs/DEV_GUIDE.md](docs/DEV_GUIDE.md).

---

## Project Structure

```text
strike-motion/
├── app/
│   ├── src/main/
│   │   ├── assets/                 # Game data (airslash_tracks.json, special_lanes.json)
│   │   └── java/com/kodersoft/
│   │       ├── core/               # Audio, Auth, Data (Room/DataStore/Firestore), DI, Motion, TV, UI
│   │       └── games/              # 28 motion games + Home dashboard + GameCatalog registry
│   ├── src/test/                   # Unit & Robolectric tests
│   └── src/androidTest/            # Android instrumented tests
├── config/detekt/                  # Static analysis configuration
├── docs/                           # User and developer documentation
├── .github/workflows/release.yml   # GitHub Actions CI/CD release pipeline
├── firebase.json                   # Firestore & emulator configuration
├── firestore.rules                 # Cloud Firestore security rules
├── firestore.test.js               # Firestore security rules unit tests
└── version.json                    # Nerdbank.GitVersioning configuration
```
