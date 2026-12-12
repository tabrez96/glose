package app.glose.domain.model

enum class BuiltInMode { LEARN, MEETING }

data class Mode(
    val id: Long,
    val name: String,
    val template: String,
    val builtIn: BuiltInMode?,
    val isDefault: Boolean,
    val sortOrder: Int,
)
