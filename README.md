<p align="center">
  <img src="assets/images/hero.png" alt="Krono on two phones: rating cards on Home, and a head-to-head in Standings" width="100%" />
</p>

<h1 align="center">Krono</h1>

<p align="center">
  <strong>Your competitive programming ratings, contests and rivals in one Android app.</strong><br />
  Works with Codeforces, LeetCode, CodeChef and AtCoder. No account needed.
</p>

<p align="center">
  <a href="https://github.com/MeetThakur/Krono/releases/latest"><img src="https://img.shields.io/github/v/release/MeetThakur/Krono?style=flat-square&color=blue&label=Release" alt="Latest Release" /></a>
  <a href="https://github.com/MeetThakur/Krono/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/MeetThakur/Krono/ci.yml?branch=master&style=flat-square&label=CI" alt="CI status" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-blue.svg?style=flat-square" alt="License: GPLv3" /></a>
  <img src="https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?logo=kotlin&logoColor=white&style=flat-square" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white&style=flat-square" alt="Compose" />
  <img src="https://img.shields.io/badge/Architecture-MVVM-green?style=flat-square" alt="MVVM" />
  <img src="https://img.shields.io/badge/DI-Hilt-00599C?style=flat-square" alt="Hilt" />
  <img src="https://img.shields.io/badge/Database-Room-orange?logo=sqlite&logoColor=white&style=flat-square" alt="Room" />
  <img src="https://img.shields.io/badge/Min_SDK-26-brightgreen?style=flat-square" alt="Min SDK" />
  <img src="https://img.shields.io/badge/Target_SDK-35-blue?style=flat-square" alt="Target SDK" />
</p>

---

## Download

<p align="center">
  <a href="https://github.com/MeetThakur/Krono/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-2ea44f?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
  </a>
</p>

