package bot.honoka.app.data.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import bot.honoka.app.data.api.DEFAULT_MODEL_ID
import bot.honoka.app.data.api.sanitizeModelId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.settingsDataStore by preferencesDataStore(name = "honoka_settings")

class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = createPrefs()

    val hasApiKey: Flow<Boolean> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(currentApiKey().isNotBlank())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(currentApiKey().isNotBlank())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    val model: Flow<String> = appContext.settingsDataStore.data
        .map { stored -> stored[MODEL_KEY]?.let(::sanitizeModelId) ?: DEFAULT_MODEL_ID }
        .distinctUntilChanged()

    fun currentApiKey(): String = prefs.getString(KEY_API, "").orEmpty()

    suspend fun currentModel(): String = model.first()

    suspend fun setApiKey(value: String) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY_API, value).commit()
    }

    suspend fun setModel(value: String) {
        val sanitized = sanitizeModelId(value) ?: DEFAULT_MODEL_ID
        appContext.settingsDataStore.edit { it[MODEL_KEY] = sanitized }
    }

    private fun createPrefs(): SharedPreferences {
        return try {
            openEncrypted()
        } catch (error: Exception) {
            Log.w(TAG, "resetting unreadable secret prefs: ${error.javaClass.simpleName}")
            appContext.deleteSharedPreferences(PREFS_NAME)
            openEncrypted()
        }
    }

    private fun openEncrypted(): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private companion object {
        const val TAG = "Honoka"
        const val PREFS_NAME = "honoka_secure_prefs"
        const val KEY_API = "xai_api_key"
        val MODEL_KEY = stringPreferencesKey("model_id")
    }
}
