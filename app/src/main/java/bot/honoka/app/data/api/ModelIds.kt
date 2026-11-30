package bot.honoka.app.data.api

private val MODEL_ID = Regex("[A-Za-z0-9._-]{1,80}")

fun sanitizeModelId(raw: String): String? {
    val id = raw.trim()
    if (!MODEL_ID.matches(id)) return null
    return id
}
