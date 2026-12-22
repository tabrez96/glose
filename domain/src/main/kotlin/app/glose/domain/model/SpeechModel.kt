package app.glose.domain.model

/**
 * `sizeMb` is in MiB, which is how the sizes shown to people are computed.
 * `minutesPerHour` estimates the minutes to transcribe one hour of audio (the S01 estimates).
 */
enum class SpeechModel(
    val fileName: String,
    val label: String,
    val sizeMb: Int,
    val minutesPerHour: Int,
) {
    BASE("ggml-base.bin", "Base", 142, 10),
    SMALL("ggml-small.bin", "Small", 466, 30),
}
