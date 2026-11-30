package bot.honoka.app.data.settings

fun normalizeApiKey(raw: String): String {
    var key = raw.trim()
    if (key.length >= 6 && key.regionMatches(0, "bearer", 0, 6, ignoreCase = true)) {
        key = key.substring(6).trim()
    }
    return key.replace(Regex("\\s+"), "")
}
