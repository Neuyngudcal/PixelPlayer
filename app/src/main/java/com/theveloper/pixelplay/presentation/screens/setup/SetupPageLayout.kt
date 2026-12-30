package com.theveloper.pixelplay.presentation.screens.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.ui.theme.LocalSpacing

private val TwoPaneMinWidth = 600.dp
private val PaneGap = 48.dp
private val SinglePaneMaxWidth = 560.dp

/**
 * Page with a header, something to fill in and maybe an illustration, laid out like the Android 17 setup:
 * everything is start aligned, the main button is at the bottom end, and wide windows put the header
 * beside the content instead of above it.
 */
@Composable
internal fun SetupPageLayout(
    title: String,
    description: String,
    icon: ImageVector,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    illustration: (@Composable (Modifier) -> Unit)?,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = LocalSpacing.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val twoPane = maxWidth >= TwoPaneMinWidth && maxWidth > maxHeight
        val margin = if (twoPane) PaneGap else spacing.xxl
        val illustrationHeight = (maxHeight * if (twoPane) 0.42f else 0.27f).coerceIn(140.dp, 312.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.padding(start = margin - spacing.md, top = spacing.sm)
            ) {
                Icon(
                    painter = painterResource(R.drawable.rounded_arrow_back_24),
                    contentDescription = stringResource(R.string.common_back)
                )
            }

            if (twoPane) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = margin),
                    horizontalArrangement = Arrangement.spacedBy(PaneGap)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SetupPageHeader(title = title, description = description, icon = icon)
                        if (illustration != null) {
                            SetupIllustrationCard(height = illustrationHeight, illustration = illustration)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            content = content
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .weight(1f)
                        .widthIn(max = SinglePaneMaxWidth + margin * 2)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = margin)
                ) {
                    SetupPageHeader(title = title, description = description, icon = icon)
                    if (illustration != null) {
                        SetupIllustrationCard(height = illustrationHeight, illustration = illustration)
                    }
                    content()
                }
            }

            SetupPrimaryButton(
                label = primaryLabel,
                onClick = onPrimaryClick,
                enabled = primaryEnabled,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(horizontal = margin)
                    .padding(top = spacing.lg, bottom = spacing.lg)
            )
        }
    }
}

@Composable
private fun SetupPageHeader(title: String, description: String, icon: ImageVector) {
    val spacing = LocalSpacing.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(spacing.sm))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(spacing.lg))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(modifier = Modifier.height(spacing.sm))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SetupIllustrationCard(height: Dp, illustration: @Composable (Modifier) -> Unit) {
    val spacing = LocalSpacing.current
    Box(
        modifier = Modifier
            .padding(top = spacing.xxl)
            .fillMaxWidth()
            .height(height)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        illustration(
            Modifier
                .fillMaxSize()
                .padding(vertical = spacing.lg)
        )
    }
}

@Composable
internal fun SetupPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    SetupPrimaryButton(onClick = onClick, modifier = modifier, enabled = enabled) {
        Text(text = label)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SetupPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Box(modifier = Modifier.padding(horizontal = LocalSpacing.current.sm)) {
            ProvideTextStyle(MaterialTheme.typography.titleMedium, content = label)
        }
    }
}
