package app.glose.data.ai

import app.glose.domain.ai.AiFailure
import app.glose.domain.ai.AiProvider
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.net.InetAddress
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
class HttpAiClientTest {
    private class Seen(
        val headers: Map<String, String>,
        val body: JSONObject,
    )

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    private var seen: Seen? = null
    private var status = 200
    private var reply = "{}"

    private val client: HttpAiClient
        get() {
            val base = "http://127.0.0.1:${server.address.port}"
            return HttpAiClient("$base/v1/messages", "$base/v1/chat/completions")
        }

    init {
        server.createContext("/") { exchange ->
            val body = exchange.requestBody.readBytes().decodeToString()
            seen = Seen(exchange.requestHeaders.entries.associate { it.key.lowercase() to it.value.first() }, JSONObject(body))
            val bytes = reply.toByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
    }

    @After
    fun tearDown() = server.stop(0)

    @Test
    fun claudeRequestAndAnswer() =
        runTest {
            reply = """{"content":[{"type":"text","text":"Part one. "},{"type":"text","text":"Part two."}]}"""
            val model = AiProvider.CLAUDE.defaultModel
            val result = client.ask(AiProvider.CLAUDE, model, "sk-ant-key", "Explain LTV")
            assertEquals(AiResult.Answer("Part one. Part two."), result)
            val request = seen!!
            assertEquals("sk-ant-key", request.headers["x-api-key"])
            assertEquals("2023-06-01", request.headers["anthropic-version"])
            assertEquals(model.id, request.body.getString("model"))
            assertEquals(
                "Explain LTV",
                request.body
                    .getJSONArray("messages")
                    .getJSONObject(0)
                    .getString("content"),
            )
            assertTrue(request.body.getInt("max_tokens") > 0)
        }

    @Test
    fun openAiRequestAndAnswer() =
        runTest {
            reply = """{"choices":[{"message":{"role":"assistant","content":"  Hello  "}}]}"""
            val result = client.ask(AiProvider.OPENAI, AiProvider.OPENAI.defaultModel, "sk-proj-key", "Hi")
            assertEquals(AiResult.Answer("Hello"), result)
            assertEquals("Bearer sk-proj-key", seen!!.headers["authorization"])
            assertEquals("gpt-5", seen!!.body.getString("model"))
        }

    @Test
    fun httpErrorsBecomeFailuresWithoutTheKey() =
        runTest {
            val expected =
                mapOf(401 to AiFailure.BAD_KEY, 429 to AiFailure.RATE_LIMIT, 413 to AiFailure.TOO_LONG, 503 to AiFailure.SERVER)
            expected.forEach { (code, failure) ->
                status = code
                reply = """{"error":"bad sk-secret-key"}"""
                val result = client.ask(AiProvider.CLAUDE, AiProvider.CLAUDE.defaultModel, "sk-secret-key", "Hi")
                assertEquals(AiResult.Failed(failure), result)
                assertFalse(result.toString().contains("sk-secret-key"))
            }
        }

    @Test
    fun unusableAnswersFail() =
        runTest {
            listOf(
                "not json",
                """{"content":[]}""",
                """{"choices":[{"message":{"content":"  "}}]}""",
                """{"choices":[{"message":{"content":null}}]}""",
            ).forEach {
                reply = it
                val provider = if (it.contains("choices")) AiProvider.OPENAI else AiProvider.CLAUDE
                assertEquals(AiResult.Failed(AiFailure.OTHER), client.ask(provider, provider.defaultModel, "k", "Hi"))
            }
        }

    @Test
    fun keyWithControlCharacterFailsAsBadKeyWithoutThrowing() =
        runTest {
            val key = "sk-bad\u007fkey"
            AiProvider.entries.forEach { provider ->
                val result = client.ask(provider, provider.defaultModel, key, "Hi")
                assertEquals(AiResult.Failed(AiFailure.BAD_KEY), result)
                assertFalse(result.toString().contains(key))
            }
            assertEquals(null, seen)
        }

    @Test
    fun unreachableServerMeansNoInternet() =
        runTest {
            server.stop(0)
            assertEquals(AiResult.Failed(AiFailure.NO_INTERNET), client.ask(AiProvider.CLAUDE, AiProvider.CLAUDE.defaultModel, "k", "Hi"))
        }
}
