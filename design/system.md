# Glose — System design

## Overview
Glose is an Android app for people who sit in conversations full of unfamiliar words: specialist meetings, technical talks, advisers, medical appointments, a new job. It records the conversation, turns it into a transcript on your phone, lets you listen back to any line and see who said it, and then prepares a request you paste into your own AI app to have the jargon explained, the meeting summarised, or anything else you ask for. Audio, transcripts and voices never leave the phone; the only download is the speech model.

## Stack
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

## Components
Gradle modules:
- `:domain` (pure Kotlin/JVM, no Android): models, the prompt builder, template tag handling, vocabulary highlighting, transcription chunk planning, speaker clustering and voiceprint matching, export formatting, dot-matrix glyphs and timer formatting. Most unit tests live here.
- `:whisper` (Android library): whisper.cpp as a git submodule at `third_party/whisper.cpp` pinned to tag v1.9.6, a small JNI file and a Kotlin `WhisperEngine` (load model, transcribe a PCM chunk with an initial prompt, return timestamped segments, cancel).
- `:app`: Compose UI, Room, DataStore, services, workers, widgets, tile, sherpa-onnx.

Inside `:app`, by package:
- `ui/theme`: colour tokens for light and dark (ux.md Themes), type scale, shapes, shared components (pill buttons, chips, cards, sheets, bottom navigation, extended Record button, highlighted text).
- `ui/welcome` S01, `ui/recordings` S02, `ui/recording` S03, `ui/transcript` S04 and S05, `ui/settings` S06 and S07, `ui/speakers` S08, `ui/people` S09. One ViewModel per screen, state as a `StateFlow`.
- `data`: Room database and DAOs, `SettingsRepository` (DataStore), `RecordingRepository`, `ModeRepository`, `ModelRepository` (speech and embedding model files), `PeopleRepository`.
- `recording`: `RecordingService` (foreground service, type `microphone`), `RecorderController` (MediaRecorder wrapper), `CallMonitor` (pauses on calls), `RecordingNotification`, and `RecordingState` (a process-wide `StateFlow` the UI, tile and widgets observe).
- `transcription`: `TranscribeWorker`, `AudioDecoder` (m4a to 16 kHz PCM in chunks).
- `speakers` (M2/M3): `DiarizeWorker`, `EmbeddingExtractor` (sherpa-onnx), labelling using `:domain` clustering and matching.
- `launch`: `RecordLauncherActivity` (transparent, no UI: starts the service from the tile and widgets and finishes), `GloseTileService`, `RecordWidget4x1`, `RecordWidget2x2`, `NothingWidget`, `WidgetUpdater`.
- `share`: clipboard and share-sheet helpers.

Platform rules handled:
- Android 14+ microphone foreground service: `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MICROPHONE` permissions, `foregroundServiceType="microphone"`, and the service is only started while an activity of ours is visible (the app itself, or `RecordLauncherActivity` for the tile and widgets), which satisfies the while-in-use rule. On API 34+ the tile uses `startActivityAndCollapse(PendingIntent)`.
- `RECORD_AUDIO` runtime permission (S01), `POST_NOTIFICATIONS` on API 33+ (asked with the microphone; recording still works if refused, the notification is then just hidden by the system).
- Call interruption without a phone permission: on API 31+ `AudioManager.OnModeChangedListener` (mode `IN_CALL` or `IN_COMMUNICATION` pauses), on API 26–30 the service polls `AudioManager.mode` once a second. Recording stays paused until the user taps Resume (S03 interrupted).
- Transcription runs as a long-running WorkManager job with a `dataSync` foreground notification ("Transcribing N%").
- `android:allowBackup="false"` and data-extraction rules excluding everything, so recordings, transcripts and voiceprints are never in cloud backups or device transfer.
- No `INTERNET` use outside `ModelRepository` (and M4 providers if built).

## Data model
Room database `glose.db`:
- `recording`: `id`, `createdAt`, `durationMs`, `audioPath` (app-private `files/recordings/<id>.m4a`), `context` (one line, nullable; used as title), `modeId`, `vocabulary` (comma-separated words for this recording), `status` (RECORDING, PAUSED, QUEUED, TRANSCRIBING, READY, FAILED), `progress` (0–100), `transcribedUntilMs` (resume point), `failureReason`, `speakerStatus` (NONE, ANALYSING, NEEDS_NAMES, NAMED).
- `segment`: `id`, `recordingId` (cascade delete), `startMs`, `endMs`, `text`, `speakerId` (nullable), `edited` (bool). Index on `(recordingId, startMs)`.
- `mode`: `id`, `name`, `template`, `builtIn` (LEARN, MEETING or null for custom), `isDefault`, `sortOrder`. Learn and Meeting are seeded on first launch; their original templates live in code for "Reset to original". Templates use the tags `{{context}}`, `{{speakers}}`, `{{transcript}}`, shown as chips in S06.
- `speaker` (M2): `id`, `recordingId` (cascade), `index` (1-based, for "Speaker N"), `name`, `role`, `personId` (nullable), `centroid` (float array as BLOB), `clipStartsMs` (three clip offsets).
- `person` (M3): `id`, `name`, `role`, `voiceprint` (normalised mean embedding, BLOB), `sampleCount`, `createdAt`. Deleting a person clears `personId`, `name` and `role` on their speakers, so segments show "Speaker N" again.
- `glossary_term` (M4, optional): `id`, `term`, `explanation`, `recordingId`, `dueAt`, `interval` (simple spaced repetition).

DataStore settings: `onboardingDone`, `consentReminder` (default on), `speechModel` (BASE or SMALL), `globalVocabulary`.

Files: model files in `files/models/` (never backed up); audio in `files/recordings/`.

