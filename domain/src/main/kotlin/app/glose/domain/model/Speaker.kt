package app.glose.domain.model

// No centroid or clip starts: the data layer keeps those in its Room entity, and a FloatArray breaks equals.
data class Speaker(
    val id: Long,
    val recordingId: Long,
    val index: Int,
    val name: String?,
    val role: String?,
    val personId: Long?,
)

/** "Name (role)", "Name" when there is no role, or "Speaker N" when unnamed. */
fun Speaker.label(): String {
    val name = name?.trim().orEmpty()
    val role = role?.trim().orEmpty()
    return when {
        name.isEmpty() -> "Speaker $index"
        role.isEmpty() -> name
        else -> "$name ($role)"
    }
}
