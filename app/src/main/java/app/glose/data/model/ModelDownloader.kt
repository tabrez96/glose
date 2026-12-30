package app.glose.data.model

import app.glose.data.ModelBaseUrl
import app.glose.data.SpeakerModelBaseUrl
import app.glose.domain.model.SpeakerEmbeddingModel
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.inject.Inject

/** Downloads the speech and speaker models over HTTP. The only network code in the app. */
class ModelDownloader
    @Inject
    constructor(
        @ModelBaseUrl private val baseUrl: String,
        @SpeakerModelBaseUrl private val speakerBaseUrl: String,
    ) {
        suspend fun download(
            model: SpeechModel,
            target: File,
            onProgress: suspend (bytes: Long, totalBytes: Long) -> Unit,
        ) = download(baseUrl + model.fileName, target, onProgress)

        suspend fun downloadSpeakerModel(
            target: File,
            onProgress: suspend (bytes: Long, totalBytes: Long) -> Unit,
        ) = download(speakerBaseUrl + SpeakerEmbeddingModel.FILE_NAME, target, onProgress)

        /**
         * Writes [target] only when the whole file has arrived and its size matches. Bytes go to `<target>.part`,
         * which is kept after an interruption so the next call resumes with a Range request.
         */
        suspend fun download(
            url: String,
            target: File,
            onProgress: suspend (bytes: Long, totalBytes: Long) -> Unit,
        ) = withContext(Dispatchers.IO) {
            val part = File(target.path + PART_SUFFIX)
            target.parentFile?.mkdirs()
            val etagFile = File(part.path + ETAG_SUFFIX)
            // Resuming is only safe against the same model file, which the saved ETag identifies.
            val etag = if (etagFile.isFile) etagFile.readText().trim() else ""
            if (part.exists() && etag.isEmpty()) part.delete()
            val offset = if (part.exists()) part.length() else 0L
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            if (offset > 0) {
                connection.setRequestProperty("Range", "bytes=$offset-")
                connection.setRequestProperty("If-Range", etag)
            }
            try {
                val append: Boolean
                val total: Long
                when (val code = connection.responseCode) {
                    HttpURLConnection.HTTP_PARTIAL -> {
                        val match = CONTENT_RANGE.matchEntire(connection.getHeaderField("Content-Range").orEmpty())
                        if (match == null || match.groupValues[1].toLong() != offset) {
                            part.delete()
                            throw IOException("Unexpected Content-Range")
                        }
                        // A server or CDN may ignore If-Range, so the response must name the same model file.
                        if (connection.getHeaderField("ETag") != etag) {
                            part.delete()
                            etagFile.delete()
                            throw IOException("Model changed")
                        }
                        total = match.groupValues[3].toLong()
                        append = true
                    }

                    HttpURLConnection.HTTP_OK -> {
                        total = connection.contentLengthLong
                        append = false
                        // Drop the old bytes first so the new ETag is never paired with them.
                        part.delete()
                        val newEtag = connection.getHeaderField("ETag")
                        if (newEtag.isNullOrBlank()) etagFile.delete() else etagFile.writeText(newEtag)
                    }

                    416 -> {
                        // The part file may already be the whole model (stopped just before the rename).
                        val reported = UNSATISFIED_RANGE.matchEntire(connection.getHeaderField("Content-Range").orEmpty())
                        if (reported != null && reported.groupValues[1].toLong() == offset && offset > 0) {
                            publish(part, target)
                            return@withContext
                        }
                        part.delete()
                        etagFile.delete()
                        throw IOException("Range not satisfiable")
                    }

                    else -> {
                        throw IOException("HTTP $code")
                    }
                }
                if (total <= 0) throw IOException("Unknown model size")

                var written = if (append) offset else 0L
                onProgress(written, total)
                var reported = written
                connection.inputStream.use { input ->
                    FileOutputStream(part, append).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            written += read
                            currentCoroutineContext().ensureActive()
                            if (written - reported >= PROGRESS_STEP) {
                                onProgress(written, total)
                                reported = written
                            }
                        }
                    }
                }
                onProgress(written, total)

                val length = part.length()
                if (length != total) {
                    if (length > total) part.delete()
                    throw IOException("Incomplete download: $length of $total")
                }
                publish(part, target)
            } finally {
                connection.disconnect()
            }
        }

        private fun publish(
            part: File,
            target: File,
        ) {
            Files.move(
                part.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
            File(part.path + ETAG_SUFFIX).delete()
        }

        companion object {
            const val PART_SUFFIX = ".part"
            const val ETAG_SUFFIX = ".etag"
            private const val BUFFER_SIZE = 64 * 1024
            private const val PROGRESS_STEP = 1024 * 1024
            private val UNSATISFIED_RANGE = Regex("^bytes \\*/(\\d+)$")
            private val CONTENT_RANGE = Regex("^bytes (\\d+)-(\\d+)/(\\d+)$")
        }
    }
