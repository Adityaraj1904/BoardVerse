# BoardVerse – Ludo & Snakes

**Play. Roll. Win.**

BoardVerse is a clean, colourful, 100% offline-first native Android tabletop collection built with Kotlin, Jetpack Compose, and Material 3. Enjoy classic **Ludo** and **Snakes & Ladders** anywhere—no internet connection, account, or cloud service required.

## Features

- **Classic Ludo (2–4 Players)**
  - Traditional 15×15 four-colour board with Red, Green, Yellow, and Blue yards.
  - Exact clockwise 52-square track indexing, safe start & star squares, and protected home columns.
  - Full rules: 6 to leave home, extra turn on 6/capture/home finish, 3 consecutive sixes forfeit, captures, exact finish entry, and win detection.
  - Interactive pulsing highlights when multiple legal tokens can move.
  - Smart fair AI opponents (**Easy**, **Medium**, **Hard**) that obey identical rules.
- **Snakes & Ladders (2–4 Players)**
  - Fixed, verified 10×10 alternating-row board (1–100) with distinct curved snakes and wooden ladders.
  - Exact roll required for square 100 (overshoot stays in place).
  - Extra turn on rolling a 6.
  - Fair AI opponents (**Easy**, **Medium**, **Hard**).
- **Flexible Local Multiplayer**
  - Human vs Human, Human vs Computer, Computer vs Computer, or any mixed 2–4 player setup.
  - Custom player names, unique colour selection, avatar icons, and configurable AI speed.
- **Audio, Haptics & Polish**
  - Locally packaged synthesized WAV sound effects via `SoundPool` and optional looping ambient music via `MediaPlayer`.
  - Independent toggles for Sound Effects, Background Music, and Vibration.
  - Short tasteful dice roll, legal token pulse, and winner confetti animations.
- **Offline Persistence, Stats & Localization**
  - **Room Database** stores match history, standings, computed statistics, and unfinished saved matches (Save & Exit / Resume).
  - **DataStore Preferences** persists audio, vibration, AI speed, Dark/Light theme, and language.
  - Full **English** and **Hindi** string resource localization with instant switching.

## Technology Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 + Custom Canvas Rendering
- **Architecture:** MVVM + Clean modular engines (`StateFlow`, Coroutines)
- **Local Storage:** Room (`ksp`), Preferences DataStore, Moshi JSON serializer
- **Audio:** Android `SoundPool`, `MediaPlayer`, `Vibrator` / `VibratorManager`
- **Navigation:** Jetpack Navigation Compose
- **Assets:** Local bundled Google Fonts (`Fredoka`, `Plus Jakarta Sans`) and Coil for local drawable art

## Offline-First Guarantee

BoardVerse declares **no `INTERNET` permission** and has zero dependencies on Firebase, remote APIs, online AI, or cloud databases. Every board graphic, sound effect, font, game engine, AI strategy, saved game, and statistic lives locally on device.

## Screenshots

_Add device screenshots here after publishing or capturing previews._

| Home Screen | Ludo | Snakes & Ladders | Statistics |
| --- | --- | --- | --- |
| _TBD_ | _TBD_ | _TBD_ | _TBD_ |

## Installation & Build

```bash
# Clone the repository
git clone https://github.com/<your-username>/BoardVerse-Android.git
cd BoardVerse-Android

# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

## Project Structure

```text
app/src/main/java/com/boardverse/app/
├── audio/           # SoundPool SFX, MediaPlayer BGM, haptics
├── data/
│   ├── dao/         # Room DAO
│   ├── database/    # Room singleton database
│   ├── entities/    # Match history & saved match entities
│   ├── preferences/ # DataStore settings
│   └── repository/  # Offline data repository
├── domain/
│   ├── ai/          # Deterministic Ludo AI (Easy / Medium / Hard)
│   ├── engine/      # LudoGameEngine & SnakesAndLaddersEngine
│   ├── model/       # Immutable game state & player models
│   └── rules/       # Exact board geometry & fixed transitions
├── game/
│   ├── ludo/        # 15x15 Canvas Ludo board with hit-testing
│   └── snakesladders/ # 10x10 Canvas Snakes & Ladders board
├── ui/
│   ├── components/  # Dice, logo mark, confetti, color helpers
│   ├── navigation/  # Navigation Compose graph
│   ├── screens/     # Splash, Home, Setup, Gameplay, Results, Stats, Settings
│   └── theme/       # M3 colors, local fonts, shapes
└── utils/           # Moshi JSON serializer & time formatter
```

## Future Improvements

- Optional step-by-step pawn hop interpolation on Ludo and Snakes & Ladders.
- Local Wi-Fi / Bluetooth nearby multiplayer mode.
- Additional regional themes and rule variants (e.g., safe-blockade rules).
