package bot.honoka.app.data.api

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * OpenAI-compatible Chat Completions client.
 *
 * POST https://api.x.ai/v1/chat/completions
 * Streaming uses SSE (`stream: true`): each `data:` frame is a `chat.completion.chunk`
 * whose `choices[0].delta` carries `content` and, for reasoning models, `reasoning_content`.
 * The stream ends with `data: [DONE]`.
 * See https://docs.x.ai/developers/model-capabilities/text/streaming (November 2026).
 */
class XaiClient(
    private val http: OkHttpClient,
    private val endpoint: String = DEFAULT_ENDPOINT,
) {
    suspend fun streamChat(
        apiKey: String,
        model: String,
        messages: List<ApiMessage>,
        onDelta: suspend (StreamDelta) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val payload = ApiJson.encodeToString(
            ChatCompletionRequest(model = model, messages = messages, stream = true),
        )
        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream, application/json")
            .header("User-Agent", USER_AGENT)
            .post(payload.toRequestBody(JSON))
            .build()
        val call = http.newCall(request)
        coroutineContext[Job]?.invokeOnCompletion { error ->
            if (error is CancellationException) call.cancel()
        }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = try {
                        response.body?.string().orEmpty()
                    } catch (_: IOException) {
                        ""
                    }
                    throw XaiException.Http(response.code, ApiErrorParser.message(raw))
                }
                val body = response.body ?: throw XaiException.Empty()
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if ("text/event-stream" !in contentType && "json" in contentType) {
                    readJsonBody(body.string(), onDelta)
                    return@use
                }
                val source = body.source()
                var saw = false
                while (true) {
                    ensureActive()
                    val line = try {
                        source.readUtf8Line()
                    } catch (error: IOException) {
                        throw classifyIo(error, saw, isActive)
                    } ?: break
                    when (val parsed = SseParser.parseDataLine(line)) {
                        ParseResult.Ignore -> Unit
                        ParseResult.Done -> {
                            if (!saw) throw XaiException.Empty()
                            return@use
                        }
                        is ParseResult.Delta -> {
                            saw = true
                            onDelta(parsed.delta)
                        }
                        is ParseResult.Failure -> throw XaiException.Http(response.code, parsed.message)
                    }
                }
                if (!saw) throw XaiException.Empty()
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: XaiException) {
            throw error
        } catch (error: SerializationException) {
            throw XaiException.BadResponse()
        } catch (error: IOException) {
            throw classifyIo(error, saw = false, stillActive = isActive)
        }
    }

    private suspend fun readJsonBody(raw: String, onDelta: suspend (StreamDelta) -> Unit) {
        val chunk = try {
            ApiJson.decodeFromString(ChatChunk.serializer(), raw)
        } catch (_: SerializationException) {
            throw XaiException.BadResponse()
        }
        val message = chunk.choices.firstOrNull()?.message
        val content = message?.content
        val reasoning = message?.reasoningContent
        if (content.isNullOrBlank() && reasoning.isNullOrBlank()) throw XaiException.Empty()
        onDelta(StreamDelta(content = content, reasoning = reasoning))
    }

    private fun classifyIo(error: IOException, saw: Boolean, stillActive: Boolean): Exception {
        if (!stillActive) return CancellationException("Annulé", error)
        if (saw) return XaiException.Interrupted(error)
        if (error is SocketTimeoutException) return XaiException.Timeout(error)
        if (error is SSLException) return XaiException.Tls(error)
        if (error is UnknownHostException || error is ConnectException) return XaiException.Network(error)
        return XaiException.Network(error)
    }

    companion object {
        const val DEFAULT_ENDPOINT = "https://api.x.ai/v1/chat/completions"
        private const val USER_AGENT = "HonokaBot/1.0 (Android)"
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
