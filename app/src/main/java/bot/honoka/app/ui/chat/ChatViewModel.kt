package bot.honoka.app.ui.chat

import android.app.Application
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import bot.honoka.app.HonokaApplication
import bot.honoka.app.R
import bot.honoka.app.data.ConversationTitles
import bot.honoka.app.data.api.DEFAULT_MODEL_ID
import bot.honoka.app.data.api.HONOKA_SYSTEM_PROMPT
import bot.honoka.app.data.api.XaiException
import bot.honoka.app.data.api.buildApiMessages
import bot.honoka.app.data.api.sanitizeModelId
import bot.honoka.app.data.local.ConversationEntity
import bot.honoka.app.data.local.MessageEntity
import bot.honoka.app.data.local.MessageRole
import bot.honoka.app.data.local.MessageStatus
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ChatUiState(
    val conversationId: Long?,
    val title: String,
    val messages: List<MessageEntity>,
    val conversations: List<ConversationEntity>,
    val draft: String,
    val isStreaming: Boolean,
    val hasApiKey: Boolean,
    val modelId: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    application: Application,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(application) {
    private val container = (application as HonokaApplication).container
    private val conversationDao = container.database.conversations()
    private val messageDao = container.database.messages()
    private val settings = container.settings
    private val client = container.client

    private val conversationId: StateFlow<Long?> = savedState.getStateFlow("conversation_id", null)
    private val draft: StateFlow<String> = savedState.getStateFlow("draft", "")
    private val isStreaming = MutableStateFlow(false)
    private val generationMutex = Mutex()
    private var streamJob: Job? = null

    private val messages = conversationId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else messageDao.observe(id)
    }

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events

    val uiState: StateFlow<ChatUiState> = combine(
        conversationId,
        messages,
        conversationDao.observeAll(),
        draft,
        isStreaming,
    ) { id, msgs, convs, draftText, streaming ->
        Core(id, msgs, convs, draftText, streaming)
    }.combine(settings.hasApiKey) { core, hasKey ->
        core to hasKey
    }.combine(settings.model) { (core, hasKey), model ->
        ChatUiState(
            conversationId = core.id,
            title = core.conversations.firstOrNull { it.id == core.id }?.title ?: str(R.string.default_title),
            messages = core.messages,
            conversations = core.conversations,
            draft = core.draft,
            isStreaming = core.streaming,
            hasApiKey = hasKey,
            modelId = model.ifBlank { DEFAULT_MODEL_ID },
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ChatUiState(
            conversationId = conversationId.value,
            title = str(R.string.default_title),
            messages = emptyList(),
            conversations = emptyList(),
            draft = draft.value,
            isStreaming = false,
            hasApiKey = settings.currentApiKey().isNotBlank(),
            modelId = DEFAULT_MODEL_ID,
        ),
    )

    fun onDraftChange(value: String) {
        savedState["draft"] = value
    }

    fun send(preset: String? = null) {
        if (isStreaming.value) return
        val text = (preset ?: draft.value).trim()
        if (text.isEmpty()) return
        if (settings.currentApiKey().isBlank()) {
            toast(str(R.string.error_missing_key))
            return
        }
        if (preset == null) savedState["draft"] = ""
        start(conversationId.value, text)
    }

    fun retry() {
        if (isStreaming.value) return
        val id = conversationId.value ?: return
        if (settings.currentApiKey().isBlank()) {
            toast(str(R.string.error_missing_key))
            return
        }
        isStreaming.value = true
        streamJob = viewModelScope.launch {
            generationMutex.withLock {
                try {
                    val last = messageDao.list(id).lastOrNull()
                    if (last != null && last.role == MessageRole.ASSISTANT && last.status != MessageStatus.COMPLETE) {
                        messageDao.deleteById(last.id)
                    }
                    generate(id, newUserText = null)
                } finally {
                    isStreaming.value = false
                }
            }
        }
    }

    fun stop() {
        streamJob?.cancel()
    }

    fun newChat() {
        viewModelScope.launch {
            streamJob?.cancelAndJoin()
            savedState["conversation_id"] = null
            savedState["draft"] = ""
        }
    }

    fun openConversation(id: Long) {
        if (conversationId.value == id) return
        viewModelScope.launch {
            streamJob?.cancelAndJoin()
            savedState["conversation_id"] = id
        }
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            if (conversationId.value == id) {
                streamJob?.cancelAndJoin()
                savedState["conversation_id"] = null
            }
            conversationDao.delete(id)
        }
    }

    private fun start(existingId: Long?, newUserText: String) {
        if (isStreaming.value) return
        isStreaming.value = true
        streamJob = viewModelScope.launch {
            generationMutex.withLock {
                try {
                    generate(existingId, newUserText)
                } finally {
                    isStreaming.value = false
                }
            }
        }
    }

    private suspend fun generate(existingId: Long?, newUserText: String?) {
        var assistantId = -1L
        val content = StringBuilder()
        val reasoning = StringBuilder()
        try {
            val now = System.currentTimeMillis()
            val conversation = if (existingId == null) {
                requireNotNull(newUserText)
                val created = conversationDao.insert(
                    ConversationEntity(
                        title = ConversationTitles.fromMessage(newUserText, str(R.string.default_title)),
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                savedState["conversation_id"] = created
                created
            } else {
                existingId
            }
            if (newUserText != null) {
                messageDao.insert(
                    MessageEntity(
                        conversationId = conversation,
                        role = MessageRole.USER,
                        content = newUserText,
                        createdAt = now,
                        status = MessageStatus.COMPLETE,
                    ),
                )
                conversationDao.touch(conversation, now)
            }
            assistantId = messageDao.insert(
                MessageEntity(
                    conversationId = conversation,
                    role = MessageRole.ASSISTANT,
                    content = "",
                    reasoning = "",
                    createdAt = System.currentTimeMillis(),
                    status = MessageStatus.STREAMING,
                ),
            )
            val history = buildApiMessages(
                HONOKA_SYSTEM_PROMPT,
                messageDao.list(conversation),
                placeholders(),
            )
            val key = settings.currentApiKey()
            if (key.isBlank()) {
                messageDao.updateBody(assistantId, str(R.string.error_missing_key), "", MessageStatus.ERROR)
                return
            }
            val model = sanitizeModelId(settings.currentModel()) ?: DEFAULT_MODEL_ID
            var lastPersist = 0L
            suspend fun persist(force: Boolean) {
                val tick = System.nanoTime()
                if (!force && tick - lastPersist < 100_000_000L) return
                lastPersist = tick
                messageDao.updateBody(
                    assistantId,
                    content.toString(),
                    reasoning.toString(),
                    MessageStatus.STREAMING,
                )
            }
            try {
                client.streamChat(key, model, history) { delta ->
                    if (!delta.content.isNullOrEmpty()) content.append(delta.content)
                    if (!delta.reasoning.isNullOrEmpty()) reasoning.append(delta.reasoning)
                    persist(force = false)
                }
                if (content.isBlank() && reasoning.isBlank()) {
                    messageDao.updateBody(assistantId, str(R.string.error_empty), "", MessageStatus.ERROR)
                } else {
                    messageDao.updateBody(
                        assistantId,
                        content.toString(),
                        reasoning.toString(),
                        MessageStatus.COMPLETE,
                    )
                }
                conversationDao.touch(conversation, System.currentTimeMillis())
            } catch (cancel: CancellationException) {
                val body = content.toString().ifBlank { str(R.string.error_cancelled) }
                messageDao.updateBody(assistantId, body, reasoning.toString(), MessageStatus.CANCELLED)
                throw cancel
            } catch (error: XaiException) {
                Log.w(TAG, "xAI ${error.javaClass.simpleName}")
                if (content.isNotBlank() || reasoning.isNotBlank()) {
                    messageDao.updateBody(
                        assistantId,
                        content.toString(),
                        reasoning.toString(),
                        MessageStatus.CANCELLED,
                    )
                    toast(errorMessage(error))
                } else {
                    messageDao.updateBody(assistantId, errorMessage(error), "", MessageStatus.ERROR)
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            Log.w(TAG, "generation failed: ${error.javaClass.simpleName}")
            if (assistantId > 0) {
                runCatching {
                    messageDao.updateBody(assistantId, str(R.string.error_unknown), reasoning.toString(), MessageStatus.ERROR)
                }
            } else {
                toast(str(R.string.error_unknown))
            }
        }
    }

    private fun placeholders(): Set<String> = setOf(
        str(R.string.error_cancelled),
        str(R.string.error_interrupted),
        str(R.string.error_empty),
    )

    private fun errorMessage(error: XaiException): String = when (error) {
        is XaiException.Http -> httpMessage(error)
        is XaiException.Timeout -> str(R.string.error_timeout)
        is XaiException.Tls -> str(R.string.error_ssl)
        is XaiException.Network -> str(R.string.error_network)
        is XaiException.Empty -> str(R.string.error_empty)
        is XaiException.BadResponse -> str(R.string.error_bad_response)
        is XaiException.Interrupted -> str(R.string.error_stream_cut)
    }

    private fun httpMessage(error: XaiException.Http): String {
        val base = when (error.code) {
            401, 403 -> str(R.string.error_unauthorized)
            404 -> str(R.string.error_not_found)
            408 -> str(R.string.error_timeout)
            429 -> str(R.string.error_rate_limit)
            in 500..599 -> str(R.string.error_server, error.code)
            else -> str(R.string.error_api, error.code)
        }
        val detail = error.serverMessage?.takeIf { error.code != 401 && error.code != 403 }
        return if (detail.isNullOrBlank()) base else "$base\n$detail"
    }

    private fun toast(message: String) {
        _events.tryEmit(message)
    }

    private fun str(@StringRes id: Int, vararg args: Any): String {
        return getApplication<Application>().getString(id, *args)
    }

    private data class Core(
        val id: Long?,
        val messages: List<MessageEntity>,
        val conversations: List<ConversationEntity>,
        val draft: String,
        val streaming: Boolean,
    )

    companion object {
        private const val TAG = "Honoka"

        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val handle = extras.createSavedStateHandle()
                @Suppress("UNCHECKED_CAST")
                return ChatViewModel(app, handle) as T
            }
        }
    }
}
