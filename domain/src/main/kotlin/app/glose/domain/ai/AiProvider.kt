package app.glose.domain.ai

data class AiModel(
    val id: String,
    val label: String,
)

enum class AiProvider(
    val displayName: String,
    /** Who receives the request; used in "Send this to Anthropic?". */
    val company: String,
    val models: List<AiModel>,
) {
    CLAUDE(
        "Claude",
        "Anthropic",
        listOf(
            AiModel("claude-sonnet-5-5", "Sonnet 5.5"),
            AiModel("claude-opus-5-5", "Opus 5.5"),
            AiModel("claude-haiku-4-5-20251001", "Haiku 4.5"),
        ),
    ),
    OPENAI(
        "OpenAI",
        "OpenAI",
        listOf(
            AiModel("gpt-5", "gpt-5"),
            AiModel("gpt-5-mini", "gpt-5-mini"),
        ),
    ),
    ;

    val defaultModel: AiModel get() = models.first()

    fun model(id: String?): AiModel = models.firstOrNull { it.id == id } ?: defaultModel
}

/** Shows the start of a key (its "sk-ant-" style prefix) and its last four characters, never the rest. */
fun maskKey(key: String): String {
    val visible = key.trim()
    if (visible.length < 12) return "••••••••"
    val prefix = visible.take(9).substring(0, visible.take(9).lastIndexOf('-') + 1)
    return prefix + "••••••••" + visible.takeLast(4)
}
