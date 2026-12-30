package com.theveloper.pixelplay.presentation.screens.setup

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.preferences.AppThemeMode
import com.theveloper.pixelplay.data.preferences.LibraryNavigationMode
import com.theveloper.pixelplay.data.preferences.NavBarStyle
import com.theveloper.pixelplay.presentation.components.contentSwitch
import com.theveloper.pixelplay.presentation.components.iconSwap
import com.theveloper.pixelplay.presentation.screens.SettingsGroupCard
import com.theveloper.pixelplay.presentation.screens.SettingsItem
import com.theveloper.pixelplay.presentation.screens.SettingsSectionHeader
import com.theveloper.pixelplay.presentation.viewmodel.SetupUiState
import com.theveloper.pixelplay.ui.theme.GoogleSansRounded
import com.theveloper.pixelplay.ui.theme.LocalPixelPlayWindowInfo
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import com.theveloper.pixelplay.ui.theme.PixelPlayGroupShapes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val GREETING_HOLD_MILLIS = 1800L
private val HeroButtonMaxWidth = 360.dp

/** Greets in a new language each time the record lands on the hill. All texts change with the greeting. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SetupWelcomePage(onStartClick: () -> Unit) {
    val greetings = rememberSetupGreetings()
    val locale = LocalConfiguration.current.locales[0]
    val first = remember(greetings, locale) { greetingIndex(greetings.map { it.languageTag }, locale) }
    var greeting by remember(first) { mutableIntStateOf(first) }
    val record = remember { SetupRecordState() }
    val liftSpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()

    LaunchedEffect(greetings.size) {
        while (true) {
            delay(GREETING_HOLD_MILLIS)
            record.land()
            launch { record.startRipple() }
            greeting = (greeting + 1) % greetings.size
            record.lift(liftSpec)
        }
    }

    // Screen readers get steady texts in the language of the app instead of ones that keep changing.
    val steady = greetings[first]
    val appName = stringResource(R.string.app_name)
    SetupHeroPage(
        record = record,
        rolling = false,
        body = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = steady.body }
            ) {
                // Never drawn: the longest text keeps the room, so the greeting stays where it is.
                greetings.forEach { SetupHeroBody(text = it.body, modifier = Modifier.drawWithContent {}) }
                AnimatedContent(
                    targetState = greeting,
                    transitionSpec = { contentSwitch(animateSize = false) },
                    contentAlignment = Alignment.Center,
                    label = "SetupIntro",
                    modifier = Modifier.fillMaxWidth()
                ) { shown ->
                    SetupHeroBody(text = greetings[shown].body, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        buttonLabel = {
            AnimatedContent(
                targetState = greeting,
                transitionSpec = { contentSwitch(animateSize = false) },
                contentAlignment = Alignment.Center,
                label = "SetupStart",
                modifier = Modifier.clearAndSetSemantics { contentDescription = steady.buttonLabel }
            ) { shown ->
                Text(text = greetings[shown].buttonLabel, maxLines = 1)
            }
        },
        onButtonClick = onStartClick
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "${steady.hello}, $appName"
                heading()
            }
        ) {
            AnimatedContent(
                targetState = greeting,
                transitionSpec = { contentSwitch(animateSize = false) },
                contentAlignment = Alignment.Center,
                label = "SetupGreeting",
                modifier = Modifier.fillMaxWidth()
            ) { shown ->
                Text(
                    text = greetings[shown].hello,
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = GoogleSansRounded),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = appName,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = GoogleSansRounded),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
internal fun SetupFinishPage(onFinishClick: () -> Unit) {
    val record = remember { SetupRecordState() }
    LaunchedEffect(record) {
        record.land()
        record.startRipple()
    }
    SetupHeroPage(
        record = record,
        rolling = true,
        body = { SetupHeroBody(text = stringResource(R.string.setup_all_set_body)) },
        buttonLabel = { Text(text = stringResource(R.string.setup_open_library)) },
        onButtonClick = onFinishClick
    ) {
        Text(
            text = stringResource(R.string.setup_all_set_title),
            style = MaterialTheme.typography.displayMedium.copy(fontFamily = GoogleSansRounded),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun SetupHeroPage(
    record: SetupRecordState,
    rolling: Boolean,
    body: @Composable () -> Unit,
    buttonLabel: @Composable () -> Unit,
    onButtonClick: () -> Unit,
    title: @Composable () -> Unit
) {
    val spacing = LocalSpacing.current
    var titleTop by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    Box(modifier = Modifier.fillMaxSize()) {
        SetupHillBackdrop(
            state = record,
            rolling = rolling,
            textTop = { titleTop },
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xxl)
                .padding(bottom = spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.onGloballyPositioned { titleTop = it.positionInRoot().y }) {
                title()
            }
            Spacer(modifier = Modifier.height(spacing.md))
            body()
            Spacer(modifier = Modifier.height(spacing.xxxl))
            SetupPrimaryButton(
                label = buttonLabel,
                onClick = onButtonClick,
                modifier = Modifier
                    .widthIn(max = HeroButtonMaxWidth)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SetupHeroBody(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        // Balanced lines, so no single word is left on the last one.
        style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Heading),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun SetupPermission.badge(): SetupBadge = when (this) {
    SetupPermission.MEDIA ->
        SetupBadge(MaterialShapes.Cookie9Sided, R.drawable.rounded_music_note_24) { it.primary }
    SetupPermission.NOTIFICATIONS ->
        SetupBadge(MaterialShapes.Pentagon, R.drawable.rounded_notifications_active_24) { it.tertiary }
    SetupPermission.EXACT_ALARMS ->
        SetupBadge(MaterialShapes.Sunny, R.drawable.rounded_alarm_24) { it.secondary }
    SetupPermission.BACKGROUND ->
        SetupBadge(MaterialShapes.Gem, R.drawable.rounded_all_inclusive_24) { it.primary }
}

@get:StringRes
private val SetupPermission.title: Int
    get() = when (this) {
        SetupPermission.MEDIA -> R.string.setup_permission_media_title
        SetupPermission.NOTIFICATIONS -> R.string.setup_permission_notifications_title
        SetupPermission.EXACT_ALARMS -> R.string.setup_permission_alarms_title
        SetupPermission.BACKGROUND -> R.string.setup_permission_background_title
    }

@get:StringRes
private val SetupPermission.summary: Int
    get() = when (this) {
        SetupPermission.MEDIA -> R.string.setup_permission_media_summary
        SetupPermission.NOTIFICATIONS -> R.string.setup_permission_notifications_summary
        SetupPermission.EXACT_ALARMS -> R.string.setup_permission_alarms_summary
        SetupPermission.BACKGROUND -> R.string.setup_permission_background_summary
    }

/** All permissions on one page. The main button asks for the required ones, one after the other. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SetupPermissionsPage(
    uiState: SetupUiState,
    permissions: List<SetupPermission>,
    onRequest: (SetupPermission) -> Unit,
    onBackClick: () -> Unit,
    onContinueClick: () -> Unit
) {
    val missing = uiState.missingRequiredPermission(permissions)
    val allGranted = permissions.all { uiState.isGranted(it) }
    val badges = remember(permissions, allGranted) {
        if (allGranted) {
            listOf(SetupBadge(MaterialShapes.Cookie9Sided, R.drawable.rounded_check_circle_24) { it.primary })
        } else {
            permissions.map { it.badge() }
        }
    }

    SetupPageLayout(
        title = stringResource(R.string.setup_permissions_title),
        description = stringResource(R.string.setup_permissions_description),
        icon = Icons.Rounded.VerifiedUser,
        primaryLabel = stringResource(if (missing != null) R.string.setup_allow else R.string.setup_continue),
        onPrimaryClick = { if (missing != null) onRequest(missing) else onContinueClick() },
        onBackClick = onBackClick,
        illustration = { SetupBadgeIllustration(badges = badges, modifier = it) }
    ) {
        Spacer(modifier = Modifier.height(LocalSpacing.current.xxl))
        SettingsGroupCard {
            permissions.forEach { permission ->
                SetupPermissionRow(
                    permission = permission,
                    granted = uiState.isGranted(permission),
                    onClick = { onRequest(permission) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SetupPermissionRow(permission: SetupPermission, granted: Boolean, onClick: () -> Unit) {
    val spacing = LocalSpacing.current
    val motionScheme = MaterialTheme.motionScheme
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(PixelPlayGroupShapes.GroupInnerRadius),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
            modifier = Modifier
                .clickable(enabled = !granted, role = Role.Button, onClick = onClick)
                .heightIn(min = spacing.listRowMinHeight)
                .padding(horizontal = spacing.listRowHorizontal, vertical = spacing.listRowVertical)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.titleSubtitleGap)
            ) {
                Text(
                    text = stringResource(permission.title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(permission.summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedContent(
                targetState = granted,
                transitionSpec = { iconSwap(motionScheme) },
                contentAlignment = Alignment.CenterEnd,
                label = "SetupPermissionState"
            ) { isGranted ->
                if (isGranted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.setup_permission_granted),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.setup_allow),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SetupLibraryPage(
    uiState: SetupUiState,
    onFoldersClick: () -> Unit,
    onBackupClick: () -> Unit,
    onBackClick: () -> Unit,
    onContinueClick: () -> Unit
) {
    val spacing = LocalSpacing.current
    val busy = uiState.isInspectingBackup || uiState.isRestoringBackup
    val progress = uiState.backupTransferProgress

    SetupPageLayout(
        title = stringResource(R.string.setup_library_title),
        description = stringResource(R.string.setup_library_description),
        icon = Icons.Rounded.LibraryMusic,
        primaryLabel = stringResource(R.string.setup_continue),
        onPrimaryClick = onContinueClick,
        primaryEnabled = !uiState.isRestoringBackup,
        onBackClick = onBackClick,
        illustration = { SetupMixerIllustration(modifier = it) }
    ) {
        Spacer(modifier = Modifier.height(spacing.xxl))
        SettingsGroupCard {
            SettingsItem(
                title = stringResource(R.string.setup_folders_title),
                subtitle = if (uiState.blockedDirectories.isEmpty()) {
                    stringResource(R.string.setup_folders_all)
                } else {
                    stringResource(R.string.setup_folders_ignored, uiState.blockedDirectories.size)
                },
                enabled = uiState.mediaPermissionGranted && !uiState.isRestoringBackup,
                onClick = onFoldersClick
            )
            SettingsItem(
                title = stringResource(R.string.setup_restore_backup_title),
                subtitle = when {
                    progress != null -> progress.title
                    uiState.isInspectingBackup -> stringResource(R.string.setup_checking_backup)
                    uiState.isRestoringBackup -> stringResource(R.string.setup_restoring_backup)
                    else -> stringResource(R.string.setup_backup_summary)
                },
                enabled = !busy,
                onClick = onBackupClick
            )
        }
        AnimatedVisibility(visible = busy || progress != null) {
            Column(
                modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                if (progress != null) {
                    LinearWavyProgressIndicator(
                        progress = { progress.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = progress.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
internal fun SetupAppearancePage(
    uiState: SetupUiState,
    onThemeSelected: (String) -> Unit,
    onLibraryNavigationSelected: (String) -> Unit,
    onNavBarStyleSelected: (String) -> Unit,
    onCustomizeCornersClick: () -> Unit,
    onBackClick: () -> Unit,
    onContinueClick: () -> Unit
) {
    val spacing = LocalSpacing.current
    val compactLibrary = uiState.libraryNavigationMode == LibraryNavigationMode.COMPACT_PILL
    val fullWidthBar = uiState.navBarStyle == NavBarStyle.FULL_WIDTH

    // Tablets use the rail at the side, so the choices for the bottom bar would do nothing there.
    val showRail = LocalPixelPlayWindowInfo.current.useNavigationRail
    SetupPageLayout(
        title = stringResource(R.string.setup_appearance_title),
        description = stringResource(R.string.setup_appearance_description),
        icon = Icons.Rounded.Palette,
        primaryLabel = stringResource(R.string.setup_continue),
        onPrimaryClick = onContinueClick,
        onBackClick = onBackClick,
        illustration = {
            SetupAppPreview(
                showRail = showRail,
                compactLibrary = compactLibrary,
                fullWidthBar = fullWidthBar,
                modifier = it
            )
        }
    ) {
        SettingsSectionHeader(title = stringResource(R.string.setup_theme_title))
        SetupChoiceRow(
            options = listOf(
                AppThemeMode.DARK to stringResource(R.string.setup_theme_dark_title),
                AppThemeMode.LIGHT to stringResource(R.string.setup_theme_light_title),
                AppThemeMode.FOLLOW_SYSTEM to stringResource(R.string.setup_theme_follow_title)
            ),
            selected = uiState.appThemeMode,
            onSelected = onThemeSelected
        )
        SettingsSectionHeader(title = stringResource(R.string.settings_library_navigation_title))
        SetupChoiceRow(
            options = listOf(
                LibraryNavigationMode.TAB_ROW to stringResource(R.string.setup_library_nav_tabs),
                LibraryNavigationMode.COMPACT_PILL to stringResource(R.string.setup_library_nav_compact)
            ),
            selected = if (compactLibrary) LibraryNavigationMode.COMPACT_PILL else LibraryNavigationMode.TAB_ROW,
            onSelected = onLibraryNavigationSelected
        )
        if (!showRail) {
            SettingsSectionHeader(title = stringResource(R.string.settings_navigation_bar_section))
            SetupChoiceRow(
                options = listOf(
                    NavBarStyle.DEFAULT to stringResource(R.string.settings_navbar_style_default),
                    NavBarStyle.FULL_WIDTH to stringResource(R.string.settings_navbar_style_full_width)
                ),
                selected = if (fullWidthBar) NavBarStyle.FULL_WIDTH else NavBarStyle.DEFAULT,
                onSelected = onNavBarStyleSelected
            )
            Spacer(modifier = Modifier.height(spacing.md))
            SettingsGroupCard {
                SettingsItem(
                    title = stringResource(R.string.setup_customize_corner_radius),
                    onClick = onCustomizeCornersClick
                )
            }
        }
    }
}

/** Pick one of a few short [options], each given as its value and its label. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SetupChoiceRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // One label on two lines makes the others grow with it.
            .height(IntrinsicSize.Min)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, (value, label) ->
            ToggleButton(
                checked = value == selected,
                onCheckedChange = { onSelected(value) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = LocalSpacing.current.sm, vertical = LocalSpacing.current.md),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { role = Role.RadioButton }
            ) {
                Text(text = label, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}