- **Direct APK** — grab `app-release.apk` from [GitHub Releases](https://github.com/MeetThakur/Krono/releases/latest) and install it (Android 8.0+ / API 26+).
- **Store edition** — `krono-store-vX.Y.Z.apk` is a separate package, shown as **Krono Store**, signed with its own private release key. It installs alongside the original app and has separate local data. Store listings are pending; see [distribution status](distribution/README.md).
- **Auto-updates with Obtainium**
  1. Open [Obtainium](https://github.com/ImranR98/Obtainium) on your device.
  2. Tap **Add App** and paste `https://github.com/MeetThakur/Krono`.
  3. Obtainium tracks new releases and installs them for you.
  4. For the original GitHub edition, set the APK filename filter to `^app-release\.apk$` so the separately signed store edition is not selected.

---

## Screenshots

<p align="center">
  <img src="assets/images/screenshots/1.jpg" width="250" alt="Home: a deck of profile cards above the next contests"/>
  <img src="assets/images/screenshots/2.jpg" width="250" alt="A profile with its full rating graph, stats and past contests"/>
  <img src="assets/images/screenshots/3.jpg" width="250" alt="Contests grouped by day under a strip of dates"/>
</p>
<p align="center">
  <img src="assets/images/screenshots/4.jpg" width="250" alt="Standings: you and a rival on one card"/>
  <img src="assets/images/screenshots/5.jpg" width="250" alt="The Up next and Profile card widgets on the home screen"/>
  <img src="assets/images/screenshots/6.jpg" width="250" alt="Home in the dark theme"/>
</p>

<sub>Screenshots use synthetic demo accounts.</sub>

---

## Features

- **Profile cards:** Connect your handles and swipe through a card for each, with its rating, tier, latest change and graph. Open one for your full rating history and every past contest.
- **Contests:** Every upcoming round on the four judges, grouped by day in your own time zone. A strip of dates shows which days are busy. Filter by judge, look back two weeks, and see when two contests overlap.
- **Reminders:** Tap the bell on a contest, or have every new contest on a judge remind you. Choose 5, 15, 30 or 60 minutes before the start.
- **Practice:** Solves on Codeforces, LeetCode and AtCoder are counted for you, and you can log the rest by hand. Set a daily goal and keep a streak going.
- **Standings:** See yourself and a rival on one card, with both graphs, the gap between you, and who finished ahead in the contests you shared.
- **Widgets:** Put a profile card or your next contests on the home screen.
- **Sharing:** Send a profile card, or you against a rival, as a picture.
- **Problem of the day:** LeetCode's daily problem, one tap away.

---

## Design

Each judge has a colour, and that colour is the card: Codeforces blue, LeetCode yellow, CodeChef orange, AtCoder green. Everything around the cards stays quiet, in warm paper and ink.

| Token | Light | Dark |
| :--- | :--- | :--- |
| Background | `#F4F2EE` | `#131210` |
| Boxes | `#FFFFFF` | `#211F1B` |
| Text | `#17140F` | `#FBF8F1` |

The typeface is Bricolage Grotesque, bundled as one variable font. Colours live in `core/theme/Color.kt`, and light is the default theme.

---

## Tech Stack

| Layer | Technology | Description |
| :--- | :--- | :--- |
| **Language** | Kotlin 2.1.0 | 100% native modern Kotlin with Coroutines & Flow |
| **UI Framework** | Jetpack Compose + Material 3 | Custom components on top of Material 3 |
| **Architecture** | MVVM + Clean Architecture | Unidirectional data flow with ViewModel and StateFlow |
| **Dependency Injection** | Hilt (Dagger) | Compile-time dependency injection across components |
| **Local Storage** | Room Database + DataStore | Room for profiles, rivals and contests; DataStore for preferences and practice history |
| **Networking** | Retrofit + OkHttp + kotlinx.serialization | Asynchronous HTTP client with JSON serialization |
| **Images** | Coil 3 | Profile photos |
| **Background Tasks** | WorkManager + AlarmManager | Contest sync every 6 hours, and reminders |
| **Widgets** | AppWidget + Canvas | Drawn at the exact size of each widget |
| **Build System** | Gradle Kotlin DSL (KTS) | Version catalogs (`libs.versions.toml`), Android Gradle Plugin 8.8.2 |

---

## Project Structure

```text
app/src/main/java/com/meet11/krono/
├── core/
│   ├── designsystem/          # Boxes, buttons, judge tiles, RatingCurve, PracticeGrid
│   ├── icons/                 # The icon set and judge marks
│   ├── theme/                 # Colours, Bricolage Grotesque type, shapes
│   ├── ui/                    # Snackbar messages, notification-permission gate, ticker flow
│   └── util/                  # Time formatting, countdowns, error messages
├── data/
│   ├── legacy/                # Import of profiles, rivals and streaks from Krono 1.x
│   ├── local/                 # Room database and the rating history files
│   ├── preferences/           # DataStore preferences
│   ├── remote/                # Retrofit APIs, DTOs, page parsers, shared ProfileFetcher
│   └── repository/            # Repository implementations
├── di/                        # Hilt modules
├── domain/                    # Models, tiers, streaks, head-to-head, repository interfaces
├── presentation/
│   ├── home/                  # Profile cards, up next, practice, problem of the day
│   ├── contests/              # Day strip, schedule and filters
│   ├── standings/             # You against a rival, and the table
│   ├── person/                # One profile or rival in full
│   ├── settings/              # Theme, reminders, widgets
│   ├── common/                # Sheets and rows used by several screens
│   └── navigation/            # NavHost, bottom bar, side rail
├── widget/                    # Home screen widgets
├── worker/                    # Sync worker, ReminderScheduler, alarm and boot receivers
├── KronoApplication.kt
└── MainActivity.kt
```

---

## Getting Started

### Prerequisites

- **Android Studio** Ladybug (2024.2+) or newer
- **JDK 17** (bundled with Android Studio)
- **Android SDK** with `compileSdk 35` and `minSdk 26`
- Android device or emulator running Android 8.0+ (API 26+)

### Setup & Run

```bash
# 1. Clone the repository
git clone https://github.com/MeetThakur/Krono.git
cd Krono

# 2. Build debug APK
./gradlew assembleDebug

# 3. Install on connected device / emulator
./gradlew installDebug
```

You can also simply open the project in **Android Studio** and click **Run** (`Ctrl+R` / `Shift+F10`).

---

## Building APKs

Build directly from the command line using the Gradle wrapper:

```bash
# Debug APK (signed with debug keystore)
./gradlew assembleDebug

# Release APK (R8-minified and resource-shrunk, about 3 MB)
python3 scripts/prepare-release-signing.py
./gradlew assembleRelease
```

Release builds must use the **same certificate as the GitHub v1.6.5 APK**, so Android can install them as an update while preserving data. Run `python3 scripts/prepare-release-signing.py` once to recover the original key from pinned v1.6.5 Git history into the ignored `.signing/` directory. This recovers the existing key; it does not generate a new one. Shallow checkouts must first fetch the commit printed by the script.

Alternatively, configure `KRONO_KEYSTORE_PATH`, `KRONO_KEYSTORE_PASSWORD`, `KRONO_KEY_ALIAS` and `KRONO_KEY_PASSWORD`. Gradle checks the certificate and private key before building a release and **fails if the key is missing or differs from v1.6.5**. There is no fallback to a machine-generated debug key. CI release artifacts use the original key too.

Debug builds use the separate application ID `com.meet11.Krono.debug` and install alongside the published app. To update an existing GitHub installation, use `app-release.apk`.

The store edition uses `com.meet11.Krono.store`. Its private key is generated once with `python3 scripts/prepare-store-signing.py`, kept in the ignored `.signing/` directory, and supplied to tagged-release builds through dedicated GitHub Actions secrets. Build it with `./gradlew assembleStoreRelease`. See [store build and submission instructions](distribution/README.md) for the unsigned source-build option used by packagers.

### Publishing a release

1. Bump `versionCode` / `versionName` in `app/build.gradle.kts` and add a `## [vX.Y.Z]` section to `CHANGELOG.md`.
2. Push a matching tag: `git tag v2.0.0 && git push origin v2.0.0`.
3. The **Release** workflow checks the tag matches `versionName`, builds a signed APK, verifies its certificate fingerprint matches Krono 1.x, and publishes it with that CHANGELOG section as notes.

Repository secrets used by the workflow: `KRONO_KEYSTORE_BASE64`, `KRONO_KEYSTORE_PASSWORD` (`android`), `KRONO_KEY_ALIAS` (`androiddebugkey`), `KRONO_KEY_PASSWORD` (`android`).

Generated outputs:
- **Debug:** `app/build/outputs/apk/debug/app-debug.apk`
- **Release:** `app/build/outputs/apk/release/app-release.apk`

---

## Settings

- **Appearance:** Light, Dark or System.
- **Reminders:** 5, 15, 30 or 60 minutes before the start. Changing it also updates reminders you've already set. If notifications or exact timing are off, Settings says so and takes you to the fix.
- **Always remind me:** Get a reminder for every new contest on the judges you choose.
- **Home screen:** Add the Up next widget. To add a profile card, open the profile and tap the three dots.

The daily goal is set on Home, next to Practice.

Contests sync every 6 hours in the background. Ratings refresh when you open the app, or in the background if a profile card is on your home screen.

---

## License

This project is licensed under the **GNU General Public License v3.0** (GPLv3) — see the [LICENSE](LICENSE) file for details.

---

Made with ❤️ by Meet
