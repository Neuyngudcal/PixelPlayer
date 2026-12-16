package com.theveloper.pixelplay.data.ai


import com.theveloper.pixelplay.data.ai.offline.AiCoreAvailabilityStatus
import com.theveloper.pixelplay.data.ai.offline.AndroidAiCoreEngine
import com.theveloper.pixelplay.data.ai.provider.AiClientFactory
import com.theveloper.pixelplay.data.ai.provider.AiProvider
import com.theveloper.pixelplay.data.database.AiCacheDao
import com.theveloper.pixelplay.data.database.AiCacheEntity
import com.theveloper.pixelplay.data.preferences.AiPreferencesRepository
import com.theveloper.pixelplay.data.database.AiUsageDao
import com.theveloper.pixelplay.data.database.AiUsageEntity
import com.theveloper.pixelplay.di.AppScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import timber.log.Timber
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiHandler @Inject constructor(
    private val preferencesRepo: AiPreferencesRepository,
    private val clientFactory: dagger.Lazy<AiClientFactory>,
    private val androidAiCoreEngine: dagger.Lazy<AndroidAiCoreEngine>,
    private val cacheDao: dagger.Lazy<AiCacheDao>,
    private val usageDao: dagger.Lazy<AiUsageDao>,
    private val promptEngine: AiSystemPromptEngine,
    @AppScope private val appScope: CoroutineScope
) {
    // Cooldown timer: Provider -> Expiry Timestamp
    private val providerCooldowns = ConcurrentHashMap<AiProvider, Long>()
    private val COOLDOWN_DURATION_MS = 1000L * 60 * 5 // 5 minutes

    // Cache TTL: 30 minutes — prevents stale results from being served indefinitely
    private val CACHE_TTL_MS = 1000L * 60 * 30

    // Request timeout: 60 seconds max per provider attempt
    private val REQUEST_TIMEOUT_MS = 60_000L

    private fun String.sha256(): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(this.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }

    private suspend fun getBasePersona(provider: AiProvider): String {
        return preferencesRepo.getSystemPrompt(provider).first()
            .ifBlank { AiPreferencesRepository.DEFAULT_SYSTEM_PROMPT }
    }

    private suspend fun getApiKey(provider: AiProvider): String {
        return preferencesRepo.getApiKey(provider).first()
    }

    private suspend fun getModel(provider: AiProvider): String {
        return preferencesRepo.getModel(provider).first()
    }

    private suspend fun setModel(provider: AiProvider, model: String) {
        preferencesRepo.setModel(provider, model)
    }

    private data class GenerationParams(
        val temperature: Float,
        val topP: Float,
        val topK: Int,
        val maxTokens: Int,
        val presencePenalty: Float,
        val frequencyPenalty: Float,
    )

    private data class GenerationResult(
        val response: String,
        val modelUsed: String,
    )

    private suspend fun getGenerationParams(): GenerationParams {
        return GenerationParams(
            temperature = preferencesRepo.aiTemperature.first(),
            topP = preferencesRepo.aiTopP.first(),
            topK = preferencesRepo.aiTopK.first(),
            maxTokens = preferencesRepo.aiMaxTokens.first(),
            presencePenalty = preferencesRepo.aiPresencePenalty.first(),
            frequencyPenalty = preferencesRepo.aiFrequencyPenalty.first(),
        )
    }

    private suspend fun generateWithRecovery(
        provider: AiProvider,
        apiKey: String,
        systemPrompt: String,
        prompt: String,
        temperature: Float,
        topP: Float,
        topK: Int,
        maxTokens: Int,
        presencePenalty: Float,
        frequencyPenalty: Float,
    ): GenerationResult {
        val client = clientFactory.get().createClient(provider, apiKey)
        val requestedModel = getModel(provider).ifBlank { client.getDefaultModel() }

        suspend fun callWithModel(model: String): String {
            val timeoutMs = if (provider == AiProvider.OFFLINE_GGUF || provider == AiProvider.ANDROID_AICORE) {
                120_000L
            } else {
                REQUEST_TIMEOUT_MS
            }
            return try {
                withTimeout(timeoutMs) {
                    client.generateContent(
                        model, systemPrompt, prompt, temperature,
                        topP, topK, maxTokens, presencePenalty, frequencyPenalty,
                    )
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                throw com.theveloper.pixelplay.data.ai.provider.AiProviderSupport.createException(
                    providerName = provider.displayName,
                    statusCode = null,
                    transportMessage = "Request timed out after ${timeoutMs / 1000}s. The model may be overloaded.",
                    responseBody = null,
                    requestedModel = model
                )
            }
        }

        return try {
            val response = callWithModel(requestedModel)
            GenerationResult(response, requestedModel)
        } catch (e: Exception) {
            val failure = com.theveloper.pixelplay.data.ai.provider.AiProviderSupport.wrapThrowable(
                provider.displayName, e, requestedModel
            )

            val recoveredModel = recoverModelIfNeeded(
                provider, apiKey, requestedModel, client, failure
            ) ?: throw failure

            val response = callWithModel(recoveredModel)
            GenerationResult(response, recoveredModel)
        }
    }

    private suspend fun recoverModelIfNeeded(
        provider: AiProvider,
        apiKey: String,
        requestedModel: String,
        client: com.theveloper.pixelplay.data.ai.provider.AiClient,
        failure: com.theveloper.pixelplay.data.ai.provider.AiProviderException
    ): String? {
        if (!failure.isModelUnavailable()) return null

        val availableModels = runCatching { client.getAvailableModels(apiKey) }.getOrDefault(emptyList())
        val recoveredModel = com.theveloper.pixelplay.data.ai.provider.AiProviderSupport.selectRecoveryModel(
            currentModel = requestedModel,
            defaultModel = client.getDefaultModel(),
            availableModels = availableModels
        ) ?: return null

        setModel(provider, recoveredModel)
        return recoveredModel
    }

    suspend fun generateContent(
        prompt: String,
        type: AiSystemPromptType = AiSystemPromptType.GENERAL,
        temperature: Float = 0.7f,
        context: String = ""
    ): String {
        val params = getGenerationParams()
        val effectiveTemperature = if (params.temperature == 0.7f) {
            if (temperature == 0.7f) {
                when (type) {
                    AiSystemPromptType.METADATA -> 0.1f
                    AiSystemPromptType.MOOD_ANALYSIS -> 0.2f
                    AiSystemPromptType.TAGGING -> 0.4f
                    AiSystemPromptType.PLAYLIST, AiSystemPromptType.DAILY_MIX -> 0.6f
                    AiSystemPromptType.PERSONA -> 0.85f
                    AiSystemPromptType.GENERAL -> 0.7f
                }
            } else temperature
        } else params.temperature

        val userProviderStr = preferencesRepo.aiProvider.first()
        val userProvider = AiProvider.fromString(userProviderStr)

        val basePersona = getBasePersona(userProvider)
        val combinedSystemPrompt = promptEngine.buildPrompt(basePersona, type, context)

        val hash = (userProvider.name + combinedSystemPrompt + prompt).sha256()

        cacheDao.get().getCache(hash)?.let { cached ->
            val age = System.currentTimeMillis() - cached.timestamp
            if (age < CACHE_TTL_MS) {
                return cached.responseJson
            }
        }

        val providersToTry = com.theveloper.pixelplay.data.ai.provider.AiProviderSupport.buildProviderChain(userProvider)
        val failedProviders = mutableListOf<String>()
        val now = System.currentTimeMillis()

        for (provider in providersToTry) {
            val cooldownExpiry = providerCooldowns[provider] ?: 0L
            if (now < cooldownExpiry) {
                failedProviders.add("${provider.name}: on cooldown (${((cooldownExpiry - now) / 1000)}s remaining)")
                continue
            }

            try {
                val apiKey = if (provider.requiresApiKey) {
                    val key = getApiKey(provider)
                    if (key.isBlank()) {
                        failedProviders.add("${provider.name}: no API key configured")
                        continue
                    }
                    key
                } else if (provider == AiProvider.ANDROID_AICORE) {
                    val aiCoreInfo = androidAiCoreEngine.get().checkDeviceSupportAndModelInfo()
                    if (aiCoreInfo.availability != AiCoreAvailabilityStatus.AVAILABLE) {
                        if (provider == userProvider) {
                            failedProviders.add("${provider.displayName}: ${aiCoreInfo.statusMessageVi}")
                        }
                        continue
                    }
                    "android_aicore"
                } else {
                    val offlinePath = preferencesRepo.activeOfflineModelPath.first()
                    val hardwarePassed = preferencesRepo.offlineHardwarePassed.first()
                    if (offlinePath.isBlank() || !hardwarePassed || !java.io.File(offlinePath).exists()) {
                        if (provider == userProvider) {
                            failedProviders.add(
                                "${provider.displayName}: GGUF model is not activated or failed hardware check"
                            )
                        }
                        continue
                    }
                    "offline_local"
                }

                val providerPersona = getBasePersona(provider)
                val finalSystemPrompt = promptEngine.buildPrompt(providerPersona, type, context)

                val result = generateWithRecovery(
                    provider = provider,
                    apiKey = apiKey,
                    systemPrompt = finalSystemPrompt,
                    prompt = prompt,
                    temperature = effectiveTemperature,
                    topP = params.topP,
                    topK = params.topK,
                    maxTokens = params.maxTokens,
                    presencePenalty = params.presencePenalty,
                    frequencyPenalty = params.frequencyPenalty,
                )

                if (result.response.isBlank()) {
                    failedProviders.add("${provider.name}: returned empty response")
                    continue
                }

                val isThinkingModel = finalSystemPrompt.contains("think", true) || provider.name.contains("reasoning", true)
                val estimatedPromptTokens = (finalSystemPrompt.length + prompt.length) / 4
                val estimatedOutputTokens = result.response.length / 4
                val estimatedThoughtTokens = if (isThinkingModel) (estimatedOutputTokens * 1.5).toInt() else 0

                appScope.launch {
                    runCatching {
                        usageDao.get().insertUsage(
                            AiUsageEntity(
                                timestamp = now,
                                provider = provider.displayName,
                                model = result.modelUsed,
                                promptType = type.name,
                                promptTokens = estimatedPromptTokens,
                                outputTokens = estimatedOutputTokens,
                                thoughtTokens = estimatedThoughtTokens
                            )
                        )
                    }.onFailure { error ->
                        Timber.tag("AiHandler").e(error, "Failed to persist AI usage")
                    }
                }

                cacheDao.get().insert(AiCacheEntity(promptHash = hash, responseJson = result.response, timestamp = System.currentTimeMillis()))
                return result.response
            } catch (e: Exception) {
                // AI Optimization: Robust failover logic—if one provider fails, we log and try the next in the chain
                val failure = com.theveloper.pixelplay.data.ai.provider.AiProviderSupport.wrapThrowable(provider.displayName, e)
                Timber.tag("AiHandler").w(e, "Provider ${provider.name} failed: ${failure.message}")
                failedProviders.add("${provider.name}: ${failure.message ?: "Unknown error"}")
                // Trigger cooldown only on provider-level outages and account problems.
                if (failure.shouldCooldown()) {
                    providerCooldowns[provider] = now + COOLDOWN_DURATION_MS
                }
            }
        }
        
        // AI Integration: Bubble up a detailed, user-friendly error if all providers fail
        val errorMessage = when {
            failedProviders.all { it.contains("no API key") } ->
                "No API key configured. Go to Settings → AI Integration to set up your API key."
            
            failedProviders.all { it.contains("cooldown") } ->
                "All AI providers are on cooldown after recent errors. Wait a few minutes and try again."
            
            failedProviders.size == 1 ->
                "AI generation failed: ${failedProviders.first()}"
            
            else ->
                "AI generation failed after trying ${failedProviders.size} providers:\n${failedProviders.joinToString("\n• ", prefix = "• ")}"
        }
        
        Timber.tag("AiHandler").e("All providers failed. Details: %s", failedProviders.joinToString(" | "))
        throw Exception(errorMessage)
    }
}
