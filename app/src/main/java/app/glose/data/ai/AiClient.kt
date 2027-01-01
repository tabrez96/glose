package app.glose.data.ai

import app.glose.domain.ai.AiFailure
import app.glose.domain.ai.AiModel
import app.glose.domain.ai.AiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

sealed interface AiResult {
    data class Answer(
        val text: String,
    ) : AiResult

    data class Failed(
        val failure: AiFailure,
    ) : AiResult
}

/** Sends one request to a provider. It is called only when the user taps Send; it never logs the key or the request. */
interface AiClient {
    suspend fun ask(
        provider: AiProvider,
        model: AiModel,
        key: String,
        prompt: String,
    ): AiResult
}

class HttpAiClient(
    private val claudeUrl: String = "https://api.anthropic.com/v1/messages",
    private val openAiUrl: String = "https://api.openai.com/v1/chat/completions",
) : AiClient {
    override suspend fun ask(
        provider: AiProvider,
        model: AiModel,
        key: String,
        prompt: String,
    ): AiResult {
        // Provider keys are printable ASCII without spaces. Check here instead of relying on the platform's header check, which differs by runtime and may put the value in its message.
        if (key.any { it.code !in 0x21..0x7E }) return AiResult.Failed(AiFailure.BAD_KEY)
        return withContext(Dispatchers.IO) {
            try {
                post(provider, model, key, prompt)
            } catch (_: SocketTimeoutException) {
                AiResult.Failed(AiFailure.TIMEOUT)
            } catch (_: IOException) {
                AiResult.Failed(AiFailure.NO_INTERNET)
            } catch (_: IllegalArgumentException) {
                // The platform rejects header values with control characters and puts the value in its message; drop it.
                AiResult.Failed(AiFailure.BAD_KEY)
            }
        }
    }

    private fun post(
        provider: AiProvider,
        model: AiModel,
        key: String,
        prompt: String,
    ): AiResult {
        val claude = provider == AiProvider.CLAUDE
        val connection = URL(if (claude) claudeUrl else openAiUrl).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            if (claude) {
                connection.setRequestProperty("x-api-key", key)
                connection.setRequestProperty("anthropic-version", "2023-06-01")
            } else {
                connection.setRequestProperty("Authorization", "Bearer $key")
            }
            connection.outputStream.use { it.write(requestBody(claude, model, prompt).toByteArray()) }
            val status = connection.responseCode
            if (status !in 200..299) return AiResult.Failed(AiFailure.fromHttpStatus(status))
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val text = parseAnswer(claude, body)
            return if (text.isNullOrBlank()) AiResult.Failed(AiFailure.OTHER) else AiResult.Answer(text.trim())
        } finally {
            connection.disconnect()
        }
    }

    private fun requestBody(
        claude: Boolean,
        model: AiModel,
        prompt: String,
    ): String {
        val message = JSONObject().put("role", "user").put("content", prompt)
        val body = JSONObject().put("model", model.id).put("messages", JSONArray().put(message))
        if (claude) body.put("max_tokens", MAX_TOKENS)
        return body.toString()
    }

    private fun parseAnswer(
        claude: Boolean,
        body: String,
    ): String? =
        try {
            val json = JSONObject(body)
            if (claude) {
                val blocks = json.getJSONArray("content")
                (0 until blocks.length()).joinToString("") { blocks.getJSONObject(it).stringOrEmpty("text") }
            } else {
                json
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .stringOrEmpty("content")
            }
        } catch (_: org.json.JSONException) {
            null
        }

    /** `optString` turns a JSON null into the text "null"; a missing or null value is empty instead. */
    private fun JSONObject.stringOrEmpty(name: String): String = if (isNull(name)) "" else optString(name)

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 300_000
        const val MAX_TOKENS = 4096
    }
}
