package com.theveloper.pixelplay.data.ai.offline

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

data class DryRunBenchmarkMetrics(
    val tokensPerSecond: Float,
    val ramBeforeAvailableBytes: Long,
    val ramAfterAvailableBytes: Long,
    val ramDeltaBytes: Long,
    val triggeredCriticalTrim: Boolean,
    val ggufVersion: Int,
    val tensorCount: Long,
    val passed: Boolean,
    val isSlowWarning: Boolean,
    val summaryMessage: String
) {
    val ramDeltaMb: Int
        get() = (ramDeltaBytes / OfflineModelCatalog.MB_BYTES).toInt()
}

sealed class BenchmarkStepState {
    object Idle : BenchmarkStepState()
    data class RunningStep(
        val stepIndex: Int,
        val totalSteps: Int,
        val progressFraction: Float,
        val statusText: String
    ) : BenchmarkStepState()

    data class RequireUserRiskConfirmation(
        val warningResult: StaticHardwareEvalResult.Warning
    ) : BenchmarkStepState()

    data class Completed(
        val staticSnapshot: DeviceHardwareSnapshot,
        val metrics: DryRunBenchmarkMetrics
    ) : BenchmarkStepState()

    data class BlockedOrFailed(
        val reason: String,
        val suggestion: String,
        val metrics: DryRunBenchmarkMetrics? = null
    ) : BenchmarkStepState()
}

