package com.theveloper.pixelplay.presentation.screens

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theveloper.pixelplay.data.preferences.NavBarStyle
import com.theveloper.pixelplay.presentation.components.BackupModuleSelectionDialog
import com.theveloper.pixelplay.presentation.components.FileExplorerDialog
import com.theveloper.pixelplay.presentation.components.contentOpen
import com.theveloper.pixelplay.presentation.components.fullScreenDialogEnter
import com.theveloper.pixelplay.presentation.components.fullScreenDialogExit
import com.theveloper.pixelplay.presentation.screens.setup.SetupAppearancePage
import com.theveloper.pixelplay.presentation.screens.setup.SetupFinishPage
import com.theveloper.pixelplay.presentation.screens.setup.SetupLanguagePage
import com.theveloper.pixelplay.presentation.screens.setup.SetupLibraryPage
import com.theveloper.pixelplay.presentation.screens.setup.SetupPage
import com.theveloper.pixelplay.presentation.screens.setup.SetupPermissionsPage
import com.theveloper.pixelplay.presentation.screens.setup.SetupWelcomePage
import com.theveloper.pixelplay.presentation.screens.setup.missingRequiredPermission
import com.theveloper.pixelplay.presentation.screens.setup.rememberSetupPermissionRequester
import com.theveloper.pixelplay.presentation.screens.setup.setupPermissions
import com.theveloper.pixelplay.presentation.viewmodel.SetupEvent
import com.theveloper.pixelplay.presentation.viewmodel.SetupViewModel

/** First run of the app. The pages themselves are in the `setup` package. */
@Composable
fun SetupScreen(
    setupViewModel: SetupViewModel = hiltViewModel(),
    onSetupComplete: () -> Unit
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val uiState by setupViewModel.uiState.collectAsStateWithLifecycle()
    val permissions = remember { setupPermissions(Build.VERSION.SDK_INT) }

    var page by rememberSaveable { mutableStateOf(SetupPage.WELCOME) }
    val goNext: () -> Unit = { page.next?.let { page = it } }
    val goBack: () -> Unit = { page.previous?.let { page = it } }

    var showFolders by rememberSaveable { mutableStateOf(false) }
    var showCornerEditor by rememberSaveable { mutableStateOf(false) }
    var selectedBackupUri by remember { mutableStateOf<Uri?>(null) }
    val closeRestorePlan: () -> Unit = {
        setupViewModel.clearRestorePlan()
        selectedBackupUri = null
    }

    val requestPermission = rememberSetupPermissionRequester(
        onResult = { setupViewModel.checkPermissions(context) }
    )
    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedBackupUri = uri
        if (uri != null) setupViewModel.inspectBackupFile(uri)
    }

    // The user may have changed a permission in the system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        setupViewModel.checkPermissions(context)
    }

    LaunchedEffect(Unit) {
        setupViewModel.events.collect { event ->
            when (event) {
                is SetupEvent.Message -> Toast.makeText(context, event.value, Toast.LENGTH_LONG).show()
                is SetupEvent.RestoreCompleted -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                    // The backup brought its own folders and appearance.
                    page = SetupPage.FINISH
                }
            }
        }
    }

    LaunchedEffect(page, uiState.mediaPermissionGranted) {
        if (page == SetupPage.LIBRARY && uiState.mediaPermissionGranted) {
            setupViewModel.loadMusicDirectories()
            setupViewModel.primeExplorer()
        }
    }

    BackHandler(enabled = page != SetupPage.WELCOME) {
        if (!uiState.isRestoringBackup) goBack()
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = { contentOpen(forward = targetState > initialState) },
        label = "SetupPage",
        modifier = Modifier.fillMaxSize()
    ) { shownPage ->
        when (shownPage) {
            SetupPage.WELCOME -> SetupWelcomePage(onStartClick = goNext)
            SetupPage.LANGUAGE -> SetupLanguagePage(
                selectedTag = uiState.appLanguageTag,
                onLanguageSelected = { languageTag ->
                    if (languageTag != uiState.appLanguageTag) {
                        setupViewModel.setAppLanguage(languageTag)
                        activity?.recreate()
                    }
                },
                onBackClick = goBack,
                onContinueClick = goNext
            )
            SetupPage.PERMISSIONS -> SetupPermissionsPage(
                uiState = uiState,
                permissions = permissions,
                onRequest = requestPermission,
                onBackClick = goBack,
                onContinueClick = goNext
            )
            SetupPage.LIBRARY -> SetupLibraryPage(
                uiState = uiState,
                onFoldersClick = {
                    showFolders = true
                    setupViewModel.openExplorer()
                },
                onBackupClick = { backupPicker.launch("*/*") },
                onBackClick = { if (!uiState.isRestoringBackup) goBack() },
                onContinueClick = goNext
            )
            SetupPage.APPEARANCE -> SetupAppearancePage(
                uiState = uiState,
                onThemeSelected = setupViewModel::setAppThemeMode,
                onLibraryNavigationSelected = setupViewModel::setLibraryNavigationMode,
                onNavBarStyleSelected = setupViewModel::setNavBarStyle,
                onCustomizeCornersClick = { showCornerEditor = true },
                onBackClick = goBack,
                onContinueClick = goNext
            )
            SetupPage.FINISH -> SetupFinishPage(
                onFinishClick = {
                    if (uiState.missingRequiredPermission(permissions) == null) {
                        setupViewModel.setSetupComplete()
                        onSetupComplete()
                    } else {
                        page = SetupPage.PERMISSIONS
                    }
                }
            )
        }
    }

    SetupFolderPicker(
        visible = showFolders,
        setupViewModel = setupViewModel,
        onClose = {
            setupViewModel.applyPendingDirectoryRuleChanges()
            showFolders = false
        }
    )

    val restorePlan = uiState.restorePlan
    val backupUri = selectedBackupUri
    if (restorePlan != null && backupUri != null) {
        BackupModuleSelectionDialog(
            plan = restorePlan,
            inProgress = uiState.isRestoringBackup,
            onDismiss = closeRestorePlan,
            onBack = closeRestorePlan,
            onSelectionChanged = setupViewModel::updateRestorePlanSelection,
            onConfirm = {
                selectedBackupUri = null
                setupViewModel.restoreFromPlan(backupUri)
            }
        )
    }

    AnimatedVisibility(
        visible = showCornerEditor,
        enter = fullScreenDialogEnter(),
        exit = fullScreenDialogExit()
    ) {
        BackHandler { showCornerEditor = false }
        NavBarCornerRadiusContent(
            initialRadius = uiState.navBarCornerRadius.toFloat(),
            initialRoundedCorners = uiState.navBarRoundedCorners,
            onCornersChange = { radius, corners -> setupViewModel.setNavBarCorners(radius, corners) },
            onDone = { showCornerEditor = false },
            onBack = { showCornerEditor = false },
            isFullWidth = uiState.navBarStyle == NavBarStyle.FULL_WIDTH
        )
    }
}

