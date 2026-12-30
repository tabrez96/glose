package app.glose.ui.transcript

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.glose.ui.recording.ModeChoice
import app.glose.ui.theme.GloseTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TranscriptScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val modes = listOf(ModeChoice(1, "Learn"), ModeChoice(2, "Meeting"))

    private val priya = SpeakerLabel(1, 1, "Priya Nair (adviser)", "P", true)
    private val you = SpeakerLabel(2, 2, "You", "Y", true)

    private val readyPlain =
        TranscriptUiState(
            loading = false,
            title = "Mortgage meeting",
            meta = "Today 10:15 · 48 min",
            modeName = "Learn",
            status = TranscriptStatus.READY,
            words = listOf("LTV", "tracker", "ERC", "arrangement fee"),
            segments =
                listOf(
                    SegmentRow(1, 41_000, 52_000, "00:41", "So the LTV on this one would be about seventy-five percent.", false),
                    SegmentRow(2, 52_000, 55_000, "00:52", "And that is what sets the rate band?", false),
                    SegmentRow(
                        3,
                        55_000,
                        74_000,
                        "00:55",
                        "Yes. A tracker has no ERC after the second year, but there is an arrangement fee.",
                        false,
                    ),
                    SegmentRow(4, 74_000, 78_000, "01:14", "Is the fee added to the loan?", false),
                    SegmentRow(5, 78_000, 90_000, "01:18", "You can add it, though you then pay interest on it.", false),
                ),
            durationMs = 2_883_000,
            positionMs = 58_000,
            playing = true,
            playingSegmentId = 3,
            modes = modes,
            selectedModeId = 1,
        )

    private val ready =
        readyPlain.copy(
            segments = readyPlain.segments.mapIndexed { i, row -> row.copy(speaker = if (i % 2 == 0) priya else you) },
            speakers = listOf(priya, you),
        )

    private val unnamed1 = SpeakerLabel(1, 1, "Speaker 1", "1", false)
    private val unnamed2 = SpeakerLabel(2, 2, "Speaker 2", "2", false)
    private val readyUnnamed =
        readyPlain.copy(
            segments = readyPlain.segments.mapIndexed { i, row -> row.copy(speaker = if (i % 2 == 0) unnamed1 else unnamed2) },
            speakers = listOf(unnamed1, unnamed2),
        )

    private val transcribing =
        TranscriptUiState(
            loading = false,
            title = "Platform team onboarding",
            meta = "Today 14:02 · 1 h 06 min",
            modeName = "Learn",
            status = TranscriptStatus.TRANSCRIBING,
            progress = 38,
            timeLeft = "About 7 minutes left.",
            segments = listOf(SegmentRow(1, 12_000, 20_000, "00:12", "Welcome to the team, let me walk you through the setup.", false)),
            durationMs = 3_960_000,
            modes = modes,
            selectedModeId = 1,
        )

    private val failed =
        transcribing.copy(status = TranscriptStatus.FAILED, segments = emptyList(), failureMessage = failureMessage(null))

    private fun capture(
        state: TranscriptUiState,
        path: String,
    ) {
        composeRule.setContent {
            GloseTheme {
                TranscriptScreen(state, {}, {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {}, {})
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun readyLight() = capture(ready, "src/test/screenshots/transcript_ready_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun readyDark() = capture(ready, "src/test/screenshots/transcript_ready_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun readyUnnamedLight() = capture(readyUnnamed, "src/test/screenshots/transcript_ready_unnamed_light.png")

    private fun captureFixSpeaker(path: String) {
        composeRule.setContent {
            GloseTheme {
                FixSpeakerSheet(ready.segments[1], ready.speakers, onPick = {}, onSomeoneElse = {}, onDismiss = {})
            }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun fixSpeakerLight() = captureFixSpeaker("src/test/screenshots/transcript_fix_speaker_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun fixSpeakerDark() = captureFixSpeaker("src/test/screenshots/transcript_fix_speaker_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun transcribingLight() = capture(transcribing, "src/test/screenshots/transcript_transcribing_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun errorLight() = capture(failed, "src/test/screenshots/transcript_error_light.png")
}
