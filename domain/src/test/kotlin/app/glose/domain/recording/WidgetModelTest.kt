package app.glose.domain.recording

import app.glose.domain.model.Recording
import app.glose.domain.model.RecordingStatus
import app.glose.domain.model.SpeakerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.util.Locale

class WidgetModelTest {
    private fun recording(
        context: String?,
        status: RecordingStatus,
        progress: Int = 0,
    ) = Recording(
        id = 1,
        createdAt = 1_796_117_400_000,
        durationMs = 0,
        audioPath = "a.m4a",
        context = context,
        modeId = 1,
        vocabulary = "",
        status = status,
        progress = progress,
        transcribedUntilMs = 0,
        failureReason = null,
        speakerStatus = SpeakerStatus.NONE,
    )

    private fun idle(last: Recording?) = widgetModel(RecordingState.Idle, last, 0, ZoneOffset.UTC, Locale.UK)

    @Test
    fun idleWithoutRecordingsSaysTapToRecord() {
        assertEquals(WidgetModel.Idle("Tap to record"), idle(null))
    }

    @Test
    fun idleShowsLastRecordingAndStatus() {
        assertEquals(
            WidgetModel.Idle("Last: Mortgage meeting · Ready"),
            idle(recording("Mortgage meeting", RecordingStatus.READY)),
        )
    }

    @Test
    fun idleWithoutContextUsesDateTitle() {
        val subtitle = (idle(recording(null, RecordingStatus.READY)) as WidgetModel.Idle).subtitle
        assertTrue(subtitle, subtitle.startsWith("Last: Tue 1 Dec, 09:30"))
    }

    @Test
    fun statusLabels() {
        assertEquals("Recording", recordingStatusLabel(RecordingStatus.RECORDING, 0))
        assertEquals("Paused", recordingStatusLabel(RecordingStatus.PAUSED, 0))
        assertEquals("Transcribing 0%", recordingStatusLabel(RecordingStatus.QUEUED, 0))
        assertEquals("Transcribing 38%", recordingStatusLabel(RecordingStatus.TRANSCRIBING, 38))
        assertEquals("Ready", recordingStatusLabel(RecordingStatus.READY, 100))
        assertEquals("Failed", recordingStatusLabel(RecordingStatus.FAILED, 0))
    }

    @Test
    fun runningRecordingBaseIsStartMinusAccumulated() {
        val state = RecordingState.Active(1, "Learn", accumulatedMs = 3_000, runningSinceMs = 10_000)
        assertEquals(
            WidgetModel.Recording(7_000),
            widgetModel(state, null, 12_000, ZoneOffset.UTC, Locale.UK),
        )
    }

    @Test
    fun pausedRecordingCarriesAccumulated() {
        val state = RecordingState.Active(1, "Learn", accumulatedMs = 5_000, runningSinceMs = null)
        assertEquals(
            WidgetModel.Paused(5_000),
            widgetModel(state, null, 20_000, ZoneOffset.UTC, Locale.UK),
        )
    }
}
