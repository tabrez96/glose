package app.glose.ui.recordings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.glose.domain.recordings.CardStatus
import app.glose.domain.recordings.DateGroup
import app.glose.domain.recordings.RecordingCard
import app.glose.domain.recordings.RecordingSection
import app.glose.ui.GloseApp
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
class RecordingsScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun card(
        id: Long,
        title: String,
        meta: String,
        status: CardStatus,
        progress: Int = 0,
        excerpt: String? = null,
        words: List<String> = emptyList(),
        newVoices: Int = 0,
    ) = RecordingCard(id, title, meta, status, progress, excerpt, words, newVoices)

    private val main =
        RecordingsUiState(
            loading = false,
            hasRecordings = true,
            sections =
                listOf(
                    RecordingSection(
                        DateGroup.TODAY,
                        listOf(
                            card(
                                1,
                                "Mortgage meeting with adviser",
                                "10:15 · 48 min · Learn · 2 speakers",
                                CardStatus.READY,
                                excerpt = "“…a tracker with no ERC after year two…”",
                                words = listOf("tracker", "ERC"),
                            ),
                            card(2, "Platform team onboarding", "14:02 · 1 h 06 min · Learn", CardStatus.TRANSCRIBING, 38),
                        ),
                    ),
                    RecordingSection(
                        DateGroup.THIS_WEEK,
                        listOf(
                            card(3, "Physio follow-up", "Tue · 22 min · Meeting · 2 speakers", CardStatus.READY),
                            card(4, "Design review", "Mon · 35 min · Meeting · 4 speakers", CardStatus.READY, newVoices = 1),
                        ),
                    ),
                    RecordingSection(
                        DateGroup.EARLIER,
                        listOf(
                            card(5, "Tue 1 Dec, 09:30", "1 Dec · 12 min · Learn", CardStatus.PAUSED),
                            card(6, "Supplier call", "30 Nov · 9 min · Meeting", CardStatus.FAILED),
                        ),
                    ),
                ),
        )

    private val empty = RecordingsUiState(loading = false)

    private fun capture(
        state: RecordingsUiState,
        path: String,
    ) {
        composeRule.setContent {
            GloseTheme { GloseApp(recordings = { open, record, _, _ -> RecordingsScreen(state, {}, open, record, record) }) }
        }
        composeRule.onRoot().captureRoboImage(path)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun mainLight() = capture(main, "src/test/screenshots/recordings_main_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun mainDark() = capture(main, "src/test/screenshots/recordings_main_dark.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun emptyLight() = capture(empty, "src/test/screenshots/recordings_empty_light.png")

    @Test
    @Config(qualifiers = "w390dp-h844dp-night-xhdpi")
    fun emptyDark() = capture(empty, "src/test/screenshots/recordings_empty_dark.png")
}
