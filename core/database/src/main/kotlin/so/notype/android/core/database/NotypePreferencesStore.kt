package so.notype.android.core.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import so.notype.android.core.common.CleanupMode
import so.notype.android.core.common.LanguageMode

private val Context.notypeDataStore: DataStore<Preferences> by preferencesDataStore(name = "notype_preferences")

data class UserPreferences(
    val languageMode: LanguageMode = LanguageMode.EN,
    val cleanupMode: CleanupMode = CleanupMode.PRESERVE_EXACT_WORDING,
    val removeFillers: Boolean = false,
    val retentionPolicy: RetentionPolicy = RetentionPolicy.THIRTY_DAYS,
    val localLlmEnabled: Boolean = false,
)

class NotypePreferencesStore(private val context: Context) {
    val preferences: Flow<UserPreferences> = context.notypeDataStore.data.map { prefs ->
        UserPreferences(
            languageMode = LanguageMode.fromCode(prefs[KEY_LANGUAGE] ?: "") ?: LanguageMode.EN,
            cleanupMode = runCatching {
                CleanupMode.valueOf(prefs[KEY_CLEANUP_MODE] ?: CleanupMode.PRESERVE_EXACT_WORDING.name)
            }.getOrDefault(CleanupMode.PRESERVE_EXACT_WORDING),
            removeFillers = prefs[KEY_REMOVE_FILLERS] ?: false,
            retentionPolicy = RetentionPolicy.fromName(prefs[KEY_RETENTION]),
            localLlmEnabled = prefs[KEY_LOCAL_LLM_ENABLED] ?: false,
        )
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.notypeDataStore.edit { it[KEY_LANGUAGE] = mode.code }
    }

    suspend fun setCleanupMode(mode: CleanupMode) {
        context.notypeDataStore.edit { it[KEY_CLEANUP_MODE] = mode.name }
    }

    suspend fun setRemoveFillers(enabled: Boolean) {
        context.notypeDataStore.edit { it[KEY_REMOVE_FILLERS] = enabled }
    }

    suspend fun setRetentionPolicy(policy: RetentionPolicy) {
        context.notypeDataStore.edit { it[KEY_RETENTION] = policy.name }
    }

    suspend fun setLocalLlmEnabled(enabled: Boolean) {
        context.notypeDataStore.edit { it[KEY_LOCAL_LLM_ENABLED] = enabled }
    }

    suspend fun resetAll() {
        context.notypeDataStore.edit { it.clear() }
    }

    companion object {
        private val KEY_LANGUAGE = stringPreferencesKey("language_mode")
        private val KEY_CLEANUP_MODE = stringPreferencesKey("cleanup_mode")
        private val KEY_REMOVE_FILLERS = booleanPreferencesKey("remove_fillers")
        private val KEY_RETENTION = stringPreferencesKey("retention_policy")
        private val KEY_LOCAL_LLM_ENABLED = booleanPreferencesKey("local_llm_enabled")
    }
}