@Composable
private fun SetupFolderPicker(
    visible: Boolean,
    setupViewModel: SetupViewModel,
    onClose: () -> Unit
) {
    val uiState by setupViewModel.uiState.collectAsStateWithLifecycle()
    val currentPath by setupViewModel.currentPath.collectAsStateWithLifecycle()
    val directoryChildren by setupViewModel.currentDirectoryChildren.collectAsStateWithLifecycle()
    val availableStorages by setupViewModel.availableStorages.collectAsStateWithLifecycle()
    val selectedStorageIndex by setupViewModel.selectedStorageIndex.collectAsStateWithLifecycle()
    val isPriming by setupViewModel.isExplorerPriming.collectAsStateWithLifecycle()
    val isReady by setupViewModel.isExplorerReady.collectAsStateWithLifecycle()
    val isResolved by setupViewModel.isCurrentDirectoryResolved.collectAsStateWithLifecycle()

    FileExplorerDialog(
        visible = visible,
        currentPath = currentPath,
        directoryChildren = directoryChildren,
        availableStorages = availableStorages,
        selectedStorageIndex = selectedStorageIndex,
        isLoading = uiState.isLoadingDirectories,
        isPriming = isPriming,
        isReady = isReady,
        isCurrentDirectoryResolved = isResolved,
        isAtRoot = setupViewModel.isAtRoot(),
        rootDirectory = setupViewModel.explorerRoot(),
        onNavigateTo = setupViewModel::loadDirectory,
        onNavigateUp = setupViewModel::navigateUp,
        onNavigateHome = { setupViewModel.loadDirectory(setupViewModel.explorerRoot()) },
        onToggleAllowed = setupViewModel::toggleDirectoryAllowed,
        onRefresh = setupViewModel::refreshCurrentDirectory,
        onStorageSelected = setupViewModel::selectStorage,
        onDone = onClose,
        onDismiss = onClose
    )
}
