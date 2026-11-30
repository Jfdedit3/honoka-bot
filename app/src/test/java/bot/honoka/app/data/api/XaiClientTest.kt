package bot.honoka.app.data.api

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class XaiClientTest {
    private val server = MockWebServer()
    private lateinit var client: XaiClient

    @Before
    fun setUp() {
        server.start()
        client = XaiClient(
            http = OkHttpClient(),
            endpoint = server.url("/v1/chat/completions").toString(),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun streamsContentInOrderAndDoesNotPutTheKeyInTheBody() = runBlocking {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "text/event-stream")
                .setBody(
                    """
                    data: {"choices":[{"delta":{"content":"Bon"}}]}

                    data: {"choices":[{"delta":{"reasoning_content":"…" }}]}

                    data: {"choices":[{"delta":{"content":"jour"}}]}

                    data: [DONE]

                    """.trimIndent(),
                ),
        )
        val contents = mutableListOf<String>()
        val reasoning = mutableListOf<String>()
        client.streamChat("test-key", "grok-4.7", listOf(ApiMessage("user", "Salut"))) { delta ->
            delta.content?.let(contents::add)
            delta.reasoning?.let(reasoning::add)
        }
        assertEquals(listOf("Bon", "jour"), contents)
        assertEquals(listOf("…"), reasoning)
        val recorded = server.takeRequest()
        assertEquals("/v1/chat/completions", recorded.path)
        assertEquals("Bearer test-key", recorded.getHeader("Authorization"))
        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"model\":\"grok-4.7\""))
        assertTrue(body.contains("\"stream\":true"))
        assertFalse(body.contains("test-key"))
    }

    @Test
    fun readsNonStreamingJson() = runBlocking {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""{"choices":[{"message":{"role":"assistant","content":"Salut"}}]}"""),
        )
        var text = ""
        client.streamChat("test-key", "grok-4.7", listOf(ApiMessage("user", "Hi"))) { delta ->
            text += delta.content.orEmpty()
        }
        assertEquals("Salut", text)
    }

    @Test
    fun unauthorizedIncludesRedactedServerMessage() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"error":{"message":"Incorrect API key provided: xai-FAKEKEYFORTEST000000"}}"""),
        )
        try {
            client.streamChat("test-key", "grok-4.7", listOf(ApiMessage("user", "Hi"))) {}
            error("expected http error")
        } catch (http: XaiException.Http) {
            assertEquals(401, http.code)
            assertEquals("Incorrect API key provided: xai-…", http.serverMessage)
            assertFalse(http.message.orEmpty().contains("xai-FAKE"))
        }
    }

    @Test
    fun emptyStreamThrows() = runBlocking {
        server.enqueue(
            MockResponse().setHeader("Content-Type", "text/event-stream").setBody("data: [DONE]\n\n"),
        )
        try {
            client.streamChat("test-key", "grok-4.7", listOf(ApiMessage("user", "Hi"))) {}
            error("expected empty")
        } catch (_: XaiException.Empty) {
            // expected
        }
    }
}
