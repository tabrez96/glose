<!-- about -->
# Glose

**Record, transcribe and explain the jargon in your conversations, on-device**

Website: [dmi.tabrez.xyz/p/glose](https://dmi.tabrez.xyz/p/glose)

## What it does

Glose is an Android app for people who sit in conversations full of unfamiliar words: specialist meetings, technical talks, advisers, medical appointments, a new job. It records the conversation, turns it into a transcript on your phone, lets you listen back to any line and see who said it, and then prepares a request you paste into your own AI app to have the jargon explained, the meeting summarised, or anything else you ask for. Audio and voices never leave the phone. Transcripts stay there too, unless you choose to send a request to Claude or OpenAI with your own key: then that request, which includes transcript text, goes to the provider. Nothing is sent until you tap Send; the only download is the speech model.

## How to use it

Setting it up and using it, step by step: [the guide](design/guide.md).

## Screens

### S01 · Welcome

Learn what Glose does, accept the recording-consent reminder, allow the microphone and download a speech model

![S01 Welcome](design/screens/S01-welcome/screen.png)

### S02 · Recordings

See every recording, its status, and start a new one

![S02 Recordings](design/screens/S02-recordings/screen.png)

### S03 · Recording

Record a conversation and tell Glose what it is about

![S03 Recording](design/screens/S03-recording/screen.png)

### S04 · Transcript

Read the transcript, listen to any part of it, fix speakers and send it to an AI

![S04 Transcript](design/screens/S04-transcript/screen.png)

### S05 · Send to AI

Build the request for an AI and share or copy it

![S05 Send to AI](design/screens/S05-send-to-ai/screen.png)

### S06 · Mode Editor

![S06 Mode Editor](design/screens/S06-mode-editor/screen.png)

### S07 · Settings

Manage modes, speech model, vocabulary, recording and privacy

![S07 Settings](design/screens/S07-settings/screen.png)

### S08 · Name speakers

Tell Glose who each new voice is

![S08 Name speakers](design/screens/S08-speakers/screen.png)

### S09 · People

See and forget the people whose voices Glose knows

![S09 People](design/screens/S09-people/screen.png)

### S10 · Tile and widget

Start and stop recording in one tap from outside the app

![S10 Tile and widget](design/screens/S10-tile-and-widget/screen.png)

### S11 · Nothing Phone widget

One-tap recording from the home screen of a Nothing phone, in Nothing's style

![S11 Nothing Phone widget](design/screens/S11-nothing-widget/screen.png)

## Built with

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
| Hosting | None. The app is installed from a debug or release APK. | No backend in scope. |

Libraries beyond the stack named in the brief, listed so they are approved explicitly: Navigation Compose, DataStore, Lifecycle/Activity Compose, and the test and formatting tools above. No others are added without asking.
<!-- /about -->

## Development

- Prerequisites: JDK 25 (Temurin), Android SDK with platform 37.1 (`sdkmanager "platforms;android-37.1"`), NDK 30.0.16248370 (`sdkmanager "ndk;30.0.16248370"`), CMake 3.22.1 (`sdkmanager "cmake;3.22.1"`). Clone with `git clone --recurse-submodules`.
- whisper.cpp is a git submodule at `third_party/whisper.cpp` (tag v1.9.6). Clone with `git clone --recurse-submodules`, or in an existing clone run `git submodule update --init --recursive`. The build fails with a missing `third_party/whisper.cpp/CMakeLists.txt` if this step was skipped.
- Build: `./gradlew assembleDebug`
- Test: `./gradlew testDebugUnitTest` (all unit tests, including `:domain`), `./gradlew :domain:test`, `./gradlew :whisper:testDebugUnitTest`, `./gradlew verifyRoborazziDebug` (screenshot check), `./gradlew recordRoborazziDebug` (record new screenshots)
- Data layer tests only: `./gradlew :app:testDebugUnitTest --tests 'app.glose.data.*'`
- UI tests only: `./gradlew :app:testDebugUnitTest --tests 'app.glose.ui.*'`
- Audio decoding and chunk planning: `./gradlew :domain:test --tests 'app.glose.domain.audio.*'` and `./gradlew :app:testDebugUnitTest --tests 'app.glose.transcription.MediaCodecAudioDecoderTest'`
- Transcript screen and playback: `./gradlew :app:testDebugUnitTest --tests 'app.glose.ui.transcript.*' --tests 'app.glose.playback.*'`
- Screenshot baselines live in `app/src/test/screenshots/`. A new baseline is recorded by CI (it needs the Android platform the build uses): download it from the `roborazzi-images` artifact of the pull request's CI run, review it, and commit the PNG there.
- Widgets: `./gradlew :app:testDebugUnitTest --tests 'app.glose.widget.*'` and `./gradlew :domain:test --tests 'app.glose.domain.widget.*'`
- sherpa-onnx: `app/libs/sherpa-onnx-2.0.3.aar` is the published AAR from https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.3/sherpa-onnx-2.0.3.aar, SHA-256 `4c766e2e74c9d33d595338c21fe3b305c73ba45d47e96a235675c33142a2ec50`. Check it with `sha256sum app/libs/sherpa-onnx-2.0.3.aar`.
- Speakers: `./gradlew :app:testDebugUnitTest --tests 'app.glose.speakers.*'` and `./gradlew :domain:test --tests 'app.glose.domain.speakers.*'`
- AI answers (your own key): `./gradlew :app:testDebugUnitTest --tests 'app.glose.data.ai.*' --tests 'app.glose.ui.ai.*'` and `./gradlew :domain:test --tests 'app.glose.domain.ai.*'`. Keys are encrypted with an Android Keystore AES-GCM key and nothing goes online until you tap Send.
- Format: `./gradlew ktlintFormat` to fix, `./gradlew ktlintCheck` to check. C++: `$ANDROID_HOME/ndk/30.0.16248370/toolchains/llvm/prebuilt/linux-x86_64/bin/clang-format --dry-run --Werror whisper/src/main/cpp/*.cpp` (`-i` instead of `--dry-run --Werror` to fix)
- Everything CI runs: `./gradlew ktlintCheck testDebugUnitTest verifyRoborazziDebug assembleDebug` plus the C++ check
- Low-memory machines: prefix Gradle with `--no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1g`

---

<sub>Created with ❤️ by Dunder Mifflin agents</sub>
