# Glose

Record, transcribe and explain the jargon in your conversations, on-device

People sit in conversations full of unfamiliar terms (specialist meetings, technical talks, advisers, doctors, new-job onboarding) and leave without understanding them. Existing recorders and transcribers produce a transcript or a summary, not an explanation of the concepts. The owner has this problem first-hand. No external demand data has been gathered for this brief; none is claimed. Market evidence is an open point (see Risks in `design/brief.md`).

## Where things are
- `design/` is the design library: `brief.md`, `ux.md`, and `screens/S01-name/` (`screen.png` + `spec.md`, plus
  `states/*.png` for empty, error and other states). Screens have permanent IDs (S01, S02, ...). Tickets name the
  screens they build by ID. **Read the spec and look at the screenshot of every screen you build**; `ux.md` has the
  colors, type and spacing. Don't edit `design/`; the designer owns it.
- Design canvas (private and behind a login, so you can't open it; it's where the design gets reviewed): <!-- canvas -->not published yet<!-- /canvas -->
- Source code lives outside `design/`. Put it where the stack below says.

## Stack
<!-- stack -->
All versions checked against the published releases on 2026-12-08.

| Layer | Choice | Reason |
|---|---|---|
| Language | Kotlin 2.5.0 | Chosen stack; current stable. |
| Build | Gradle 9.9.3, Android Gradle Plugin 9.5.3 (built-in Kotlin support), Gradle version catalog `gradle/libs.versions.toml` | Current stable; AGP 9 compiles Kotlin itself, so no separate Kotlin Android plugin. |
| JDK (build and CI) | Temurin 25 (current LTS) | AGP 9.5 and Gradle 9.9 run on it. |
| SDK levels | minSdk 26, targetSdk 35, compileSdk 37 | minSdk and targetSdk as chosen for the product (current platform is API 37, Android 17; targetSdk can move up later without design changes). compileSdk 37 so current AndroidX libraries compile. |
| UI | Jetpack Compose, Compose BOM 2026.12.00, Material 3 (from the BOM), Activity Compose 1.13.0, Lifecycle 2.11.1 | Chosen stack; current stable. |
| Navigation | Navigation Compose 2.10.2 | Three tabs plus pushed screens and sheets; the standard Compose option. |
| Dependency injection | Hilt 2.61 with KSP 2.3.15, AndroidX Hilt Work 1.4.0 | Chosen stack; Hilt Work injects into workers. |
| Storage | Room 2.8.5 (KSP) for recordings, segments, modes, speakers and people; DataStore Preferences 1.3.0 for settings | Chosen stack for Room; DataStore is the AndroidX replacement for SharedPreferences. Room 2.8 is the current stable line. |
| Background work | WorkManager 2.12.0 | Chosen stack; model download, transcription and speaker analysis survive the app closing and resume after the process is killed. |
| Recording | Platform `MediaRecorder` in a foreground service of type `microphone`; AAC in `.m4a`, mono, 16 kHz, 64 kbit/s | AAC as specified; 16 kHz mono matches Whisper's input, so no resampling. `pause()`/`resume()` keep one file across pauses. No extra library. |
| Decoding for transcription | Platform `MediaExtractor` + `MediaCodec` to 16 kHz mono PCM | No extra library. |
| Playback | Platform `MediaPlayer` (`seekTo(ms, SEEK_CLOSEST)`) | Plays one local file with seeking; Media3 would be a new dependency for no gain. |
| Transcription | whisper.cpp v1.9.6, built from source with the NDK (CMake) in the `:whisper` module; models `ggml-base.bin` (142 MiB) and `ggml-small.bin` (466 MiB) from `huggingface.co/ggerganov/whisper.cpp` | Chosen stack; current release. Full-precision models match the S01 sizes; a quantised model can replace them later if device tests show it is needed. |
| Native toolchain | Android NDK r30 (current LTS), CMake from the Android SDK; ABIs `arm64-v8a` and `x86_64` | arm64 for phones, x86_64 for the emulator. The skeleton ticket records the exact `ndkVersion` string. |
| Speaker embeddings (M2, M3) | sherpa-onnx 2.0.3, the published `sherpa-onnx-2.0.3.aar` from its GitHub release, stored in `app/libs/` with its SHA-256 in the README; model `wespeaker_en_voxceleb_resnet34_LM.onnx` (about 26 MB, downloaded once like the speech model) | Chosen stack; current release. Only its speaker-embedding extractor is used; clustering and matching are our own pure Kotlin (testable, and avoids holding a whole hour of audio in memory). |
| Widgets and tile | Platform `AppWidgetProvider` + `RemoteViews`, `TileService` | No new library (Glance would be one). Light/dark through `values-night` resources. |
| Model download | Platform `HttpURLConnection` inside a WorkManager worker | No HTTP library needed for one file. |
| Tests | JUnit 4.13.2, kotlinx-coroutines-test 1.11.0, Robolectric 4.18.1, Room testing, Roborazzi 1.81.0 (screenshots of Compose screens for design review) | JUnit 4 because Robolectric runs on it. Pure logic lives in `:domain` and runs as plain JVM tests. |
| Formatter (Kotlin, Gradle scripts) | ktlint 1.8.0 via the `org.jlleitschuh.gradle.ktlint` plugin 15.0.0; check `./gradlew ktlintCheck` | Handbook default for Kotlin. `.editorconfig` sets `ktlint_function_naming_ignore_when_annotated_with = Composable`, because Compose functions are PascalCase. |
| Formatter (C++ JNI glue) | clang-format from the NDK, `.clang-format` with `BasedOnStyle: LLVM`; check `clang-format --dry-run --Werror whisper/src/main/cpp/*.cpp` | Ecosystem standard for C++. Applies only to our JNI file, never to the vendored whisper.cpp source. |
| CI | GitHub Actions on `ubuntu-latest`: `./gradlew ktlintCheck testDebugUnitTest verifyRoborazziDebug assembleDebug` plus the clang-format check | Runs the full suites on every pull request. |
| Source control | The product's GitHub repository (connected); whisper.cpp as a git submodule, so CI checks out with `submodules: recursive` | One repo for app, native glue and design. |
| Hosting | None. The app is installed from a debug or release APK. | No backend in scope. |

