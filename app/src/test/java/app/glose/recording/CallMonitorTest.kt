package app.glose.recording

import android.media.AudioManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAudioModes : AudioModes {
    override var mode = AudioManager.MODE_NORMAL
    val listeners = mutableListOf<(Int) -> Unit>()

    override fun addListener(listener: (Int) -> Unit) {
        listeners += listener
    }

    override fun removeListener(listener: (Int) -> Unit) {
        listeners -= listener
    }

    fun emit(m: Int) {
        mode = m
        listeners.toList().forEach { it(m) }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CallMonitorTest {
    private val fake = FakeAudioModes()
    private var count = 0

    private fun kotlinx.coroutines.test.TestScope.monitor(sdk: Int) = CallMonitor(fake, sdk, backgroundScope) { count++ }

    @Test
    fun api31_inCallModePausesOnce() =
        runTest {
            monitor(31).start()
            fake.emit(AudioManager.MODE_IN_CALL)
            assertEquals(1, count)
            fake.emit(AudioManager.MODE_IN_CALL)
            assertEquals(1, count)
        }

    @Test
    fun api31_inCommunicationPauses() =
        runTest {
            monitor(31).start()
            fake.emit(AudioManager.MODE_IN_COMMUNICATION)
            assertEquals(1, count)
        }

    @Test
    fun api31_callEndDoesNothing() =
        runTest {
            monitor(31).start()
            fake.emit(AudioManager.MODE_IN_CALL)
            fake.emit(AudioManager.MODE_NORMAL)
            assertEquals(1, count)
        }

    @Test
    fun api31_secondCallPausesAgain() =
        runTest {
            monitor(31).start()
            fake.emit(AudioManager.MODE_IN_CALL)
            fake.emit(AudioManager.MODE_NORMAL)
            fake.emit(AudioManager.MODE_IN_CALL)
            assertEquals(2, count)
        }

    @Test
    fun api31_callToCommunicationDoesNotPauseTwice() =
        runTest {
            monitor(31).start()
            fake.emit(AudioManager.MODE_IN_CALL)
            fake.emit(AudioManager.MODE_IN_COMMUNICATION)
            assertEquals(1, count)
        }

    @Test
    fun api31_alreadyInCallAtStartDoesNotPause() =
        runTest {
            fake.mode = AudioManager.MODE_IN_CALL
            monitor(31).start()
            fake.emit(AudioManager.MODE_IN_CALL)
            assertEquals(0, count)
        }

    @Test
    fun api31_stopRemovesListener() =
        runTest {
            val monitor = monitor(31)
            monitor.start()
            monitor.start()
            assertEquals(1, fake.listeners.size)
            monitor.stop()
            monitor.stop()
            assertTrue(fake.listeners.isEmpty())
            fake.emit(AudioManager.MODE_IN_CALL)
            assertEquals(0, count)
        }

    @Test
    fun api26_pollingPausesWithinOneSecond() =
        runTest {
            monitor(26).start()
            fake.mode = AudioManager.MODE_IN_CALL
            advanceTimeBy(1_001)
            assertEquals(1, count)
            assertTrue(fake.listeners.isEmpty())
        }

    @Test
    fun api26_callEndDoesNothing() =
        runTest {
            monitor(26).start()
            fake.mode = AudioManager.MODE_IN_CALL
            advanceTimeBy(1_001)
            fake.mode = AudioManager.MODE_NORMAL
            advanceTimeBy(1_001)
            assertEquals(1, count)
        }

    @Test
    fun api26_stopCancelsPolling() =
        runTest {
            val monitor = monitor(26)
            monitor.start()
            monitor.stop()
            fake.mode = AudioManager.MODE_IN_CALL
            advanceTimeBy(5_000)
            assertEquals(0, count)
        }
}
