package com.smokingtracker.ui.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing

/**
 * Defaults for [AppTopAppBar]: Android 17 seamless styling where the bar keeps the screen
 * [MaterialTheme.colorScheme.surface] background in both expanded and collapsed states.
 */
@OptIn(ExperimentalMaterial3Api::class)
object AppTopAppBarDefaults {
    @Composable
    fun colors(
        containerColor: Color = MaterialTheme.colorScheme.surface,
        scrolledContainerColor: Color = containerColor,
        navigationIconContentColor: Color = MaterialTheme.colorScheme.onSurface,
        titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        subtitleContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = containerColor,
        scrolledContainerColor = scrolledContainerColor,
        navigationIconContentColor = navigationIconContentColor,
        titleContentColor = titleContentColor,
        actionIconContentColor = actionIconContentColor,
        subtitleContentColor = subtitleContentColor,
    )
}

/**
 * Circular tonal icon button for [AppTopAppBar] navigation and actions.
 * Built on [FilledTonalIconButton] with [IconButtonDefaults.shapes] so it preserves the
 * 48dp touch target and native M3 Expressive press morphing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTopBarIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
        )
    }
}

/**
 * Shared collapsible top app bar for screens with scrolling content:
 * - Seamless [MaterialTheme.colorScheme.surface] container when expanded and collapsed.
 * - Compact M3 Expressive expanded height (`120.dp`), avoiding excessive AOSP Settings gaps.
 * - Circular [AppTopBarIconButton] for back navigation when [onBack] is provided.
 * - Up to 2 lines in the expanded state so long localized titles stay readable, collapsing to
 *   1 ellipsized line in the pinned top row.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    colors: TopAppBarColors = AppTopAppBarDefaults.colors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    LargeFlexibleTopAppBar(
        title = {
            // LargeFlexibleTopAppBar invokes this slot in both rows with distinct text styles:
            // titleLarge (22.sp) when collapsed, displaySmall (36.sp) when expanded.
            val isExpandedSlot =
                LocalTextStyle.current.fontSize > MaterialTheme.typography.titleLarge.fontSize
            Text(
                text = title,
                maxLines = if (isExpandedSlot) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                // External padding aligns the 40dp circle with the 16dp keyline without shrinking
                // FilledTonalIconButton's 48dp minimum touch target.
                Box(modifier = Modifier.padding(horizontal = Spacing.sm)) {
                    AppTopBarIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back),
                    )
                }
            }
        },
        actions = {
            if (actions != null) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        },
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "TopLevel Light")
@Preview(name = "TopLevel Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppTopAppBarTopLevelPreview() {
    AppTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            AppTopAppBar(title = "Settings")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Back & Action Light")
@Preview(name = "Back & Action Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppTopAppBarBackAndActionPreview() {
    AppTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            AppTopAppBar(
                title = "My Achievements",
                onBack = {},
                actions = {
                    AppTopBarIconButton(
                        onClick = {},
                        icon = Icons.Filled.GridView,
                        contentDescription = "Grid view",
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Collapsed Light")
@Preview(name = "Collapsed Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppTopAppBarCollapsedPreview() {
    AppTheme {
        val collapsePx = with(LocalDensity.current) { 56.dp.toPx() }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
            rememberTopAppBarState(
                initialHeightOffsetLimit = -collapsePx,
                initialHeightOffset = -collapsePx,
            ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
        ) {
            AppTopAppBar(
                title = "My Achievements",
                onBack = {},
                actions = {
                    AppTopBarIconButton(
                        onClick = {},
                        icon = Icons.Filled.GridView,
                        contentDescription = "Grid view",
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Long Title Expanded", widthDp = 320, fontScale = 1.3f)
@Composable
private fun AppTopAppBarLongTitleExpandedPreview() {
    AppTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            AppTopAppBar(
                title = "À propos de l'application",
                onBack = {},
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Long Title Collapsed", widthDp = 320, fontScale = 1.3f)
@Composable
private fun AppTopAppBarLongTitleCollapsedPreview() {
    AppTheme {
        val collapsePx = with(LocalDensity.current) { 56.dp.toPx() }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
            rememberTopAppBarState(
                initialHeightOffsetLimit = -collapsePx,
                initialHeightOffset = -collapsePx,
            ),
        )
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            AppTopAppBar(
                title = "À propos de l'application",
                onBack = {},
                actions = {
                    AppTopBarIconButton(
                        onClick = {},
                        icon = Icons.Filled.GridView,
                        contentDescription = "Grid view",
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        }
    }
}
