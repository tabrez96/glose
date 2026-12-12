package app.glose.data.model

import app.glose.domain.model.SpeechModel
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import kotlin.random.Random

class ModelDownloaderTest {
    @get:Rule val tmp = TemporaryFolder()

    private val bytes = Random(1).nextBytes(3 * 1024 * 1024)
    private val half = bytes.size / 2
    private var server: HttpServer? = null
    private var socket: ServerSocket? = null

    private val target by lazy { File(tmp.root, "models/ggml-base.bin") }
    private val part by lazy { File(target.path + ModelDownloader.PART_SUFFIX) }

    @After
    fun stop() {
        server?.stop(0)
        socket?.close()
    }

    private fun serve(handler: (HttpExchange) -> Unit): ModelDownloader {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        s.createContext("/") { ex ->
            ex.use { handler(it) }
        }
        s.start()
        server = s
        return ModelDownloader("http://127.0.0.1:${s.address.port}/")
    }

    private fun HttpExchange.body(
        code: Int,
        data: ByteArray,
    ) {
        sendResponseHeaders(code, data.size.toLong())
        responseBody.write(data)
    }

    private suspend fun ModelDownloader.run(
        model: SpeechModel = SpeechModel.BASE,
        progress: MutableList<Pair<Long, Long>> = mutableListOf(),
    ) = download(model, target) { b, t -> progress.add(b to t) }

    @Test
    fun downloadsCompleteFileAndRemovesPart() =
        runTest {
            val progress = mutableListOf<Pair<Long, Long>>()
            serve { it.body(200, bytes) }.run(progress = progress)
            assertArrayEquals(bytes, target.readBytes())
            assertFalse(part.exists())
            assertEquals(bytes.size.toLong() to bytes.size.toLong(), progress.last())
        }

    @Test
    fun interruptedDownloadLeavesOnlyPartFile() =
        runTest {
            val ss = ServerSocket(0)
            socket = ss
            Thread {
                ss.accept().use { c ->
                    val reader = c.getInputStream().bufferedReader()
                    while (reader.readLine().orEmpty().isNotEmpty()) Unit
                    val out = c.getOutputStream()
                    out.write("HTTP/1.1 200 OK\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    out.write(bytes, 0, half)
                    out.flush()
                }
            }.start()
            val downloader = ModelDownloader("http://127.0.0.1:${ss.localPort}/")
            assertThrows(IOException::class.java) { kotlinx.coroutines.runBlocking { downloader.run() } }
            assertFalse(target.exists())
            assertEquals(half.toLong(), part.length())
        }

    @Test
    fun resumesWithRangeFromPartFile() =
        runTest {
            part.parentFile.mkdirs()
            part.writeBytes(bytes.copyOfRange(0, half))
            var range: String? = null
            serve {
                range = it.requestHeaders.getFirst("Range")
                it.responseHeaders.add("Content-Range", "bytes $half-${bytes.size - 1}/${bytes.size}")
                it.body(206, bytes.copyOfRange(half, bytes.size))
            }.run()
            assertEquals("bytes=$half-", range)
            assertArrayEquals(bytes, target.readBytes())
        }

    @Test
    fun restartsWhenServerIgnoresRange() =
        runTest {
            part.parentFile.mkdirs()
            part.writeBytes(ByteArray(1000) { 7 })
            serve { it.body(200, bytes) }.run()
            assertArrayEquals(bytes, target.readBytes())
            assertFalse(part.exists())
        }

    @Test
    fun failsWithoutContentLength() =
        runTest {
            val d =
                serve {
                    it.sendResponseHeaders(200, 0)
                    it.responseBody.write(bytes, 0, 100)
                }
            assertThrows(IOException::class.java) { kotlinx.coroutines.runBlocking { d.run() } }
            assertFalse(target.exists())
        }

    @Test
    fun failsOnHttpError() =
        runTest {
            val d = serve { it.sendResponseHeaders(500, -1) }
            assertThrows(IOException::class.java) { kotlinx.coroutines.runBlocking { d.run() } }
            assertFalse(target.exists())
        }

    @Test
    fun rangeNotSatisfiableDeletesPart() =
        runTest {
            part.parentFile.mkdirs()
            part.writeBytes(ByteArray(10))
            val d = serve { it.sendResponseHeaders(416, -1) }
            assertThrows(IOException::class.java) { kotlinx.coroutines.runBlocking { d.run() } }
            assertFalse(part.exists())
        }

    @Test
    fun rangeNotSatisfiableFinishesCompletePart() =
        runTest {
            part.parentFile.mkdirs()
            part.writeBytes(bytes)
            serve {
                it.responseHeaders.add("Content-Range", "bytes */${bytes.size}")
                it.sendResponseHeaders(416, -1)
            }.run()
            assertArrayEquals(bytes, target.readBytes())
            assertFalse(part.exists())
        }

    @Test
    fun requestsModelFileName() =
        runTest {
            var path: String? = null
            serve {
                path = it.requestURI.path
                it.body(200, bytes)
            }.run(SpeechModel.SMALL)
            assertEquals("/ggml-small.bin", path)
        }
}
