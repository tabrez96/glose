package app.glose.domain.model

enum class SpeechModel(
    val fileName: String,
) {
    BASE("ggml-base.bin"),
    SMALL("ggml-small.bin"),
}