@Singleton
class ModelBenchmarkRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val hardwareInspector: DeviceHardwareInspector,
    private val llamaEngine: LlamaEngine
) {

    /**
     * Executes the full Hardware Gatekeeper + Dry-Run Benchmark pipeline:
     * 1. Static Hardware & ABI & Storage evaluation.
     * 2. GGUF binary header verification.
     * 3. Unloads any active model in LlamaEngine to ensure clean RAM baseline.
     * 4. Loads target GGUF model with short context (512 tokens).
     * 5. Generates 16 tokens from sample prompt "Hello" while monitoring RAM delta and TRIM_MEMORY_RUNNING_CRITICAL.
     * 6. Evaluates speed (> 3 tokens/s optimal, < 1 token/s blocked) and unloads test context.
     */
    fun runHardwareCheckAndBenchmark(
        model: OfflineModelInfo,
        userAcceptedWarningRisk: Boolean = false,
        threadsCount: Int = 4,
        useGpu: Boolean = false
    ): Flow<BenchmarkStepState> = flow {
        emit(
            BenchmarkStepState.RunningStep(
                stepIndex = 1,
                totalSteps = 4,
                progressFraction = 0.15f,
                statusText = "Step 1/4: Checking 64-bit CPU architecture, RAM, and free storage..."
            )
        )

        val staticResult = hardwareInspector.evaluateForModel(
            model = model,
            requireDownloadStorage = false
        )

        val snapshot = when (staticResult) {
            is StaticHardwareEvalResult.Blocked -> {
                emit(
                    BenchmarkStepState.BlockedOrFailed(
                        reason = staticResult.reason,
                        suggestion = if (staticResult.isStorageError) {
                            "Please free up storage space and try again."
                        } else {
                            "Device does not meet minimum hardware requirements for local LLM inference."
                        }
                    )
                )
                return@flow
            }
            is StaticHardwareEvalResult.Warning -> {
                if (!userAcceptedWarningRisk) {
                    emit(BenchmarkStepState.RequireUserRiskConfirmation(staticResult))
                    return@flow
                }
                staticResult.snapshot
            }
            is StaticHardwareEvalResult.Passed -> staticResult.snapshot
        }

        val modelPath = model.localFilePath
        if (modelPath.isNullOrBlank() || !File(modelPath).exists()) {
            emit(
                BenchmarkStepState.BlockedOrFailed(
                    reason = "GGUF model file not found on device storage.",
                    suggestion = "Please download a model or select a valid .gguf file before running the check."
                )
            )
            return@flow
        }

        val modelFile = File(modelPath)

        emit(
            BenchmarkStepState.RunningStep(
                stepIndex = 2,
                totalSteps = 4,
                progressFraction = 0.35f,
                statusText = "Step 2/4: Verifying GGUF binary file structure (${modelFile.name})..."
            )
        )

        val ggufHeader = LlamaContext.inspectGgufFile(modelFile)
        if (!ggufHeader.isValid) {
            emit(
                BenchmarkStepState.BlockedOrFailed(
                    reason = ggufHeader.errorReason ?: "Corrupted or invalid .gguf file format.",
                    suggestion = "Please re-download the model or choose a valid GGUF v2/v3 file."
                )
            )
            return@flow
        }

        // Unload any currently loaded model before dry-run to get accurate RAM measurement
        llamaEngine.unload()
        System.gc()

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memBefore = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }

        val criticalTrimTriggered = java.util.concurrent.atomic.AtomicBoolean(false)
        val trimCallback = object : ComponentCallbacks2 {
            @Suppress("DEPRECATION")
            override fun onTrimMemory(level: Int) {
                if (level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL || memBefore.lowMemory) {
                    criticalTrimTriggered.set(true)
                }
            }

            override fun onConfigurationChanged(newConfig: Configuration) = Unit

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() {
                criticalTrimTriggered.set(true)
            }
        }

        context.registerComponentCallbacks(trimCallback)
        val dryRunContext = LlamaContext()

        try {
            emit(
                BenchmarkStepState.RunningStep(
                    stepIndex = 3,
                    totalSteps = 4,
                    progressFraction = 0.60f,
                    statusText = "Step 3/4: Loading model with short context (512 tokens)..."
                )
            )

            dryRunContext.loadModel(
                modelPath = modelFile.absolutePath,
                params = LlamaParams(
                    contextSize = 512,
                    batchSize = 256,
                    threadsCount = threadsCount.coerceIn(1, 8),
                    useGpu = useGpu,
                    useMmap = true,
                    useMlock = false
                )
            )

            emit(
                BenchmarkStepState.RunningStep(
                    stepIndex = 4,
                    totalSteps = 4,
                    progressFraction = 0.85f,
                    statusText = "Step 4/4: Running dry-run benchmark (16 tokens) & measuring speed..."
                )
            )

            val tokensPerSecond = dryRunContext.benchmark(testTokens = 16)
            val memAfter = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
            val rawRamDelta = max(0L, memBefore.availMem - memAfter.availMem)
            val estimatedRamDelta = if (rawRamDelta > 32L * OfflineModelCatalog.MB_BYTES) {
                rawRamDelta
            } else {
                // If mmap page cache didn't decrease availMem directly, report actual mapped footprint estimate
                (modelFile.length() * 6L / 10L).coerceAtLeast(128L * OfflineModelCatalog.MB_BYTES)
            }

            val isCriticalOomRisk = criticalTrimTriggered.get() || memAfter.lowMemory
            val isTooSlow = tokensPerSecond < 1.0f
            val isSlowWarning = tokensPerSecond in 1.0f..2.99f
            val passed = !isCriticalOomRisk && !isTooSlow

            val summaryMsg = when {
                isCriticalOomRisk ->
                    "System reported critical low memory (TRIM_MEMORY_RUNNING_CRITICAL). Not safe to run alongside music playback."
                isTooSlow ->
                    "Inference speed is too slow (${String.format("%.1f", tokensPerSecond)} tokens/s < 1.0 token/s). Please choose a lighter model (such as Llama 3.2 1B)."
                isSlowWarning ->
                    "Hardware check passed (${String.format("%.1f", tokensPerSecond)} tokens/s — slightly slow but stable with no RAM overflow)."
                else ->
                    "Hardware check passed! Speed: ${String.format("%.1f", tokensPerSecond)} tokens/s, stable RAM usage."
            }

            val metrics = DryRunBenchmarkMetrics(
                tokensPerSecond = tokensPerSecond,
                ramBeforeAvailableBytes = memBefore.availMem,
                ramAfterAvailableBytes = memAfter.availMem,
                ramDeltaBytes = estimatedRamDelta,
                triggeredCriticalTrim = isCriticalOomRisk,
                ggufVersion = ggufHeader.version,
                tensorCount = ggufHeader.tensorCount,
                passed = passed,
                isSlowWarning = isSlowWarning,
                summaryMessage = summaryMsg
            )

            if (passed) {
                emit(BenchmarkStepState.Completed(staticSnapshot = snapshot, metrics = metrics))
            } else {
                emit(
                    BenchmarkStepState.BlockedOrFailed(
                        reason = summaryMsg,
                        suggestion = "Consider switching to a lighter model (Llama 3.2 1B or Qwen 2.5 1.5B) and closing background apps.",
                        metrics = metrics
                    )
                )
            }
        } catch (oom: OutOfMemoryError) {
            Timber.tag("ModelBenchmarkRunner").e(oom, "OOM during dry-run benchmark")
            emit(
                BenchmarkStepState.BlockedOrFailed(
                    reason = "Out of memory (OutOfMemoryError) while loading ${model.displayName}.",
                    suggestion = "Not enough free RAM for this model. Please switch to a lighter model."
                )
            )
        } catch (e: Throwable) {
            Timber.tag("ModelBenchmarkRunner").e(e, "Dry-run benchmark failed")
            emit(
                BenchmarkStepState.BlockedOrFailed(
                    reason = "Failed to test model: ${e.message ?: "Unknown error"}",
                    suggestion = "Verify the .gguf file or select a recommended model from the catalog."
                )
            )
        } finally {
            runCatching { context.unregisterComponentCallbacks(trimCallback) }
            runCatching { dryRunContext.unloadModel() }
        }
    }.flowOn(Dispatchers.IO)
}
