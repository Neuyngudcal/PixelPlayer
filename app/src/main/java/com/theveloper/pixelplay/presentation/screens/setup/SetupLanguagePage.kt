package com.theveloper.pixelplay.presentation.screens.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.preferences.AppLanguage
import com.theveloper.pixelplay.presentation.screens.SettingsGroupCard
import com.theveloper.pixelplay.ui.theme.LocalSpacing
import com.theveloper.pixelplay.ui.theme.PixelPlayGroupShapes

/** First thing after the welcome, like in the Android setup, so the rest is in the right language. */
@Composable
internal fun SetupLanguagePage(
    selectedTag: String,
    onLanguageSelected: (String) -> Unit,
    onBackClick: () -> Unit,
    onContinueClick: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val options = remember(context, configuration) { setupLanguageOptions(context) }
    val systemLanguage = remember(context, configuration) { systemLanguageName(context) }

    SetupPageLayout(
        title = stringResource(R.string.setup_language_title),
        description = stringResource(R.string.setup_language_description),
        icon = Icons.Rounded.Language,
        primaryLabel = stringResource(R.string.setup_continue),
        onPrimaryClick = onContinueClick,
        onBackClick = onBackClick,
        illustration = null
    ) {
        Spacer(modifier = Modifier.height(LocalSpacing.current.xxl))
        SettingsGroupCard(modifier = Modifier.selectableGroup()) {
            options.forEach { (tag, label) ->
                SetupLanguageRow(
                    label = label,
                    supportingText = systemLanguage.takeIf { tag == AppLanguage.SYSTEM.tag },
                    selected = tag == selectedTag,
                    onClick = { onLanguageSelected(tag) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SetupLanguageRow(
    label: String,
    supportingText: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val spacing = LocalSpacing.current
    val colors = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainer,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "SetupLanguageContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurface,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "SetupLanguageContent"
    )
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(PixelPlayGroupShapes.GroupInnerRadius),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
            modifier = Modifier
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = spacing.listRowMinHeight)
                .padding(horizontal = spacing.listRowHorizontal, vertical = spacing.listRowVertical)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.titleSubtitleGap)
            ) {
                Text(text = label, style = MaterialTheme.typography.titleMedium)
                if (supportingText != null) {
                    Text(text = supportingText, style = MaterialTheme.typography.bodyMedium)
                }
            }
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(motionScheme.fastEffectsSpec()) + scaleIn(motionScheme.fastSpatialSpec()),
                exit = fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.fastSpatialSpec())
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
