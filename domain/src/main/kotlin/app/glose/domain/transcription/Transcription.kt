package app.glose.domain.transcription

import app.glose.domain.audio.AudioChunk
import app.glose.domain.vocabulary.parseVocabulary

/** About 224 Whisper tokens; whole terms only, recording terms first. */
const val MAX_PROMPT_CHARS = 600

/** The recording's terms, then the global ones, deduplicated (case-insensitive), joined with ", ". */
fun whisperInitialPrompt(
    recordingVocabulary: String,
    globalVocabulary: String,
    maxChars: Int = MAX_PROMPT_CHARS,
): String {
    val terms = parseVocabulary(recordingVocabulary + "\n" + globalVocabulary)
    val prompt = StringBuilder()
    for (term in terms) {
        val length = if (prompt.isEmpty()) term.length else prompt.length + 2 + term.length
        if (length > maxChars) break
        if (prompt.isNotEmpty()) prompt.append(", ")
        prompt.append(term)
    }
    return prompt.toString()
}

/** Percent done once [doneUntilMs] of [durationMs] is transcribed, 0..100; 100 only when everything is done. */
fun transcriptionProgress(
    doneUntilMs: Long,
    durationMs: Long,
): Int {
    if (durationMs <= 0) return 100
    val percent = (doneUntilMs * 100 / durationMs).toInt().coerceIn(0, 100)
    return if (percent == 100 && doneUntilMs < durationMs) 99 else percent
}

/** Chunks still to transcribe after [transcribedUntilMs]; a chunk straddling it is trimmed to start there. */
fun remainingChunks(
    chunks: List<AudioChunk>,
    transcribedUntilMs: Long,
): List<AudioChunk> =
    chunks
        .filter { it.endMs > transcribedUntilMs }
        .map { if (it.startMs < transcribedUntilMs) it.copy(startMs = transcribedUntilMs) else it }

fun transcribingNotificationTitle(progress: Int): String = "Transcribing $progress%"
