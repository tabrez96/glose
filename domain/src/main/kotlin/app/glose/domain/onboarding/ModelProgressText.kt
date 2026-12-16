package app.glose.domain.onboarding

import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel

/** What the download card on the welcome model step shows. A null [fraction] means no bar. */
data class ModelProgressText(
    val title: String,
    val amount: String?,
    val fraction: Float?,
    val detail: String,
    val canRetry: Boolean,
)

const val WIFI_DETAIL = "Wi-Fi only. You can start recording now; transcripts are made when the download finishes."

private const val MIB = 1024L * 1024L

private fun mib(bytes: Long) = bytes / MIB

fun modelProgressText(
    model: SpeechModel,
    status: ModelStatus,
): ModelProgressText =
    when (status) {
        is ModelStatus.Downloading -> {
            ModelProgressText(
                title = "Downloading ${model.label}…",
                amount = "${mib(status.bytes)} of ${if (status.totalBytes > 0) mib(status.totalBytes) else model.sizeMb} MB",
                fraction = status.fraction,
                detail = WIFI_DETAIL,
                canRetry = false,
            )
        }

        ModelStatus.Waiting, ModelStatus.NotDownloaded -> {
            ModelProgressText("Waiting to download ${model.label}…", null, 0f, WIFI_DETAIL, false)
        }

        ModelStatus.Failed -> {
            ModelProgressText(
                "Download stopped. Try again",
                null,
                null,
                "Nothing is lost. Tap to try again; it carries on where it stopped.",
                true,
            )
        }

        ModelStatus.Ready -> {
            ModelProgressText("${model.label} is ready", "${model.sizeMb} MB", 1f, "Transcripts are made on your phone.", false)
        }
    }
