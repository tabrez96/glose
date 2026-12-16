package app.glose.domain.model

/** `sizeMb` is in MiB, which is how the sizes shown to people are computed. */
enum class SpeechModel(
    val fileName: String,
    val label: String,
    val sizeMb: Int,
) {
    BASE("ggml-base.bin", "Base", 142),
    SMALL("ggml-small.bin", "Small", 466),
}
