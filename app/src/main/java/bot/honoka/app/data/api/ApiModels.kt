package bot.honoka.app.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val ApiJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ApiMessage>,
    val stream: Boolean,
)

@Serializable
data class ApiMessage(
    val role: String,
    val content: String,
)

@Serializable
data class ChatChunk(
    val choices: List<ChatChoice> = emptyList(),
)

@Serializable
data class ChatChoice(
    val delta: ChoiceBody? = null,
    val message: ChoiceBody? = null,
)

@Serializable
data class ChoiceBody(
    val role: String? = null,
    val content: String? = null,
    @SerialName("reasoning_content") val reasoningContent: String? = null,
)

data class StreamDelta(
    val content: String? = null,
    val reasoning: String? = null,
)
