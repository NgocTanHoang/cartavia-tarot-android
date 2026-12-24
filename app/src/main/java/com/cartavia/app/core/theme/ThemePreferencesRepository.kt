package com.cartavia.app.core.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class AiRoutingMode(val labelVi: String) {
    AUTO("Tự động"),
    ONLINE_DEEP("AI Chuyên sâu"),
    LOCAL_SLM("AI Thiết bị"),
    OFFLINE_RULES("Bản chuẩn Offline")
}

@Singleton
class ThemePreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    @Volatile
    var cachedThemeMode: ThemeMode? = null
        private set

    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_THEME_MODE]
        (ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK).also {
            cachedThemeMode = it
        }
    }

    val useAiInterpretation: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_USE_AI_INTERPRETATION] ?: true
    }

    val customGeminiApiKey: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_CUSTOM_GEMINI_API_KEY] ?: ""
    }

    val useLocalSlm: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_USE_LOCAL_SLM] ?: false
    }

    val selectedSlmModelId: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_SELECTED_SLM_MODEL_ID] ?: DEFAULT_SLM_MODEL_ID
    }

    val slmUseGpuBackend: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SLM_USE_GPU] ?: false
    }

    val aiRoutingMode: Flow<AiRoutingMode> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_AI_ROUTING_MODE]
        AiRoutingMode.entries.firstOrNull { it.name == raw } ?: AiRoutingMode.AUTO
    }

    val enableJournalPersonalization: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_JOURNAL_PERSONALIZATION] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        cachedThemeMode = mode
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setUseAiInterpretation(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_USE_AI_INTERPRETATION] = enabled
        }
    }

    suspend fun setCustomGeminiApiKey(apiKey: String) {
        dataStore.edit { prefs ->
            prefs[KEY_CUSTOM_GEMINI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setUseLocalSlm(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_USE_LOCAL_SLM] = enabled
        }
    }

    suspend fun setSelectedSlmModelId(modelId: String) {
        dataStore.edit { prefs ->
            prefs[KEY_SELECTED_SLM_MODEL_ID] = modelId
        }
    }

    suspend fun setSlmUseGpuBackend(useGpu: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SLM_USE_GPU] = useGpu
        }
    }

    suspend fun setAiRoutingMode(mode: AiRoutingMode) {
        dataStore.edit { prefs ->
            prefs[KEY_AI_ROUTING_MODE] = mode.name
        }
    }

    suspend fun setEnableJournalPersonalization(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_JOURNAL_PERSONALIZATION] = enabled
        }
    }

    companion object {
        val KEY_THEME_MODE = stringPreferencesKey("cartavia_theme_mode")
        val KEY_USE_AI_INTERPRETATION = booleanPreferencesKey("cartavia_use_ai_interpretation")
        val KEY_CUSTOM_GEMINI_API_KEY = stringPreferencesKey("cartavia_custom_gemini_api_key")
        val KEY_USE_LOCAL_SLM = booleanPreferencesKey("cartavia_use_local_slm")
        val KEY_SELECTED_SLM_MODEL_ID = stringPreferencesKey("cartavia_selected_slm_model_id")
        val KEY_SLM_USE_GPU = booleanPreferencesKey("cartavia_slm_use_gpu")
        val KEY_AI_ROUTING_MODE = stringPreferencesKey("cartavia_ai_routing_mode")
        val KEY_JOURNAL_PERSONALIZATION = booleanPreferencesKey("cartavia_journal_personalization")
        const val DEFAULT_SLM_MODEL_ID = "qwen3_1_7b_q4"
    }
}