## Key flows
**Record (from the app).**
1. S02 Record. If `consentReminder` is on, the S03 consent sheet; "Yes, start recording" continues.
2. If `RECORD_AUDIO` is not granted, S01 mic-denied.
3. The ViewModel inserts a `recording` row (status RECORDING, default mode, global vocabulary) and starts `RecordingService` with its id; the service calls `startForeground` with the S03 notification and starts `MediaRecorder`.
4. S03 shows the timer from `RecordingState`. Context, mode and words typed here are saved to the row as they change.
5. A call switches the mode to `IN_CALL`: the service pauses the recorder, sets PAUSED with reason CALL, updates the notification; S03 shows the interrupted state. Resume continues the same file.
6. Stop and save: the recorder stops, `durationMs` is stored, status becomes QUEUED, a unique `TranscribeWorker` is enqueued for that id, the service stops, S02 shows the card with "Transcribing N%".

**Record (from the tile or a widget).** Tap → `RecordLauncherActivity` → starts the service with the default mode and no context → finishes. If the consent reminder is on, the recording notification carries the reminder text and a "Stop and delete" action, so recording is never delayed. Tapping stop on a widget or the tile while recording sends Stop and save to the service. Widgets and tile observe `RecordingState`; the standard widgets use a `Chronometer` for the timer, the Nothing widget redraws its dot-matrix bitmap once a second while recording.

**Transcribe.**
1. `TranscribeWorker` waits until the speech model exists (if it is still downloading, the worker retries later, so recordings made before the download finishes are transcribed afterwards).
2. `ChunkPlanner` (`:domain`) splits the audio into chunks of about 5 minutes, cutting at the quietest 0.5 s near each boundary so words are not split; this bounds memory for a 1-hour recording.
3. For each chunk from `transcribedUntilMs`: decode to PCM, run whisper.cpp with the initial prompt built from the recording's vocabulary, offset segment times by the chunk start, insert segments and update `transcribedUntilMs` and `progress` in one transaction. A killed worker resumes from the last finished chunk.
4. Status READY (or FAILED with a reason, S04 error, with "Try again" re-enqueueing). In M2+ a `DiarizeWorker` is chained after it.

**Send to AI.**
1. S04 Send to AI (enabled only when READY) opens S05 with the recording's mode.
2. `PromptBuilder` (`:domain`) fills the template: `{{context}}` with the context line (or "No context given."), `{{speakers}}` with "Name (role)" for each speaker (or "Speakers not identified." before M2), `{{transcript}}` with one line per segment, `[mm:ss] Name (role): text` (speaker part omitted when unknown). A template without `{{transcript}}` cannot be saved (S06 error). The length line shows minutes and word count.
3. Copy puts the text on the clipboard (marked sensitive on API 33+) and shows the S05 copied snackbar; Share… opens the system share sheet with `ACTION_SEND` text.

**Name speakers (M2) and recognise voices (M3).**
1. `DiarizeWorker` extracts one embedding per segment of at least 1 s (sherpa-onnx), clusters them (`:domain`, agglomerative, cosine distance, threshold tuned on device), assigns shorter segments to the nearest cluster in time, picks the three longest segments per cluster as sample clips.
2. M3: each cluster centroid is compared with every person's voiceprint (cosine similarity above a threshold, best match wins, one person per cluster). Matches are labelled automatically.
3. Any unmatched cluster sets `speakerStatus` NEEDS_NAMES; S02 shows "Name N new voices". S08 saves names and roles; in M3 a named speaker becomes or updates a `person`, whose voiceprint is the running mean of its centroids.
4. Forget person (S09): deletes the `person` row in one transaction with clearing its speakers' labels.

## Testing approach
- `./gradlew ktlintCheck` and `clang-format --dry-run --Werror whisper/src/main/cpp/*.cpp`: formatting.
- `./gradlew :domain:test`: pure logic. Required coverage: prompt building (every tag, missing context, missing speakers, built-in templates include the misheard-terms instruction), template validation, vocabulary highlighting, chunk planning, export format "Name (role): text", speaker clustering and voiceprint matching (synthetic embeddings: same voice matches, different voice does not, threshold edges, forgotten person no longer matches), dot-matrix glyphs, timer formatting.
- `./gradlew :app:testDebugUnitTest`: Robolectric tests of DAOs (cascade deletes, forget person), repositories, ViewModels, the service's state machine (start, pause, call pause, resume, stop) with a fake recorder, workers with fakes for `WhisperEngine` and the decoder.
- `./gradlew :app:verifyRoborazziDebug`: screenshots of each screen and state in light and dark, compared to recorded images; the designer reviews them. Record new ones with `recordRoborazziDebug`.
- `./gradlew assembleDebug`: builds the native code for both ABIs.
- On a real phone, per milestone (the maintainer): record with the screen off for 10 minutes, take a call mid-recording, start from the tile and each widget on Android 14+, transcribe a 1-hour recording with Base, check `adb shell dumpsys netstats` shows network use only during the model download.
- The full Gradle suite may exceed the agent sandbox; there, run the affected tests with `./gradlew --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1g` and leave the full run to CI.

## Open questions
- Test phone model: decides whether Small is offered as "recommended" anywhere and confirms arm64-only release builds. Until known, both ABIs are built and Base is the default.
- Measured transcription speed and battery use for Base and Small on a mid-range phone, to replace the estimates in S01.
- M4 (optional) has no screens yet: it needs a UX pass before its tickets start. EncryptedSharedPreferences, named in the brief, is deprecated by AndroidX; if M4 is built, the plan is to store the key encrypted with an Android Keystore AES key using platform APIs only.
- Nothing Glyph interface for S11: not planned (it needs Nothing's developer kit, a new dependency).
