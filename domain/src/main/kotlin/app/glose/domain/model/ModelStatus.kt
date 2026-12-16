package app.glose.domain.model

/** State of a speech model on the device. */
sealed interface ModelStatus {
    data object NotDownloaded : ModelStatus

    /** Queued: waiting for an unmetered network or a retry. */
    data object Waiting : ModelStatus

    data class Downloading(
        val bytes: Long,
        val totalBytes: Long,
    ) : ModelStatus {
        val fraction: Float get() = if (totalBytes > 0) (bytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    }

    data object Failed : ModelStatus

    data object Ready : ModelStatus
}
