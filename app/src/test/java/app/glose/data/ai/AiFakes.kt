package app.glose.data.ai

import app.glose.domain.ai.AiModel
import app.glose.domain.ai.AiProvider
import kotlinx.coroutines.CompletableDeferred

/** Reversible and unreadable: the stored text never contains the plain key. */
class FakeKeyCipher : KeyCipher {
    val seen = mutableListOf<String>()
    var broken = false

    override fun encrypt(plain: ByteArray): ByteArray {
        seen += String(plain)
        return plain.reversedArray().map { (it + 1).toByte() }.toByteArray()
    }

    override fun decrypt(data: ByteArray): ByteArray {
        check(!broken) { "key lost" }
        return data.map { (it - 1).toByte() }.toByteArray().reversedArray()
    }
}

class FakeAiClient : AiClient {
    class Call(
        val provider: AiProvider,
        val model: AiModel,
        val key: String,
        val prompt: String,
    )

    val calls = mutableListOf<Call>()
    var reply: CompletableDeferred<AiResult> = CompletableDeferred(AiResult.Answer("Answer"))

    override suspend fun ask(
        provider: AiProvider,
        model: AiModel,
        key: String,
        prompt: String,
    ): AiResult {
        calls += Call(provider, model, key, prompt)
        return reply.await()
    }
}
