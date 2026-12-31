<div align="center">
  <img src=".github/banner.svg" alt="KnowIt — Android Trivia Game" width="100%"/>

  <br/>
  <br/>

  [![Build APK](https://github.com/HighviewOne/KnowIt/actions/workflows/build.yml/badge.svg)](https://github.com/HighviewOne/KnowIt/actions/workflows/build.yml)
  [![Release](https://img.shields.io/github/v/release/HighviewOne/KnowIt?style=flat-square&color=7B2FBE&label=release)](https://github.com/HighviewOne/KnowIt/releases)
  [![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/HighviewOne/KnowIt)
  [![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
  [![Compose](https://img.shields.io/badge/Jetpack_Compose-2026.09-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
  [![License](https://img.shields.io/badge/license-MIT-blue?style=flat-square)](LICENSE)

  <br/>

  **[🌐 Website](https://highviewone.github.io/KnowIt/)** &nbsp;·&nbsp; **[📥 Download Latest](https://github.com/HighviewOne/KnowIt/releases/latest)**

  <br/>

  *A fast-paced Android trivia game with streak scoring, animated feedback,*
  *and a persistent high-score tracker — built entirely with Jetpack Compose.*

</div>

---

## Features

- **20 questions per game**, drawn from a bank of 213 across 5 categories, tagged easy, medium or hard: 🔬 Science · 📜 History · 🌍 Geography · 🎬 Pop Culture · 💻 Tech
- Alternating **Multiple Choice** and **Type-In** question formats, freshly drawn and shuffled every game
- **Streak scoring** — rack up bonuses for consecutive correct answers
- **Daily Challenge** — the same 10 questions for everyone each day, easy to hard, one try a day, with a daily streak, a one-time 50/50, and a shareable result grid. Works offline: the questions are picked from the date, and a question rests for several days before it comes back.
- **Persistent high score** stored with Jetpack DataStore
- Polished animations: confetti, card shake, green glow, animated score counter
- Adaptive icon · accessibility labels · edge-to-edge layout · system Back returns to the home screen (and asks before dropping a game in progress)

## Gameplay

| Event | Points |
|---|---|
| Correct answer | +10 |
| Streak bonus (2+ consecutive correct) | +5 per answer |
| Wrong answer | 0 · streak resets |

**Max possible score: 295 pts** (all 20 correct, full streak)

### Daily Challenge

Scored the same way, plus:

| Event | Points |
|---|---|
| Type-in one typo away (answers of 6+ letters, no numbers, first letter right) | +5 · streak resets |
| 50/50 (once per day, on a multiple-choice question) | removes two wrong answers, full points still available |

**Max possible score: 145 pts** (all 10 correct, full streak). The daily score doesn't count toward the high score. Progress is saved after every answer, so leaving the app resumes the challenge where you left off. The day turns over at local midnight. The home and result screens show your last seven days, and the result screen your best daily score; 30 days are kept on the phone.

## Screens

| Home | Game | Result |
|---|---|---|
| Animated title with pulse effect, high-score display, Play button, Daily Challenge card with streak | Live score counter, streak indicator, category progress bar, confetti on correct; difficulty and 50/50 in the daily | Letter grade (A+→F), accuracy %, correct count, best-score tracker; daily result grid and Share button |

## Tech Stack

| | |
|---|---|
| Language | Kotlin 2.5.0 |
| UI | Jetpack Compose (BOM 2026.09.00) |
| Architecture | MVVM · `StateFlow` · `ViewModel` |
| Persistence | Jetpack DataStore Preferences |
| Build | AGP 9.5.3 · Gradle 9.9.4 · JVM 17 |
| Min SDK | 26 (Android 8.0) |
| Compile SDK | 37 |
| Target SDK | 35 (Android 15) |

## Getting Started

### Android Studio (recommended)

```bash
git clone https://github.com/HighviewOne/KnowIt.git
```

1. Open the project in a current **Android Studio** (one that supports AGP 9.5)
2. Click **Sync Now**
3. Run on any API 26+ emulator or physical device

**Physical device:** enable **USB Debugging** in Developer Options, plug in, and select it as the run target.

### Build from the terminal

Requires JDK 17 and the Android SDK (`ANDROID_HOME` or `local.properties`). The Gradle wrapper downloads Gradle 9.9.4 on first run:

```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Run the tests

```bash
./gradlew testDebugUnitTest
```

Unit tests cover the game flow (`GameViewModelTest`), the daily challenge (question picking, saved progress, streaks, 50/50), scoring, type-in answer matching, high-score persistence, and question-bank integrity (unique questions, valid multiple-choice options, at least five of each format per category). CI runs them on every push and pull request.

### Sideload from a release

1. Download `knowit-vX.Y.Z.apk` from [Releases](https://github.com/HighviewOne/KnowIt/releases)
2. On your Android device: **Settings → Install unknown apps** → allow your browser/file manager
3. Tap the APK and install

Installing a newer release over an older one updates the app and keeps your high score.

## Project Structure

```
app/src/main/
└── kotlin/com/knowit/
    ├── MainActivity.kt
    ├── model/
    │   ├── Question.kt                # Data models: Question, Category, QuestionType
    │   ├── AnswerMatching.kt          # Forgiving type-in matching, one-typo "close" answers
    │   ├── DailyChallenge.kt          # Picks the day's questions from the date
    │   └── Scoring.kt                 # Points, streak bonus, max score
    ├── data/
    │   ├── QuestionBank.kt            # 213 trivia questions
    │   ├── HighScoreRepository.kt     # DataStore read/write
    │   ├── DailyRepository.kt         # Daily progress and streak
    │   └── Prefs.kt                   # Shared DataStore
    ├── viewmodel/
    │   ├── GameViewModel.kt           # Game state & flow (questions, answers, streaks)
    │   └── GameViewModelFactory.kt
    └── ui/
        ├── theme/                     # Color, Type, Theme, shared styles
        └── screens/
            ├── HomeScreen.kt          # Animated home with entrance effects
            ├── GameScreen.kt          # Confetti, shake, glow animations
            ├── DailyWeek.kt           # Last seven daily results
            ├── LeaveGameDialog.kt     # Asks before dropping a classic game
            └── ResultScreen.kt        # Grade, accuracy, high-score display

app/src/main/res/values/strings.xml    # All UI text
app/src/test/kotlin/com/knowit/        # JVM unit tests
```

## Contributing

Bug reports and feature ideas are welcome! Please use the [issue tracker](https://github.com/HighviewOne/KnowIt/issues).

Pull requests should target the `main` branch. See the [PR template](.github/pull_request_template.md) for what to include. PR titles end up in the release notes, so write them for players.

## Releasing

Push a version tag from an up-to-date `main`:

```bash
git tag -a v1.2.0 -m "KnowIt v1.2.0" && git push origin v1.2.0
```

The [release workflow](.github/workflows/release.yml) runs the tests, builds a signed APK (version name from the tag, version code `major×10000 + minor×100 + patch`), and publishes a GitHub Release with the PRs merged since the previous tag. It needs four repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Keep the keystore backed up — without it, updates can't install over existing copies.

## License

[MIT](LICENSE)
