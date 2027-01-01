package app.glose.domain.ai

/** Why a request to a provider did not produce an answer. */
enum class AiFailure(
    val title: (AiProvider) -> String,
    val detail: (AiProvider) -> String,
    val hint: (AiProvider) -> String,
) {
    BAD_KEY(
        { "${it.displayName} didn't accept your key" },
        { "${it.company} says the key is wrong or has been turned off." },
        { "Check the key in your ${it.company} account, then replace it and try again." },
    ),
    NO_KEY(
        { "No ${it.displayName} key on this phone" },
        { "The key was removed before the request was sent." },
        { "Add a key in Your API keys, then try again." },
    ),
    RATE_LIMIT(
        { "${it.displayName} says slow down" },
        { "${it.company} is limiting requests on your account, or your credit has run out." },
        { "Wait a minute and try again, or check your plan and credit with the provider." },
    ),
    BAD_REQUEST(
        { "${it.displayName} couldn't take this request" },
        { "It may be the model or the length of the transcript." },
        { "Try a different model, or copy the request instead." },
    ),
    TOO_LONG(
        { "The request was too long for ${it.displayName}" },
        { "${it.company} couldn't take a transcript this long with this model." },
        { "Try a different model, or copy the request and use an app that takes longer text." },
    ),
    SERVER(
        { "${it.displayName} had a problem" },
        { "${it.company} couldn't answer just now. That's on their side." },
        { "Try again in a few minutes." },
    ),
    NO_INTERNET(
        { "Couldn't reach ${it.displayName}" },
        { "Your phone doesn't seem to be online." },
        { "Check your connection and try again." },
    ),
    TIMEOUT(
        { "${it.displayName} took too long" },
        { "No answer arrived in time." },
        { "Try again, or pick a faster model." },
    ),
    INTERRUPTED(
        { "The request was interrupted" },
        { "Glose was closed before the answer arrived." },
        { "Try again when you're ready." },
    ),
    OTHER(
        { "${it.displayName} sent something Glose couldn't use" },
        { "The answer was empty or in a format Glose didn't expect." },
        { "Try again. If it keeps happening, copy the request instead." },
    ),
    ;

    /** What every failure says: the user loses nothing. */
    val reassurance: String get() = "Nothing is lost: your recording, transcript and this request are all kept."

    companion object {
        fun fromHttpStatus(status: Int): AiFailure =
            when (status) {
                401, 403 -> BAD_KEY
                400 -> BAD_REQUEST
                413 -> TOO_LONG
                429 -> RATE_LIMIT
                in 500..599 -> SERVER
                else -> OTHER
            }

        fun fromName(name: String?): AiFailure = entries.firstOrNull { it.name == name } ?: OTHER
    }
}
