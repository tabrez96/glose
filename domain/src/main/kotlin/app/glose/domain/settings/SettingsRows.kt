package app.glose.domain.settings

import app.glose.domain.model.BuiltInMode
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import app.glose.domain.vocabulary.parseVocabulary

private const val MIB = 1024L * 1024L

private fun mib(bytes: Long) = bytes / MIB

fun modeSubtitle(builtIn: BuiltInMode?): String =
    when (builtIn) {
        BuiltInMode.LEARN -> "Key terms, simple explanations, what to learn next"
        BuiltInMode.MEETING -> "Decisions, actions, owners, open questions"
        null -> "Your own mode"
    }

fun vocabularySubtitle(raw: String): String {
    val terms = parseVocabulary(raw)
    return if (terms.isEmpty()) "Used for every recording. None yet" else "Used for every recording: " + terms.joinToString(", ")
}

/** The Speech model row on Settings. A null [fraction] means no progress bar. */
data class SpeechModelRow(
    val subtitle: String,
    val fraction: Float?,
)

fun speechModelRow(
    current: SpeechModel,
    currentStatus: ModelStatus,
    pending: SpeechModel?,
    pendingStatus: ModelStatus?,
): SpeechModelRow {
    if (pending != null) {
        val inUse = "${current.label} in use"
        return when (pendingStatus) {
            is ModelStatus.Downloading -> {
                val total = if (pendingStatus.totalBytes > 0) mib(pendingStatus.totalBytes) else pending.sizeMb.toLong()
                SpeechModelRow(
                    "$inUse · downloading ${pending.label}, ${mib(pendingStatus.bytes)} of $total MB",
                    pendingStatus.fraction,
                )
            }

            ModelStatus.Failed -> {
                SpeechModelRow("$inUse · ${pending.label} download stopped", null)
            }

            ModelStatus.Ready -> {
                SpeechModelRow("${pending.label} · ${pending.sizeMb} MB · downloaded", null)
            }

            ModelStatus.Waiting, ModelStatus.NotDownloaded, null -> {
                SpeechModelRow("$inUse · ${pending.label} waits for Wi-Fi", 0f)
            }
        }
    }
    return when (currentStatus) {
        is ModelStatus.Downloading -> {
            val total = if (currentStatus.totalBytes > 0) mib(currentStatus.totalBytes) else current.sizeMb.toLong()
            SpeechModelRow("${current.label} · downloading, ${mib(currentStatus.bytes)} of $total MB", currentStatus.fraction)
        }

        ModelStatus.Waiting -> {
            SpeechModelRow("${current.label} · waits for Wi-Fi", 0f)
        }

        ModelStatus.Failed -> {
            SpeechModelRow("${current.label} · download stopped", null)
        }

        ModelStatus.Ready -> {
            SpeechModelRow("${current.label} · ${current.sizeMb} MB · downloaded", null)
        }

        ModelStatus.NotDownloaded -> {
            SpeechModelRow("${current.label} · not downloaded", null)
        }
    }
}
