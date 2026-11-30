package bot.honoka.app.data

object ConversationTitles {
    const val MAX_LENGTH = 42

    fun fromMessage(text: String, fallback: String): String {
        val cleaned = WHITESPACE.replace(text, " ").trim()
        if (cleaned.isEmpty()) return fallback
        if (cleaned.length <= MAX_LENGTH) return cleaned
        return cleaned.take(MAX_LENGTH - 1).trimEnd() + "…"
    }

    private val WHITESPACE = Regex("\\s+")
}
