package bot.honoka.app.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiErrorParserTest {
    @Test
    fun readsOpenAiStyleMessage() {
        val body = """{"error":{"message":"Model not found","type":"invalid_request_error"}}"""
        assertEquals("Model not found", ApiErrorParser.message(body))
    }

    @Test
    fun readsStringErrorAndRedacts() {
        val body = """{"error":"bad key xai-FAKEKEYFORTEST000000"}"""
        assertEquals("bad key xai-…", ApiErrorParser.message(body))
    }

    @Test
    fun blankAndGarbage() {
        assertNull(ApiErrorParser.message(""))
        assertNull(ApiErrorParser.message("<html>nope</html>"))
    }
}
