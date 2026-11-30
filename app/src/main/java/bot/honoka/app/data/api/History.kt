package bot.honoka.app.data.api

import bot.honoka.app.data.local.MessageEntity
import bot.honoka.app.data.local.MessageRole
import bot.honoka.app.data.local.MessageStatus

fun buildApiMessages(
    systemPrompt: String,
    messages: List<MessageEntity>,
    assistantPlaceholders: Set<String> = emptySet(),
): List<ApiMessage> {
    val api = ArrayList<ApiMessage>(messages.size + 1)
    api += ApiMessage(role = "system", content = systemPrompt)
    for (message in messages) {
        if (message.role != MessageRole.USER && message.role != MessageRole.ASSISTANT) continue
        if (message.status == MessageStatus.ERROR || message.status == MessageStatus.STREAMING) continue
        if (message.content.isBlank()) continue
        if (message.role == MessageRole.ASSISTANT && message.content in assistantPlaceholders) continue
        api += ApiMessage(role = message.role, content = message.content)
    }
    return api
}
