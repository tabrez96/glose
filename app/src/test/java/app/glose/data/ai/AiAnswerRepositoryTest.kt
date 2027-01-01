package app.glose.data.ai

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import app.glose.data.RecordingRepository
import app.glose.data.db.GloseDatabase
import app.glose.domain.ai.AiAnswer
import app.glose.domain.ai.AiAnswerStatus
import app.glose.domain.ai.AiFailure
import app.glose.domain.ai.AiProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class AiAnswerRepositoryTest {
    @get:Rule
    val files = TemporaryFolder()

    private lateinit var db: GloseDatabase
    private lateinit var keys: ApiKeyStore
    private lateinit var repository: AiAnswerRepository
    private val client = FakeAiClient()
    private val scope = CoroutineScope(SupervisorJob())
    private var recordingId = 0L

    @Before
    fun setUp() =
        runBlocking {
            db =
                Room
                    .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GloseDatabase::class.java)
                    .allowMainThreadQueries()
                    .build()
            keys =
                ApiKeyStore(PreferenceDataStoreFactory.create(scope = scope) { File(files.root, "keys.preferences_pb") }, FakeKeyCipher())
            repository =
                AiAnswerRepository(
                    db.aiAnswerDao(),
                    keys,
                    client,
                    scope,
                    Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC),
                )
            recordingId = RecordingRepository(db.recordingDao(), db.segmentDao(), files.root).create(1, "", 1_000L)
        }

    @After
    fun tearDown() {
        scope.coroutineContext[Job]?.cancel()
        db.close()
    }

    private suspend fun eventually(check: suspend () -> Boolean) =
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { while (!check()) delay(10) }
        }

    private suspend fun answer(id: Long): AiAnswer? = repository.observe(id).first()

    @Test
    fun savingAKeySendsNothing() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            assertTrue(client.calls.isEmpty())
        }

    @Test
    fun sendKeepsTheAnswerWithTheRecording() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            val gate = CompletableDeferred<AiResult>().also { client.reply = it }
            val id = repository.send(recordingId, AiProvider.CLAUDE, "Learn", "the request")
            assertEquals(AiAnswerStatus.SENDING, answer(id)?.status)
            eventually { client.calls.size == 1 }
            assertEquals("the request", client.calls.single().prompt)
            assertEquals("sk-ant-abcdefghijkl", client.calls.single().key)
            gate.complete(AiResult.Answer("Explained"))
            eventually { answer(id)?.status == AiAnswerStatus.DONE }
            val done = answer(id)!!
            assertEquals("Explained", done.text)
            assertEquals("Learn", done.modeName)
            assertEquals("Sonnet 5.5", done.modelLabel)
            assertEquals(listOf(id), repository.observeForRecording(recordingId).first().map { it.id })
        }

    @Test
    fun failureIsKeptWithTheRequestAndCanBeRetried() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            client.reply = CompletableDeferred(AiResult.Failed(AiFailure.BAD_KEY))
            val id = repository.send(recordingId, AiProvider.CLAUDE, "Learn", "the request")
            eventually { answer(id)?.status == AiAnswerStatus.FAILED }
            assertEquals(AiFailure.BAD_KEY, answer(id)?.failure)
            assertEquals("the request", answer(id)?.request)
            client.reply = CompletableDeferred(AiResult.Answer("Second time"))
            repository.retry(id)
            eventually { answer(id)?.status == AiAnswerStatus.DONE }
            assertEquals("Second time", answer(id)?.text)
            assertNull(answer(id)?.failure)
            assertEquals(2, client.calls.size)
        }

    @Test
    fun retryWithAnotherModelSavesThatModelsLabel() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            client.reply = CompletableDeferred(AiResult.Failed(AiFailure.OTHER))
            val id = repository.send(recordingId, AiProvider.CLAUDE, "Learn", "the request")
            eventually { answer(id)?.status == AiAnswerStatus.FAILED }
            val other = AiProvider.CLAUDE.models.first { it != AiProvider.CLAUDE.defaultModel }
            keys.setModel(AiProvider.CLAUDE, other)
            client.reply = CompletableDeferred(AiResult.Answer("Again"))
            repository.retry(id)
            eventually { answer(id)?.status == AiAnswerStatus.DONE }
            assertEquals(other.label, answer(id)?.modelLabel)
            assertEquals(other, client.calls.last().model)
        }

    @Test
    fun quickDoubleRetryStartsOneRequest() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            client.reply = CompletableDeferred(AiResult.Failed(AiFailure.OTHER))
            val id = repository.send(recordingId, AiProvider.CLAUDE, "Learn", "the request")
            eventually { answer(id)?.status == AiAnswerStatus.FAILED }
            client.reply = CompletableDeferred()
            repeat(2) { launch(Dispatchers.Default) { repository.retry(id) } }
            eventually { client.calls.size == 2 }
            delay(100)
            assertEquals(2, client.calls.size)
        }

    @Test
    fun retryingAKeptAnswerSendsNothingAndKeepsItsText() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            client.reply = CompletableDeferred(AiResult.Answer("kept text"))
            val id = repository.send(recordingId, AiProvider.CLAUDE, "Learn", "the request")
            eventually { answer(id)?.status == AiAnswerStatus.DONE }
            repository.retry(id)
            delay(100)
            assertEquals(1, client.calls.size)
            assertEquals("kept text", answer(id)?.text)
            assertEquals(AiAnswerStatus.DONE, answer(id)?.status)
        }

    @Test
    fun aRemovedKeyFailsWithoutCallingOut() =
        runBlocking {
            val id = repository.send(recordingId, AiProvider.OPENAI, "Learn", "the request")
            eventually { answer(id)?.status == AiAnswerStatus.FAILED }
            assertEquals(AiFailure.NO_KEY, answer(id)?.failure)
            assertTrue(client.calls.isEmpty())
        }

    @Test
    fun cancelRemovesAWaitingRequest() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            client.reply = CompletableDeferred()
            val id = repository.send(recordingId, AiProvider.CLAUDE, "Learn", "the request")
            eventually { client.calls.size == 1 }
            repository.cancel(id)
            assertNull(answer(id))
            client.reply.complete(AiResult.Answer("late"))
            delay(100)
            assertNull(answer(id))
        }

    @Test
    fun requestsLeftSendingByADeadProcessAreMarkedInterrupted() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            client.reply = CompletableDeferred()
            val id = repository.send(recordingId, AiProvider.CLAUDE, "Learn", "the request")
            repository.failInterrupted()
            assertEquals(AiFailure.INTERRUPTED, answer(id)?.failure)
        }

    @Test
    fun answersGoWhenTheirRecordingIsDeleted() =
        runBlocking {
            keys.save(AiProvider.CLAUDE, "sk-ant-abcdefghijkl")
            val id = repository.send(recordingId, AiProvider.CLAUDE, "Learn", "the request")
            eventually { answer(id)?.status == AiAnswerStatus.DONE }
            db.recordingDao().delete(recordingId)
            assertNull(answer(id))
        }
}
