package bot.honoka.app.data.api

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

sealed interface ParseResult {
    data object Ignore : ParseResult
    data object Done : ParseResult
    data class Delta(val delta: StreamDelta) : ParseResult
    data class Failure(val message: String?) : ParseResult
}

object SseParser {
    fun parseDataLine(line: String): ParseResult {
        val trimmed = line.trim()
        if (!trimmed.startsWith("data:")) return ParseResult.Ignore
        val payload = trimmed.substring(5).trim()
        if (payload.isEmpty()) return ParseResult.Ignore
        if (payload == "[DONE]") return ParseResult.Done
        return try {
            val element = ApiJson.parseToJsonElement(payload)
            if (element !is JsonObject) return ParseResult.Ignore
            val error = element["error"]
            if (error != null && error !is JsonNull) {
                val message = when (error) {
                    is JsonObject -> error["message"]?.jsonPrimitive?.contentOrNull
                    is JsonPrimitive -> error.contentOrNull
                    else -> null
                }
                return ParseResult.Failure(message?.let(ApiErrorParser::redact))
            }
            val chunk = ApiJson.decodeFromJsonElement(ChatChunk.serializer(), element)
            val body = chunk.choices.firstOrNull()?.delta
                ?: chunk.choices.firstOrNull()?.message
            val content = body?.content
            val reasoning = body?.reasoningContent
            if (content.isNullOrEmpty() && reasoning.isNullOrEmpty()) {
                ParseResult.Ignore
            } else {
                ParseResult.Delta(StreamDelta(content = content, reasoning = reasoning))
            }
        } catch (_: Exception) {
            ParseResult.Ignore
        }
    }
}
