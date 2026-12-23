package com.theveloper.pixelplay.presentation.screens

import androidx.lifecycle.compose.dropUnlessResumed
import com.theveloper.pixelplay.presentation.navigation.popBackStackSafely
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.ai.offline.AiCoreAvailabilityStatus
import com.theveloper.pixelplay.data.ai.offline.AiCoreModelInfo
import com.theveloper.pixelplay.data.ai.offline.CustomImportState
import com.theveloper.pixelplay.data.ai.offline.DeviceHardwareSnapshot
import com.theveloper.pixelplay.data.ai.offline.ModelDownloadState
import com.theveloper.pixelplay.data.ai.offline.OfflineModelCatalog
import com.theveloper.pixelplay.data.ai.offline.OfflineModelInfo
import com.theveloper.pixelplay.data.ai.offline.StaticHardwareEvalResult
import com.theveloper.pixelplay.data.ai.provider.AiProvider
import com.theveloper.pixelplay.presentation.components.CollapsibleCommonTopBar
import com.theveloper.pixelplay.presentation.components.HardwareCheckDialog
import com.theveloper.pixelplay.presentation.components.LocalInsideFloatingPane
import com.theveloper.pixelplay.presentation.components.MiniPlayerHeight
import com.theveloper.pixelplay.presentation.viewmodel.OfflineModelHubViewModel
import com.theveloper.pixelplay.ui.theme.ShapeCache
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OfflineModelHubScreen(
    navController: NavController,
    viewModel: OfflineModelHubViewModel = hiltViewModel(),
    embeddedInPane: Boolean = false
) {
    val hardwareSnapshot by viewModel.hardwareSnapshot.collectAsStateWithLifecycle()
    val aiCoreModelInfo by viewModel.aiCoreModelInfo.collectAsStateWithLifecycle()
    val isCheckingAiCore by viewModel.isCheckingAiCore.collectAsStateWithLifecycle()
    val aiCoreActionError by viewModel.aiCoreActionError.collectAsStateWithLifecycle()
    val currentAiProvider by viewModel.currentAiProvider.collectAsStateWithLifecycle()
    val recommendedModels by viewModel.recommendedModels.collectAsStateWithLifecycle()
    val customModels by viewModel.customModels.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val customImportState by viewModel.customImportState.collectAsStateWithLifecycle()
    val activeModelId by viewModel.activeOfflineModelId.collectAsStateWithLifecycle()
    val activeModelName by viewModel.activeOfflineModelName.collectAsStateWithLifecycle()
    val hardwarePassed by viewModel.offlineHardwarePassed.collectAsStateWithLifecycle()
    val lastBenchmarkSpeed by viewModel.offlineLastBenchmarkSpeed.collectAsStateWithLifecycle()
    val threadsCount by viewModel.offlineThreadsCount.collectAsStateWithLifecycle()
    val useGpu by viewModel.offlineUseGpu.collectAsStateWithLifecycle()
    val isModelLoadedInRam by viewModel.isModelLoadedInRam.collectAsStateWithLifecycle()
    val selectedModelForCheck by viewModel.selectedModelForCheck.collectAsStateWithLifecycle()
    val benchmarkState by viewModel.benchmarkState.collectAsStateWithLifecycle()

    val ggufFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomGguf(uri)
        }
    }

    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    val insideFloatingPane = LocalInsideFloatingPane.current
    val statusBarHeight = if (embeddedInPane || insideFloatingPane) {
        0.dp
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    }
    val minTopBarHeight = 64.dp + statusBarHeight
    val maxTopBarHeight = 180.dp
    val minTopBarHeightPx = with(density) { minTopBarHeight.toPx() }
    val maxTopBarHeightPx = with(density) { maxTopBarHeight.toPx() }

    val topBarHeight = remember(maxTopBarHeightPx) { Animatable(maxTopBarHeightPx) }
    val collapseFractionState = remember(topBarHeight, minTopBarHeightPx, maxTopBarHeightPx) {
        derivedStateOf {
            1f - ((topBarHeight.value - minTopBarHeightPx) / (maxTopBarHeightPx - minTopBarHeightPx)).coerceIn(0f, 1f)
        }
    }

    val nestedScrollConnection = remember(topBarHeight, minTopBarHeightPx, maxTopBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val isScrollingDown = delta < 0
                if (!isScrollingDown && (lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 0)) {
                    return Offset.Zero
                }
                val previousHeight = topBarHeight.value
                val newHeight = (previousHeight + delta).coerceIn(minTopBarHeightPx, maxTopBarHeightPx)
                val consumed = newHeight - previousHeight
                if (consumed.roundToInt() != 0) {
                    coroutineScope.launch { topBarHeight.snapTo(newHeight) }
                }
                val canConsumeScroll = !(isScrollingDown && newHeight == minTopBarHeightPx)
                return if (canConsumeScroll) Offset(0f, consumed) else Offset.Zero
            }
        }
    }

    LaunchedEffect(lazyListState.isScrollInProgress, topBarHeight, minTopBarHeightPx, maxTopBarHeightPx) {
        if (!lazyListState.isScrollInProgress) {
            val shouldExpand = topBarHeight.value > (minTopBarHeightPx + maxTopBarHeightPx) / 2
            val canExpand = lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset == 0
            val targetValue = if (shouldExpand && canExpand) maxTopBarHeightPx else minTopBarHeightPx
            if (topBarHeight.value != targetValue) {
                coroutineScope.launch { topBarHeight.animateTo(targetValue, spring(stiffness = Spring.StiffnessMedium)) }
            }
        }
    }

    selectedModelForCheck?.let { modelToCheck ->
        HardwareCheckDialog(
            model = modelToCheck,
            benchmarkState = benchmarkState,
            onConfirmRiskAndRun = { viewModel.confirmRiskAndRunDryRun() },
            onActivateModel = { model, speed -> viewModel.activateVerifiedModel(model, speed) },
            onRetry = { viewModel.openHardwareCheckDialog(modelToCheck) },
            onDismiss = { viewModel.dismissHardwareDialog() }
        )
    }

    Box(
        modifier = if (embeddedInPane) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .nestedScroll(nestedScrollConnection)
                .fillMaxSize()
        }
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                top = if (embeddedInPane) 8.dp else minTopBarHeight + 8.dp,
                start = 16.dp,
                end = 16.dp,
                bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .offset {
                    IntOffset(
                        0,
                        if (embeddedInPane) 0 else (topBarHeight.value - minTopBarHeightPx).roundToInt()
                    )
                }
        ) {
            // 0. [ANDROID AICORE - GEMINI NANO NPU]
            item(key = "android_aicore_card") {
                AndroidAiCoreStatusCard(
                    info = aiCoreModelInfo,
                    isChecking = isCheckingAiCore,
                    actionError = aiCoreActionError,
                    isActiveProvider = currentAiProvider == AiProvider.ANDROID_AICORE.name,
                    onCheckSupport = { viewModel.checkAiCoreSupport() },
                    onWarmupAndInspect = { viewModel.warmupAndInspectAiCore() },
                    onDownloadSystemModel = { viewModel.downloadAiCoreModel() },
                    onActivateAiCore = { viewModel.activateAndroidAiCore() }
                )
            }

            // 1. [THIẾT BỊ CỦA BẠN]
            item(key = "device_hardware_card") {
                DeviceHardwareSummaryCard(
                    snapshot = hardwareSnapshot,
                    activeModelName = activeModelName,
                    hardwarePassed = hardwarePassed,
                    lastBenchmarkSpeed = lastBenchmarkSpeed,
                    isModelLoadedInRam = isModelLoadedInRam,
                    onRefresh = { viewModel.refreshAll() },
                    onUnloadRam = { viewModel.unloadModelFromRamNow() }
                )
            }

            // 2. [RECOMMENDED MODELS]
            item(key = "recommended_header") {
                SectionHeaderTitle(
                    title = stringResource(R.string.offline_hub_recommended_title),
                    subtitle = stringResource(R.string.offline_hub_recommended_subtitle)
                )
            }

            items(recommendedModels, key = { it.id }) { model ->
                val isCurrentActive = activeModelId == model.id && hardwarePassed
                val staticEval = remember(model, hardwareSnapshot) {
                    viewModel.evaluateStaticModelStatus(model)
                }
                OfflineModelItemCard(
                    model = model,
                    downloadState = downloadStates[model.id] ?: ModelDownloadState.Idle,
                    staticEval = staticEval,
                    isActiveModel = isCurrentActive,
                    onStartOrResumeDownload = { viewModel.startOrResumeDownload(model) },
                    onPauseDownload = { viewModel.pauseDownload(model.id) },
                    onCheckAndActivate = { viewModel.openHardwareCheckDialog(model) },
                    onDeleteModel = { viewModel.deleteModel(model) }
                )
            }

            // 3. [CUSTOM GGUF PICKER]
            item(key = "custom_header") {
                SectionHeaderTitle(
                    title = stringResource(R.string.offline_hub_custom_title),
                    subtitle = stringResource(R.string.offline_hub_custom_subtitle)
                )
            }

            item(key = "custom_picker_card") {
                CustomModelPickerCard(
                    importState = customImportState,
                    onPickFile = {
                        viewModel.clearImportState()
                        ggufFilePickerLauncher.launch(arrayOf("*/*"))
                    },
                    onDismissError = { viewModel.clearImportState() }
                )
            }

            if (customModels.isNotEmpty()) {
                items(customModels, key = { it.id }) { customModel ->
                    val isCurrentActive = activeModelId == customModel.id && hardwarePassed
                    val staticEval = remember(customModel, hardwareSnapshot) {
                        viewModel.evaluateStaticModelStatus(customModel)
                    }
                    OfflineModelItemCard(
                        model = customModel,
                        downloadState = ModelDownloadState.Completed(
                            modelId = customModel.id,
                            filePath = customModel.localFilePath.orEmpty()
                        ),
                        staticEval = staticEval,
                        isActiveModel = isCurrentActive,
                        onStartOrResumeDownload = {},
                        onPauseDownload = {},
                        onCheckAndActivate = { viewModel.openHardwareCheckDialog(customModel) },
                        onDeleteModel = { viewModel.deleteModel(customModel) }
                    )
                }
            }

            // 4. [CẤU HÌNH RUNTIME OFFLINE]
            item(key = "runtime_config_card") {
                OfflineRuntimeConfigCard(
                    threadsCount = threadsCount,
                    useGpu = useGpu,
                    onThreadsChange = { viewModel.setThreadsCount(it) },
                    onUseGpuChange = { viewModel.setUseGpu(it) }
                )
            }
        }

        if (!embeddedInPane) {
            CollapsibleCommonTopBar(
                title = stringResource(R.string.offline_hub_screen_title),
                collapseFractionProvider = { collapseFractionState.value },
                headerHeightPxProvider = { topBarHeight.value },
                onBackClick = dropUnlessResumed { navController.popBackStackSafely() },
                expandedTitleStartPadding = 20.dp,
                collapsedTitleStartPadding = 68.dp,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AndroidAiCoreStatusCard(
    info: AiCoreModelInfo,
    isChecking: Boolean,
    actionError: String?,
    isActiveProvider: Boolean,
    onCheckSupport: () -> Unit,
    onWarmupAndInspect: () -> Unit,
    onDownloadSystemModel: () -> Unit,
    onActivateAiCore: () -> Unit
) {
    val containerColor = when (info.availability) {
        AiCoreAvailabilityStatus.AVAILABLE -> if (isActiveProvider) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
        AiCoreAvailabilityStatus.DOWNLOADABLE,
        AiCoreAvailabilityStatus.DOWNLOADING -> MaterialTheme.colorScheme.secondaryContainer
        AiCoreAvailabilityStatus.CHECKING -> MaterialTheme.colorScheme.surfaceContainerHigh
        AiCoreAvailabilityStatus.UNAVAILABLE,
        AiCoreAvailabilityStatus.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when (info.availability) {
        AiCoreAvailabilityStatus.AVAILABLE -> if (isActiveProvider) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        }
        AiCoreAvailabilityStatus.DOWNLOADABLE,
        AiCoreAvailabilityStatus.DOWNLOADING -> MaterialTheme.colorScheme.onSecondaryContainer
        AiCoreAvailabilityStatus.CHECKING -> MaterialTheme.colorScheme.onSurface
        AiCoreAvailabilityStatus.UNAVAILABLE,
        AiCoreAvailabilityStatus.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }
    val badgeLabel = when (info.availability) {
        AiCoreAvailabilityStatus.AVAILABLE -> if (isActiveProvider) {
            stringResource(R.string.offline_hub_aicore_badge_active)
        } else {
            stringResource(R.string.offline_hub_aicore_badge_ready)
        }
        AiCoreAvailabilityStatus.DOWNLOADABLE -> stringResource(R.string.offline_hub_aicore_badge_downloadable)
        AiCoreAvailabilityStatus.DOWNLOADING -> stringResource(R.string.offline_hub_aicore_badge_downloading)
        AiCoreAvailabilityStatus.CHECKING -> stringResource(R.string.offline_hub_aicore_badge_checking)
        AiCoreAvailabilityStatus.UNAVAILABLE -> stringResource(R.string.offline_hub_aicore_badge_unavailable)
        AiCoreAvailabilityStatus.ERROR -> stringResource(R.string.offline_hub_aicore_badge_error)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeCache.smooth28,
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = contentColor
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.offline_hub_aicore_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                    }
                }
                if (isChecking) {
                    LoadingIndicator(
                        modifier = Modifier.size(28.dp),
                        color = contentColor
                    )
                } else {
                    IconButton(onClick = onCheckSupport, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.offline_hub_aicore_cd_recheck),
                            tint = contentColor
                        )
                    }
                }
            }

            Text(
                text = info.statusMessageVi,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )

            if (!actionError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = actionError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (info.availability == AiCoreAvailabilityStatus.DOWNLOADING) {
                if (info.downloadTotalBytes > 0L) {
                    val fraction = (info.downloadBytesTransferred.toFloat() / info.downloadTotalBytes.toFloat())
                        .coerceIn(0f, 1f)
                    LinearWavyProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            // Running AICore Model Info Panel
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                shape = ShapeCache.smooth18,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.offline_hub_aicore_info_header),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    AiCoreInfoRow(
                        label = stringResource(R.string.offline_hub_aicore_label_base_model),
                        value = info.baseModelName.ifBlank {
                            if (info.isSupportedOnDevice) {
                                stringResource(R.string.offline_hub_aicore_base_unread)
                            } else {
                                stringResource(R.string.offline_hub_aicore_base_unavailable)
                            }
                        }
                    )
                    AiCoreInfoRow(
                        label = stringResource(R.string.offline_hub_aicore_label_system_service),
                        value = if (info.isSystemServiceInstalled) {
                            stringResource(R.string.offline_hub_aicore_service_installed_fmt, info.aicorePackageVersion)
                        } else {
                            stringResource(R.string.offline_hub_aicore_service_not_installed)
                        }
                    )
                    AiCoreInfoRow(
                        label = stringResource(R.string.offline_hub_aicore_label_npu_status),
                        value = when {
                            info.isWarmedUpInNpu -> stringResource(R.string.offline_hub_aicore_npu_warmed)
                            info.availability == AiCoreAvailabilityStatus.AVAILABLE -> stringResource(R.string.offline_hub_aicore_npu_ready)
                            else -> stringResource(R.string.offline_hub_aicore_npu_unavailable)
                        }
                    )
                    if (info.tokenLimit > 0) {
                        AiCoreInfoRow(
                            label = stringResource(R.string.offline_hub_aicore_label_context_prompt),
                            value = stringResource(
                                R.string.offline_hub_aicore_context_value_fmt,
                                info.tokenLimit,
                                if (info.supportsSystemPrompt) {
                                    stringResource(R.string.offline_hub_aicore_sys_prompt_supported)
                                } else {
                                    stringResource(R.string.offline_hub_aicore_sys_prompt_concat)
                                }
                            )
                        )
                    }
                    if (info.supportedFeatures.isNotEmpty()) {
                        AiCoreInfoRow(
                            label = stringResource(R.string.offline_hub_aicore_label_features),
                            value = info.supportedFeatures.joinToString(", ")
                        )
                    }
                    if (info.lastInferenceDurationMs > 0L) {
                        AiCoreInfoRow(
                            label = stringResource(R.string.offline_hub_aicore_label_last_run),
                            value = stringResource(R.string.offline_hub_aicore_last_run_ms_fmt, info.lastInferenceDurationMs)
                        )
                    }
                    AiCoreInfoRow(
                        label = stringResource(R.string.offline_hub_aicore_label_device_soc),
                        value = "${info.deviceModel} • ${info.socHardware} • ${info.androidVersion}"
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCheckSupport,
                    enabled = !isChecking,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.offline_hub_aicore_action_check_npu))
                }

                when (info.availability) {
                    AiCoreAvailabilityStatus.AVAILABLE -> {
                        FilledTonalButton(
                            onClick = onWarmupAndInspect,
                            enabled = !isChecking,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.offline_hub_aicore_action_warmup))
                        }
                    }
                    AiCoreAvailabilityStatus.DOWNLOADABLE -> {
                        Button(
                            onClick = onDownloadSystemModel,
                            enabled = !isChecking,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.offline_hub_aicore_action_download))
                        }
                    }
                    else -> Unit
                }
            }

            if (info.availability == AiCoreAvailabilityStatus.AVAILABLE) {
                Button(
                    onClick = onActivateAiCore,
                    enabled = !isActiveProvider && !isChecking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isActiveProvider) {
                            stringResource(R.string.offline_hub_aicore_active_btn)
                        } else {
                            stringResource(R.string.offline_hub_aicore_switch_btn)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AiCoreInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun SectionHeaderTitle(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeviceHardwareSummaryCard(
    snapshot: DeviceHardwareSnapshot?,
    activeModelName: String,
    hardwarePassed: Boolean,
    lastBenchmarkSpeed: Float,
    isModelLoadedInRam: Boolean,
    onRefresh: () -> Unit,
    onUnloadRam: () -> Unit
) {
    val isCapable = snapshot?.isGenerallyCapable ?: true
    val containerColor = if (isCapable) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (isCapable) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeCache.smooth28,
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = contentColor
                    )
                    Text(
                        text = stringResource(R.string.offline_hub_device_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.offline_hub_device_cd_refresh),
                        tint = contentColor
                    )
                }
            }

            if (snapshot != null) {
                val totalRamStr = String.format(Locale.US, "%.1f GB", snapshot.totalRamGb)
                val availRamStr = String.format(Locale.US, "%.1f GB", snapshot.availableRamGb)
                val archStr = if (snapshot.is64Bit) "64-bit (${snapshot.primaryAbi})" else "32-bit (${snapshot.primaryAbi})"
                val freeRomStr = String.format(Locale.US, "%.1f GB", snapshot.freeStorageGb)
                val statusLabel = if (snapshot.isGenerallyCapable) {
                    stringResource(R.string.offline_hub_device_capable)
                } else {
                    stringResource(R.string.offline_hub_device_not_capable)
                }

                Text(
                    text = stringResource(
                        R.string.offline_hub_device_ram_cpu_fmt,
                        totalRamStr,
                        availRamStr,
                        snapshot.cpuCores,
                        archStr
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor
                )
                Text(
                    text = stringResource(
                        R.string.offline_hub_device_storage_soc_fmt,
                        freeRomStr,
                        statusLabel,
                        snapshot.socHardware
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.9f)
                )
            } else {
                Text(
                    text = stringResource(R.string.offline_hub_device_reading_specs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor
                )
            }

            if (activeModelName.isNotBlank() && hardwarePassed) {
                HorizontalDivider(color = contentColor.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.offline_hub_device_active_model_fmt, activeModelName),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                        val speedHint = if (lastBenchmarkSpeed > 0f) {
                            stringResource(R.string.offline_hub_device_speed_suffix_fmt, lastBenchmarkSpeed)
                        } else ""
                        val ramStateText = if (isModelLoadedInRam) {
                            stringResource(R.string.offline_hub_device_ram_loaded)
                        } else {
                            stringResource(R.string.offline_hub_device_ram_unloaded)
                        }
                        Text(
                            text = "$ramStateText$speedHint",
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                    }
                    if (isModelLoadedInRam) {
                        OutlinedButton(onClick = onUnloadRam) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.offline_hub_device_unload_ram))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineModelItemCard(
    model: OfflineModelInfo,
    downloadState: ModelDownloadState,
    staticEval: StaticHardwareEvalResult,
    isActiveModel: Boolean,
    onStartOrResumeDownload: () -> Unit,
    onPauseDownload: () -> Unit,
    onCheckAndActivate: () -> Unit,
    onDeleteModel: () -> Unit
) {
    val isDownloaded = model.isDownloaded || downloadState is ModelDownloadState.Completed
    val sizeStr = if (model.sizeBytes >= OfflineModelCatalog.GB_BYTES) {
        String.format(Locale.US, "%.2f GB", model.sizeBytes.toFloat() / OfflineModelCatalog.GB_BYTES)
    } else {
        "${model.sizeBytes / OfflineModelCatalog.MB_BYTES} MB"
    }
    val runtimeRamStr = String.format(Locale.US, "~%.1f GB", model.estimatedRuntimeRamGb)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeCache.smooth24,
        color = if (isActiveModel) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isActiveModel) {
                            Icons.Rounded.RadioButtonChecked
                        } else {
                            Icons.Rounded.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        tint = if (isActiveModel) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Column {
                        Text(
                            text = model.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = model.tier.labelVi,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Right status badge
                ModelStatusBadge(
                    isDownloaded = isDownloaded,
                    isActiveModel = isActiveModel,
                    staticEval = staticEval
                )
            }

            Text(
                text = model.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = stringResource(
                    R.string.offline_hub_model_specs_fmt,
                    sizeStr,
                    runtimeRamStr,
                    String.format(Locale.US, "%.1f", model.minRamGb)
                ),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )

            // Hardware status line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when {
                    isActiveModel -> {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.offline_hub_model_hw_verified),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    staticEval is StaticHardwareEvalResult.Blocked -> {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = staticEval.reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    staticEval is StaticHardwareEvalResult.Warning -> {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = stringResource(
                                R.string.offline_hub_model_hw_warning_fmt,
                                String.format(Locale.US, "%.0f", model.recommendedRamGb)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = stringResource(R.string.offline_hub_model_hw_compatible_fmt, model.minChipsetHint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Download progress UI if currently downloading or paused or failed
            when (downloadState) {
                is ModelDownloadState.Downloading -> {
                    val speedMb = String.format(
                        Locale.US,
                        "%.1f MB/s",
                        downloadState.speedBytesPerSec.toFloat() / OfflineModelCatalog.MB_BYTES
                    )
                    val dlMb = downloadState.downloadedBytes / OfflineModelCatalog.MB_BYTES
                    val totMb = downloadState.totalBytes / OfflineModelCatalog.MB_BYTES

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.offline_hub_downloading_fmt,
                                    downloadState.progressPercent,
                                    dlMb,
                                    totMb
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = speedMb,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onPauseDownload,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.offline_hub_action_pause))
                            }
                            OutlinedButton(
                                onClick = onDeleteModel,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.offline_hub_action_cancel_download))
                            }
                        }
                    }
                }

                is ModelDownloadState.Paused -> {
                    val dlMb = downloadState.downloadedBytes / OfflineModelCatalog.MB_BYTES
                    val totMb = downloadState.totalBytes / OfflineModelCatalog.MB_BYTES
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(
                                R.string.offline_hub_paused_fmt,
                                downloadState.progressPercent,
                                dlMb,
                                totMb
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        LinearProgressIndicator(
                            progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onStartOrResumeDownload,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.offline_hub_action_resume))
                            }
                            OutlinedButton(
                                onClick = onDeleteModel,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.common_delete))
                            }
                        }
                    }
                }

                is ModelDownloadState.Failed -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = downloadState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onStartOrResumeDownload,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.offline_hub_action_retry_resume))
                        }
                        OutlinedButton(onClick = onDeleteModel) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                else -> {
                    if (isDownloaded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isActiveModel) {
                                FilledTonalButton(
                                    onClick = onCheckAndActivate,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.offline_hub_action_active_retest))
                                }
                            } else {
                                Button(
                                    onClick = onCheckAndActivate,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.offline_hub_action_check_activate))
                                }
                            }

                            OutlinedButton(onClick = onDeleteModel) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.common_delete))
                            }
                        }
                    } else {
                        Button(
                            onClick = onStartOrResumeDownload,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.offline_hub_action_download_fmt, sizeStr))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelStatusBadge(
    isDownloaded: Boolean,
    isActiveModel: Boolean,
    staticEval: StaticHardwareEvalResult
) {
    val (label, bg, fg) = when {
        isActiveModel -> Triple(
            stringResource(R.string.offline_hub_badge_active),
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary
        )
        isDownloaded -> Triple(
            stringResource(R.string.offline_hub_badge_downloaded),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        staticEval is StaticHardwareEvalResult.Blocked || staticEval is StaticHardwareEvalResult.Warning -> Triple(
            stringResource(R.string.offline_hub_badge_warning),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        else -> Triple(
            stringResource(R.string.offline_hub_badge_download),
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CustomModelPickerCard(
    importState: CustomImportState,
    onPickFile: () -> Unit,
    onDismissError: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeCache.smooth24,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPickFile,
                enabled = importState !is CustomImportState.Copying && importState !is CustomImportState.Validating,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.offline_hub_custom_pick_gguf))
            }

            when (importState) {
                is CustomImportState.Validating -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.offline_hub_custom_validating_fmt, importState.fileName),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                is CustomImportState.Copying -> {
                    val copiedMb = importState.copiedBytes / OfflineModelCatalog.MB_BYTES
                    val totalMb = importState.totalBytes / OfflineModelCatalog.MB_BYTES
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(
                                R.string.offline_hub_custom_copying_fmt,
                                importState.progressPercent,
                                copiedMb,
                                totalMb
                            ),
                            style = MaterialTheme.typography.labelMedium
                        )
                        LinearProgressIndicator(
                            progress = { (importState.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
                is CustomImportState.Failed -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = importState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissError) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.common_close),
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
                else -> {}
            }

            Text(
                text = stringResource(R.string.offline_hub_custom_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OfflineRuntimeConfigCard(
    threadsCount: Int,
    useGpu: Boolean,
    onThreadsChange: (Int) -> Unit,
    onUseGpuChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeCache.smooth24,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.offline_hub_runtime_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.offline_hub_runtime_threads_label),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.offline_hub_runtime_threads_count_fmt, threadsCount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = threadsCount.toFloat(),
                    onValueChange = { onThreadsChange(it.roundToInt().coerceIn(1, 8)) },
                    valueRange = 1f..8f,
                    steps = 6
                )
                Text(
                    text = stringResource(R.string.offline_hub_runtime_threads_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.offline_hub_runtime_gpu_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.offline_hub_runtime_gpu_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = useGpu,
                    onCheckedChange = onUseGpuChange
                )
            }
        }
    }
}
