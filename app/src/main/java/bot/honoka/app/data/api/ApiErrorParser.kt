package bot.honoka.app.data.api

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object ApiErrorParser {
    private val secret = Regex("(?i)\\b(?:xai|sk)-[A-Za-z0-9_\\-]{6,}")

    fun message(body: String): String? {
        if (body.isBlank()) return null
        val parsed = try {
            val element = ApiJson.parseToJsonElement(body.take(8_000))
            val obj = element as? JsonObject ?: return null
            when (val error = obj["error"]) {
                is JsonObject -> error["message"]?.jsonPrimitive?.contentOrNull
                is JsonPrimitive -> error.contentOrNull
                else -> obj["message"]?.jsonPrimitive?.contentOrNull
            }
        } catch (_: Exception) {
            null
        }
        return parsed?.let(::redact)?.take(300)
    }

    fun redact(text: String): String {
        return secret.replace(text) { match ->
            val prefix = match.value.substringBefore('-')
            "$prefix-…"
        }.replace('\n', ' ').trim()
    }
}
