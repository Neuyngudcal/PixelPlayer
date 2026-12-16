package com.theveloper.pixelplay.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.theveloper.pixelplay.data.ai.provider.AiProvider
import com.theveloper.pixelplay.data.security.AiSecretsStore
import com.theveloper.pixelplay.data.security.SecretStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @AiSecretsStore private val secretStore: SecretStore
) {
    companion object {
        val DEFAULT_SYSTEM_PROMPT = """
            You are 'Vibe-Engine', a professional music curator.
            Analyze the user's request and listening profile to provide perfect music recommendations.
            Always prioritize flow, emotional resonance, and discovery.
        """.trimIndent()
        
        val DEFAULT_DEEPSEEK_SYSTEM_PROMPT = DEFAULT_SYSTEM_PROMPT
        val DEFAULT_GROQ_SYSTEM_PROMPT = DEFAULT_SYSTEM_PROMPT
        val DEFAULT_MISTRAL_SYSTEM_PROMPT = DEFAULT_SYSTEM_PROMPT
        val DEFAULT_NVIDIA_SYSTEM_PROMPT = DEFAULT_SYSTEM_PROMPT
        val DEFAULT_KIMI_SYSTEM_PROMPT = DEFAULT_SYSTEM_PROMPT
        val DEFAULT_GLM_SYSTEM_PROMPT = DEFAULT_SYSTEM_PROMPT
        val DEFAULT_OPENAI_SYSTEM_PROMPT = DEFAULT_SYSTEM_PROMPT
        val DEFAULT_OPENROUTER_SYSTEM_PROMPT = DEFAULT_SYSTEM_PROMPT
    }

    private object Keys {
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val SAFE_TOKEN_LIMIT = booleanPreferencesKey("safe_token_limit")
        val AI_TEMPERATURE = floatPreferencesKey("ai_temperature")
        val AI_TOP_P = floatPreferencesKey("ai_top_p")
        val AI_TOP_K = intPreferencesKey("ai_top_k")
        val AI_MAX_TOKENS = intPreferencesKey("ai_max_tokens")
        val AI_PRESENCE_PENALTY = floatPreferencesKey("ai_presence_penalty")
        val AI_FREQUENCY_PENALTY = floatPreferencesKey("ai_frequency_penalty")
        val AI_SAMPLE_SIZE = intPreferencesKey("ai_sample_size")
        val AI_DIGEST_MODE = stringPreferencesKey("ai_digest_mode")
        val AI_INCLUDE_EXTENDED_FIELDS = booleanPreferencesKey("ai_include_extended_fields")

        // Offline GGUF LLM preferences
        val ACTIVE_OFFLINE_MODEL_PATH = stringPreferencesKey("active_offline_model_path")
        val ACTIVE_OFFLINE_MODEL_NAME = stringPreferencesKey("active_offline_model_name")
        val ACTIVE_OFFLINE_MODEL_ID = stringPreferencesKey("active_offline_model_id")
        val OFFLINE_HARDWARE_PASSED = booleanPreferencesKey("offline_hardware_passed")
        val OFFLINE_THREADS_COUNT = intPreferencesKey("offline_threads_count")
        val OFFLINE_USE_GPU = booleanPreferencesKey("offline_use_gpu")
        val OFFLINE_LAST_BENCHMARK_SPEED = floatPreferencesKey("offline_last_benchmark_speed")

        // Android AICore (Gemini Nano NPU) preferences
        val AICORE_SUPPORTED = booleanPreferencesKey("aicore_supported")
        val AICORE_BASE_MODEL_NAME = stringPreferencesKey("aicore_base_model_name")

        fun apiKeyName(provider: AiProvider): String = "${provider.name.lowercase()}_api_key"
        fun getApiKey(provider: AiProvider) = stringPreferencesKey(apiKeyName(provider))
        fun getModel(provider: AiProvider) = stringPreferencesKey("${provider.name.lowercase()}_model")
        fun getSystemPrompt(provider: AiProvider) = stringPreferencesKey("${provider.name.lowercase()}_system_prompt")
        fun getBaseUrl(provider: AiProvider) = stringPreferencesKey("${provider.name.lowercase()}_base_url")
    }

    private val migrationMutex = Mutex()

    @Volatile
    private var migrationCompleted = false

    private val apiKeysState = MutableStateFlow(readAllApiKeysFromSecretStore())

    private val migratedApiKeysFlow: Flow<Map<AiProvider, String>> = apiKeysState
        .onStart { migratePlaintextApiKeysIfNeeded() }

    private fun readAllApiKeysFromSecretStore(): Map<AiProvider, String> {
        return AiProvider.entries.associateWith { provider ->
            secretStore.getSecret(Keys.apiKeyName(provider))?.trim().orEmpty()
        }
    }

    /**
     * One-time idempotent migration from legacy plaintext DataStore API keys to encrypted [SecretStore].
     */
    suspend fun migratePlaintextApiKeysIfNeeded() {
        if (migrationCompleted) return
        migrationMutex.withLock {
            if (migrationCompleted) return
            val snapshot = dataStore.safeData.first()
            val keysToRemove = mutableListOf<Preferences.Key<String>>()
            var allPersisted = true

            for (provider in AiProvider.entries) {
                val prefKey = Keys.getApiKey(provider)
                if (!snapshot.contains(prefKey)) continue

                val legacyPlaintext = snapshot[prefKey]?.trim().orEmpty()
                if (legacyPlaintext.isEmpty()) {
                    keysToRemove += prefKey
                    continue
                }

                val existingSecret = secretStore.getSecret(prefKey.name)?.trim().orEmpty()
                if (existingSecret.isNotEmpty()) {
                    keysToRemove += prefKey
                } else if (secretStore.putSecret(prefKey.name, legacyPlaintext)) {
                    keysToRemove += prefKey
                } else {
                    allPersisted = false
                }
            }

            if (keysToRemove.isNotEmpty()) {
                dataStore.edit { preferences ->
                    keysToRemove.forEach { key -> preferences.remove(key) }
                }
            }

            apiKeysState.value = readAllApiKeysFromSecretStore()
            if (allPersisted) {
                migrationCompleted = true
            }
        }
    }

    // Generic accessors for AiHandler
    fun getApiKey(provider: AiProvider): Flow<String> =
        migratedApiKeysFlow
            .map { keys -> keys[provider].orEmpty() }
            .distinctUntilChanged()

    fun getModel(provider: AiProvider): Flow<String> =
        dataStore.safeData.map { preferences -> preferences[Keys.getModel(provider)] ?: "" }
            .distinctUntilChanged()

    fun getSystemPrompt(provider: AiProvider): Flow<String> =
        dataStore.safeData.map { preferences ->
            preferences[Keys.getSystemPrompt(provider)] ?: DEFAULT_SYSTEM_PROMPT
        }.distinctUntilChanged()

    fun getBaseUrl(provider: AiProvider): Flow<String> =
        dataStore.safeData.map { preferences -> preferences[Keys.getBaseUrl(provider)] ?: "" }
            .distinctUntilChanged()

    suspend fun setApiKey(provider: AiProvider, apiKey: String) {
        migratePlaintextApiKeysIfNeeded()
        val trimmed = apiKey.trim()
        val keyName = Keys.apiKeyName(provider)
        if (trimmed.isEmpty()) {
            secretStore.removeSecret(keyName)
        } else {
            secretStore.putSecret(keyName, trimmed)
        }
        dataStore.edit { preferences ->
            preferences.remove(Keys.getApiKey(provider))
        }
        apiKeysState.value = readAllApiKeysFromSecretStore()
    }

    suspend fun setModel(provider: AiProvider, model: String) {
        dataStore.edit { preferences -> preferences[Keys.getModel(provider)] = model }
    }

    suspend fun setSystemPrompt(provider: AiProvider, prompt: String) {
        dataStore.edit { preferences -> preferences[Keys.getSystemPrompt(provider)] = prompt }
    }

    suspend fun resetSystemPrompt(provider: AiProvider) {
        dataStore.edit { preferences ->
            preferences[Keys.getSystemPrompt(provider)] = DEFAULT_SYSTEM_PROMPT
        }
    }

    suspend fun setBaseUrl(provider: AiProvider, url: String) {
        dataStore.edit { preferences -> preferences[Keys.getBaseUrl(provider)] = url.trim() }
    }

    // Convenience properties for legacy compatibility (e.g. PlayerViewModel)
    val geminiApiKey: Flow<String> = getApiKey(AiProvider.GEMINI)
    val geminiModel: Flow<String> = getModel(AiProvider.GEMINI)
    val geminiSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.GEMINI)

    val deepseekApiKey: Flow<String> = getApiKey(AiProvider.DEEPSEEK)
    val deepseekModel: Flow<String> = getModel(AiProvider.DEEPSEEK)
    val deepseekSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.DEEPSEEK)

    val groqApiKey: Flow<String> = getApiKey(AiProvider.GROQ)
    val groqModel: Flow<String> = getModel(AiProvider.GROQ)
    val groqSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.GROQ)

    val mistralApiKey: Flow<String> = getApiKey(AiProvider.MISTRAL)
    val mistralModel: Flow<String> = getModel(AiProvider.MISTRAL)
    val mistralSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.MISTRAL)

    val nvidiaApiKey: Flow<String> = getApiKey(AiProvider.NVIDIA)
    val nvidiaModel: Flow<String> = getModel(AiProvider.NVIDIA)
    val nvidiaSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.NVIDIA)

    val kimiApiKey: Flow<String> = getApiKey(AiProvider.KIMI)
    val kimiModel: Flow<String> = getModel(AiProvider.KIMI)
    val kimiSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.KIMI)

    val glmApiKey: Flow<String> = getApiKey(AiProvider.GLM)
    val glmModel: Flow<String> = getModel(AiProvider.GLM)
    val glmSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.GLM)

    val openaiApiKey: Flow<String> = getApiKey(AiProvider.OPENAI)
    val openaiModel: Flow<String> = getModel(AiProvider.OPENAI)
    val openaiSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.OPENAI)

    val openrouterApiKey: Flow<String> = getApiKey(AiProvider.OPENROUTER)
    val openrouterModel: Flow<String> = getModel(AiProvider.OPENROUTER)
    val openrouterSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.OPENROUTER)

    val ollamaApiKey: Flow<String> = getApiKey(AiProvider.OLLAMA)
    val ollamaModel: Flow<String> = getModel(AiProvider.OLLAMA)
    val ollamaSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.OLLAMA)

    val customApiKey: Flow<String> = getApiKey(AiProvider.CUSTOM)
    val customModel: Flow<String> = getModel(AiProvider.CUSTOM)
    val customSystemPrompt: Flow<String> = getSystemPrompt(AiProvider.CUSTOM)
    val customBaseUrl: Flow<String> = getBaseUrl(AiProvider.CUSTOM)

    val aiProvider: Flow<String> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_PROVIDER] ?: AiProvider.ANDROID_AICORE.name }
            .distinctUntilChanged()

    /**
     * Single-pass check for whether the currently selected AI provider is ready to use,
     * avoiding combining 14 separate DataStore flows in PlayerViewModel.
     */
    val hasActiveProviderConfigured: Flow<Boolean> =
        combine(dataStore.safeData, migratedApiKeysFlow) { preferences, apiKeys ->
            val providerName = preferences[Keys.AI_PROVIDER] ?: AiProvider.ANDROID_AICORE.name
            when (providerName) {
                AiProvider.ANDROID_AICORE.name -> true
                AiProvider.OFFLINE_GGUF.name -> {
                    val path = preferences[Keys.ACTIVE_OFFLINE_MODEL_PATH]?.trim().orEmpty()
                    val passed = preferences[Keys.OFFLINE_HARDWARE_PASSED] ?: false
                    path.isNotEmpty() && passed
                }
                else -> {
                    val provider = AiProvider.fromString(providerName)
                    !apiKeys[provider].isNullOrEmpty()
                }
            }
        }.distinctUntilChanged()

    val isSafeTokenLimitEnabled: Flow<Boolean> =
        dataStore.safeData.map { preferences -> preferences[Keys.SAFE_TOKEN_LIMIT] ?: true }
            .distinctUntilChanged()

    val aiTemperature: Flow<Float> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_TEMPERATURE] ?: 0.7f }
            .distinctUntilChanged()

    val aiTopP: Flow<Float> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_TOP_P] ?: 0.95f }
            .distinctUntilChanged()

    val aiTopK: Flow<Int> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_TOP_K] ?: 64 }
            .distinctUntilChanged()

    val aiMaxTokens: Flow<Int> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_MAX_TOKENS] ?: 4096 }
            .distinctUntilChanged()

    val aiPresencePenalty: Flow<Float> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_PRESENCE_PENALTY] ?: 0.0f }
            .distinctUntilChanged()

    val aiFrequencyPenalty: Flow<Float> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_FREQUENCY_PENALTY] ?: 0.0f }
            .distinctUntilChanged()

    val aiSampleSize: Flow<Int> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_SAMPLE_SIZE] ?: 40 }
            .distinctUntilChanged()

    val aiDigestMode: Flow<String> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_DIGEST_MODE] ?: "safe" }
            .distinctUntilChanged()

    val aiIncludeExtendedFields: Flow<Boolean> =
        dataStore.safeData.map { preferences -> preferences[Keys.AI_INCLUDE_EXTENDED_FIELDS] ?: false }
            .distinctUntilChanged()

    val activeOfflineModelPath: Flow<String> =
        dataStore.safeData.map { preferences -> preferences[Keys.ACTIVE_OFFLINE_MODEL_PATH] ?: "" }
            .distinctUntilChanged()

    val activeOfflineModelName: Flow<String> =
        dataStore.safeData.map { preferences -> preferences[Keys.ACTIVE_OFFLINE_MODEL_NAME] ?: "" }
            .distinctUntilChanged()

    val activeOfflineModelId: Flow<String> =
        dataStore.safeData.map { preferences -> preferences[Keys.ACTIVE_OFFLINE_MODEL_ID] ?: "" }
            .distinctUntilChanged()

    val offlineHardwarePassed: Flow<Boolean> =
        dataStore.safeData.map { preferences -> preferences[Keys.OFFLINE_HARDWARE_PASSED] ?: false }
            .distinctUntilChanged()

    val offlineThreadsCount: Flow<Int> =
        dataStore.safeData.map { preferences -> preferences[Keys.OFFLINE_THREADS_COUNT] ?: 4 }
            .distinctUntilChanged()

    val offlineUseGpu: Flow<Boolean> =
        dataStore.safeData.map { preferences -> preferences[Keys.OFFLINE_USE_GPU] ?: false }
            .distinctUntilChanged()

    val offlineLastBenchmarkSpeed: Flow<Float> =
        dataStore.safeData.map { preferences -> preferences[Keys.OFFLINE_LAST_BENCHMARK_SPEED] ?: 0f }
            .distinctUntilChanged()

    val aiCoreSupported: Flow<Boolean> =
        dataStore.safeData.map { preferences -> preferences[Keys.AICORE_SUPPORTED] ?: false }
            .distinctUntilChanged()

    val aiCoreBaseModelName: Flow<String> =
        dataStore.safeData.map { preferences -> preferences[Keys.AICORE_BASE_MODEL_NAME] ?: "" }
            .distinctUntilChanged()

    suspend fun setAiCoreStatus(supported: Boolean, baseModelName: String) {
        dataStore.edit { preferences ->
            preferences[Keys.AICORE_SUPPORTED] = supported
            preferences[Keys.AICORE_BASE_MODEL_NAME] = baseModelName
        }
    }

    suspend fun setActiveOfflineModel(
        modelId: String,
        modelName: String,
        modelPath: String,
        hardwarePassed: Boolean,
        benchmarkSpeedTokensPerSec: Float = 0f
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.ACTIVE_OFFLINE_MODEL_ID] = modelId
            preferences[Keys.ACTIVE_OFFLINE_MODEL_NAME] = modelName
            preferences[Keys.ACTIVE_OFFLINE_MODEL_PATH] = modelPath
            preferences[Keys.OFFLINE_HARDWARE_PASSED] = hardwarePassed
            if (benchmarkSpeedTokensPerSec > 0f) {
                preferences[Keys.OFFLINE_LAST_BENCHMARK_SPEED] = benchmarkSpeedTokensPerSec
            }
        }
    }

    suspend fun clearActiveOfflineModel() {
        dataStore.edit { preferences ->
            preferences[Keys.ACTIVE_OFFLINE_MODEL_ID] = ""
            preferences[Keys.ACTIVE_OFFLINE_MODEL_NAME] = ""
            preferences[Keys.ACTIVE_OFFLINE_MODEL_PATH] = ""
            preferences[Keys.OFFLINE_HARDWARE_PASSED] = false
            preferences[Keys.OFFLINE_LAST_BENCHMARK_SPEED] = 0f
        }
    }

    suspend fun setOfflineThreadsCount(threads: Int) {
        dataStore.edit { preferences -> preferences[Keys.OFFLINE_THREADS_COUNT] = threads.coerceIn(1, 8) }
    }

    suspend fun setOfflineUseGpu(useGpu: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.OFFLINE_USE_GPU] = useGpu }
    }

    suspend fun setAiProvider(provider: String) {
        dataStore.edit { preferences -> preferences[Keys.AI_PROVIDER] = provider }
    }

    suspend fun setSafeTokenLimitEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SAFE_TOKEN_LIMIT] = enabled }
    }

    suspend fun setAiTemperature(value: Float) {
        dataStore.edit { preferences -> preferences[Keys.AI_TEMPERATURE] = value }
    }

    suspend fun setAiTopP(value: Float) {
        dataStore.edit { preferences -> preferences[Keys.AI_TOP_P] = value }
    }

    suspend fun setAiTopK(value: Int) {
        dataStore.edit { preferences -> preferences[Keys.AI_TOP_K] = value }
    }

    suspend fun setAiMaxTokens(value: Int) {
        dataStore.edit { preferences -> preferences[Keys.AI_MAX_TOKENS] = value }
    }

    suspend fun setAiPresencePenalty(value: Float) {
        dataStore.edit { preferences -> preferences[Keys.AI_PRESENCE_PENALTY] = value }
    }

    suspend fun setAiFrequencyPenalty(value: Float) {
        dataStore.edit { preferences -> preferences[Keys.AI_FREQUENCY_PENALTY] = value }
    }

    suspend fun setAiSampleSize(value: Int) {
        dataStore.edit { preferences -> preferences[Keys.AI_SAMPLE_SIZE] = value }
    }

    suspend fun setAiDigestMode(mode: String) {
        dataStore.edit { preferences -> preferences[Keys.AI_DIGEST_MODE] = mode }
    }

    suspend fun setAiIncludeExtendedFields(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.AI_INCLUDE_EXTENDED_FIELDS] = enabled }
    }
}
