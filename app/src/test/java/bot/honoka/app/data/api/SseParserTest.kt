package bot.honoka.app.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SseParserTest {
    @Test
    fun parsesContentDelta() {
        val line = """data: {"choices":[{"delta":{"content":"Bonjour"}}]}"""
        val parsed = SseParser.parseDataLine(line) as ParseResult.Delta
        assertEquals("Bonjour", parsed.delta.content)
        assertNull(parsed.delta.reasoning)
    }

    @Test
    fun parsesReasoningDelta() {
        val line = """data: {"choices":[{"delta":{"reasoning_content":"Je réfléchis"}}]}"""
        val parsed = SseParser.parseDataLine(line) as ParseResult.Delta
        assertEquals("Je réfléchis", parsed.delta.reasoning)
    }

    @Test
    fun doneSentinel() {
        assertTrue(SseParser.parseDataLine("data: [DONE]") is ParseResult.Done)
    }

    @Test
    fun ignoresRoleOnlyAndBlankLines() {
        assertTrue(SseParser.parseDataLine("") is ParseResult.Ignore)
        assertTrue(SseParser.parseDataLine("data: {\"choices\":[{\"delta\":{\"role\":\"assistant\"}}]}") is ParseResult.Ignore)
        assertTrue(SseParser.parseDataLine(": keep-alive") is ParseResult.Ignore)
    }

    @Test
    fun errorFrameIsFailureAndRedactsKey() {
        val line = """data: {"error":{"message":"Incorrect API key provided: xai-FAKEKEYFORTEST000000"}}"""
        val parsed = SseParser.parseDataLine(line) as ParseResult.Failure
        assertEquals("Incorrect API key provided: xai-…", parsed.message)
    }
}
