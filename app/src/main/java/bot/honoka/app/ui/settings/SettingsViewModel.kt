package bot.honoka.app.ui.settings

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import bot.honoka.app.HonokaApplication
import bot.honoka.app.R
import bot.honoka.app.data.api.DEFAULT_MODEL_ID
import bot.honoka.app.data.api.GROK_MODELS
import bot.honoka.app.data.api.sanitizeModelId
import bot.honoka.app.data.settings.normalizeApiKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val apiKey: String = "",
    val keySaved: Boolean = false,
    val selectedModel: String = DEFAULT_MODEL_ID,
    val customModel: String = "",
    val loaded: Boolean = false,
    val saving: Boolean = false,
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = (application as HonokaApplication).container.settings
    private val _state = MutableStateFlow(SettingsUiState())
    val state = _state.asStateFlow()
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events

    init {
        viewModelScope.launch {
            val key = settings.currentApiKey()
            val model = sanitizeModelId(settings.currentModel()) ?: DEFAULT_MODEL_ID
            val known = GROK_MODELS.any { it.id == model }
            _state.value = SettingsUiState(
                apiKey = key,
                keySaved = key.isNotBlank(),
                selectedModel = if (known) model else DEFAULT_MODEL_ID,
                customModel = if (known) "" else model,
                loaded = true,
            )
        }
    }

    fun onKeyChange(value: String) = _state.update { it.copy(apiKey = value) }

    fun onSelectModel(id: String) = _state.update { it.copy(selectedModel = id, customModel = "") }

    fun onCustomModel(value: String) = _state.update { it.copy(customModel = value) }

    fun save() {
        val snapshot = _state.value
        if (snapshot.saving) return
        viewModelScope.launch {
            val custom = snapshot.customModel.trim()
            val requested = if (custom.isNotEmpty()) custom else snapshot.selectedModel
            val model = sanitizeModelId(requested)
            if (model == null) {
                toast(str(R.string.error_model_id))
                return@launch
            }
            _state.update { it.copy(saving = true) }
            settings.setModel(model)
            val normalized = normalizeApiKey(snapshot.apiKey)
            val stored = settings.currentApiKey()
            val keyToKeep = if (normalized.isNotEmpty()) {
                settings.setApiKey(normalized)
                normalized
            } else {
                stored
            }
            val known = GROK_MODELS.any { it.id == model }
            _state.update {
                it.copy(
                    apiKey = keyToKeep,
                    keySaved = keyToKeep.isNotBlank(),
                    selectedModel = if (known) model else it.selectedModel,
                    customModel = if (known) "" else model,
                    saving = false,
                )
            }
            toast(str(R.string.settings_saved))
        }
    }

    fun clearKey() {
        viewModelScope.launch {
            settings.setApiKey("")
            _state.update { it.copy(apiKey = "", keySaved = false) }
            toast(str(R.string.settings_key_cleared))
        }
    }

    private fun toast(message: String) {
        _events.tryEmit(message)
    }

    private fun str(@StringRes id: Int): String = getApplication<Application>().getString(id)

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                @Suppress("UNCHECKED_CAST")
                return SettingsViewModel(app) as T
            }
        }
    }
}
