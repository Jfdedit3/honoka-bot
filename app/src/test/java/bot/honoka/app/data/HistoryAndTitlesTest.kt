package bot.honoka.app.data

import bot.honoka.app.data.api.HONOKA_SYSTEM_PROMPT
import bot.honoka.app.data.api.buildApiMessages
import bot.honoka.app.data.api.sanitizeModelId
import bot.honoka.app.data.local.MessageEntity
import bot.honoka.app.data.local.MessageRole
import bot.honoka.app.data.local.MessageStatus
import bot.honoka.app.data.settings.normalizeApiKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryAndTitlesTest {
    @Test
    fun historySkipsErrorsStreamingAndPlaceholders() {
        val messages = listOf(
            message(MessageRole.USER, "Salut", MessageStatus.COMPLETE),
            message(MessageRole.ASSISTANT, "Génération arrêtée.", MessageStatus.CANCELLED),
            message(MessageRole.ASSISTANT, "réponse partielle", MessageStatus.CANCELLED),
            message(MessageRole.ASSISTANT, "clé refusée", MessageStatus.ERROR),
            message(MessageRole.ASSISTANT, "en cours", MessageStatus.STREAMING),
            message(MessageRole.USER, "   ", MessageStatus.COMPLETE),
        )
        val api = buildApiMessages(HONOKA_SYSTEM_PROMPT, messages, setOf("Génération arrêtée."))
        assertEquals("system", api.first().role)
        assertTrue(api.first().content.contains("Honoka"))
        assertEquals(
            listOf("Salut", "réponse partielle"),
            api.drop(1).map { it.content },
        )
    }

    @Test
    fun titlesCollapseWhitespaceAndTruncate() {
        assertEquals("Nouvelle conversation", ConversationTitles.fromMessage("  \n ", "Nouvelle conversation"))
        assertEquals("bonjour le monde", ConversationTitles.fromMessage("  bonjour\n\nle   monde  ", "x"))
        val long = "é".repeat(50)
        val title = ConversationTitles.fromMessage(long, "x")
        assertEquals(42, title.length)
        assertTrue(title.endsWith("…"))
    }

    @Test
    fun modelIds() {
        assertEquals("grok-4.7", sanitizeModelId(" grok-4.7 "))
        assertEquals("grok-4.20-0309-reasoning", sanitizeModelId("grok-4.20-0309-reasoning"))
        assertNull(sanitizeModelId("grok 4"))
        assertNull(sanitizeModelId("../etc"))
        assertNull(sanitizeModelId(""))
        assertFalse(sanitizeModelId("a".repeat(81)).let { it != null })
    }

    @Test
    fun apiKeyNormalizationStripsBearerAndWhitespace() {
        assertEquals("test-key", normalizeApiKey("  Bearer test-key \n"))
        assertEquals("xai-abc", normalizeApiKey("xai-\nabc"))
        assertEquals("", normalizeApiKey("   "))
    }

    private fun message(role: String, content: String, status: String) = MessageEntity(
        conversationId = 1,
        role = role,
        content = content,
        createdAt = 0,
        status = status,
    )
}