Libraries beyond the stack named in the brief, listed so they are approved explicitly: Navigation Compose, DataStore, Lifecycle/Activity Compose, and the test and formatting tools above. No others are added without asking.
<!-- /stack -->

## How we work here
- Two long-lived branches: `develop` is where the work lands (every ticket's PR goes there); `master` is the
  release branch and only moves when the maintainer launches a release. Never commit to `master`.
- One ticket at a time, on its own branch (`dmi/t-<n>`), cut from `develop`. Small, focused changes.
- Each ticket becomes a pull request into `develop` that the maintainer reviews. Aim for a pull request to change
  **under about 500 lines** (code and tests; lockfiles and generated files don't count), so it's easy to review. It's
  a target, not a hard limit: finish the work, and split it into more tickets only when it's far bigger.
- Commit messages and pull request titles say only what the change does (`Show the running meeting under Now`): no
  ticket number and no product name.
- Prefer boring, proven tools. Don't add a dependency unless the ticket needs it.
- Keep platform-specific code thin and put logic in pure code with unit tests (aim for about 90% coverage). Code
  that can't run in the sandbox is verified by review plus those tests, and then by hand by the maintainer.
- Format with the formatter in the stack table before you say you're done, and keep its check in CI and next to the
  test commands. Never format files your change doesn't touch.
- Write tests for what you build, and run them before you say you're done. Document the build and test commands in the README under "Development".
- Never commit secrets, tokens or personal data. Don't put real credentials in examples.
- If the ticket is unclear or the design is missing something, ask the architect or designer instead of guessing.
