package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiProviderMode
import com.example.data.model.StorageMode
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dhanProDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dhanpro_settings"
)

data class WorkspaceSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val storageMode: StorageMode = StorageMode.FIREBASE,
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = "",
    val aiProviderMode: AiProviderMode = AiProviderMode.FIREBASE_AI_LOGIC,
    val personalGeminiApiKey: String = ""
)

class WorkspaceSettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STORAGE_MODE = stringPreferencesKey("storage_mode")
        val SUPABASE_URL = stringPreferencesKey("supabase_url")
        val SUPABASE_ANON_KEY = stringPreferencesKey("supabase_anon_key")
        val AI_PROVIDER_MODE = stringPreferencesKey("ai_provider_mode")
        val PERSONAL_GEMINI_API_KEY = stringPreferencesKey("personal_gemini_api_key")
    }

    val settingsFlow: Flow<WorkspaceSettings> = context.dhanProDataStore.data.map { prefs ->
        WorkspaceSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.LIGHT,
            storageMode = StorageMode.entries.firstOrNull { it.name == prefs[Keys.STORAGE_MODE] }
                ?: StorageMode.FIREBASE,
            supabaseUrl = prefs[Keys.SUPABASE_URL].orEmpty(),
            supabaseAnonKey = prefs[Keys.SUPABASE_ANON_KEY].orEmpty(),
            aiProviderMode = AiProviderMode.entries.firstOrNull {
                it.name == prefs[Keys.AI_PROVIDER_MODE]
            } ?: AiProviderMode.FIREBASE_AI_LOGIC,
            personalGeminiApiKey = prefs[Keys.PERSONAL_GEMINI_API_KEY].orEmpty()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dhanProDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setStorageMode(mode: StorageMode) {
        context.dhanProDataStore.edit { it[Keys.STORAGE_MODE] = mode.name }
    }

    suspend fun saveSupabaseConfig(url: String, anonKey: String) {
        context.dhanProDataStore.edit {
            it[Keys.SUPABASE_URL] = url.trim().trimEnd('/')
            it[Keys.SUPABASE_ANON_KEY] = anonKey.trim()
        }
    }

    suspend fun setAiProviderMode(mode: AiProviderMode) {
        context.dhanProDataStore.edit { it[Keys.AI_PROVIDER_MODE] = mode.name }
    }

    suspend fun savePersonalGeminiApiKey(apiKey: String) {
        context.dhanProDataStore.edit {
            it[Keys.PERSONAL_GEMINI_API_KEY] = apiKey.trim()
        }
    }
}
