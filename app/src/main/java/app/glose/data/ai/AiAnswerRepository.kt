package app.glose.data.ai

import app.glose.data.db.AiAnswerDao
import app.glose.data.db.AiAnswerEntity
import app.glose.data.db.toDomain
import app.glose.domain.ai.AiAnswer
import app.glose.domain.ai.AiAnswerStatus
import app.glose.domain.ai.AiFailure
import app.glose.domain.ai.AiModel
import app.glose.domain.ai.AiProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Answers kept with their recordings. Requests run on the app's own scope, so leaving the answer screen does not stop
 * them. Every call here starts from a user's tap; nothing sends on its own.
 */
@Singleton
class AiAnswerRepository
    @Inject
    constructor(
        private val dao: AiAnswerDao,
        private val keys: ApiKeyStore,
        private val client: AiClient,
        @param:AppScope private val scope: CoroutineScope,
        private val clock: Clock,
    ) {
        private val running = ConcurrentHashMap<Long, Job>()

        fun observeForRecording(recordingId: Long): Flow<List<AiAnswer>> =
            dao.observeForRecording(recordingId).map { list -> list.map { it.toDomain() } }

        fun observe(id: Long): Flow<AiAnswer?> = dao.observe(id).map { it?.toDomain() }

        /** Saves a "sending" answer and starts the request. Returns the answer's id at once. */
        suspend fun send(
            recordingId: Long,
            provider: AiProvider,
            modeName: String,
            request: String,
        ): Long {
            val model = keys.config(provider).model
            val id =
                dao.insert(
                    AiAnswerEntity(
                        recordingId = recordingId,
                        provider = provider.name,
                        modelLabel = model.label,
                        modeName = modeName,
                        request = request,
                        text = null,
                        status = AiAnswerStatus.SENDING,
                        failure = null,
                        createdAt = clock.millis(),
                    ),
                )
            register(id, model).start()
            return id
        }

        /** Sends the same request again, with whatever key and model are saved now. */
        suspend fun retry(id: Long) {
            // Reserve the id before the first suspension, so two quick taps cannot start two requests.
            var model: AiModel? = null
            val job = newJob(id) { requireNotNull(model) }
            if (running.putIfAbsent(id, job) != null) {
                job.cancel()
                return
            }
            var started = false
            try {
                val answer = dao.get(id)?.toDomain() ?: return
                // Only a failed answer can be tried again; a kept answer must never be cleared by a stray tap.
                if (answer.status != AiAnswerStatus.FAILED) return
                val chosen = keys.config(answer.provider).model
                model = chosen
                dao.setSending(id, chosen.label)
                job.start()
                started = true
            } finally {
                if (!started) running.remove(id, job)
            }
        }

        /** Stops a request that is still waiting. Nothing was received, so the answer is removed. */
        suspend fun cancel(id: Long) {
            running.remove(id)?.cancel()
            dao.delete(id)
        }

        suspend fun delete(id: Long) = dao.delete(id)

        /** Requests that were in flight when the app was killed cannot continue; say so instead of spinning forever. */
        suspend fun failInterrupted() = dao.failAllSending()

        private fun register(
            id: Long,
            model: AiModel,
        ): Job = newJob(id) { model }.also { running[id] = it }

        /** Lazy, so the job is registered before it can finish and deregister itself. */
        private fun newJob(
            id: Long,
            model: () -> AiModel,
        ): Job =
            scope.launch(start = CoroutineStart.LAZY) {
                val self = coroutineContext.job
                try {
                    when (val result = ask(id, model())) {
                        is AiResult.Answer -> dao.setResult(id, AiAnswerStatus.DONE, result.text, null)
                        is AiResult.Failed -> dao.setResult(id, AiAnswerStatus.FAILED, null, result.failure.name)
                    }
                } finally {
                    running.remove(id, self)
                }
            }

        private suspend fun ask(
            id: Long,
            model: AiModel,
        ): AiResult {
            val answer = dao.get(id)?.toDomain() ?: return AiResult.Failed(AiFailure.OTHER)
            val key = keys.key(answer.provider) ?: return AiResult.Failed(AiFailure.NO_KEY)
            return client.ask(answer.provider, model, key, answer.request)
        }
    }
