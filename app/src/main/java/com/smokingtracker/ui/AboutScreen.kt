package com.smokingtracker.ui

import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.BuildConfig
import com.smokingtracker.R
import com.smokingtracker.UpdateCheckState
import com.smokingtracker.ui.components.LicensesBottomSheet
import com.smokingtracker.ui.components.SupportBottomSheet
import com.smokingtracker.ui.components.copyToClipboard
import com.smokingtracker.ui.components.openSafeUri
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.delay

private const val GITHUB_REPO_URL = "https://github.com/bodyaant/SmokingYou"
private const val GITHUB_ISSUES_URL = "https://github.com/bodyaant/SmokingYou/issues/new"
private const val TELEGRAM_URL = "https://t.me/bodyaantprojects"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    onCheckForUpdates: () -> Unit = {},
    onResetUpdateCheckState: () -> Unit = {},
    checkUpdatesOnStart: Boolean = false,
    onCheckUpdatesOnStartChange: (Boolean) -> Unit = {},
    vibrationEnabled: Boolean = true,
    onSupportEngaged: () -> Unit = {},
) {
    var showSupportSheet by rememberSaveable { mutableStateOf(false) }
    var showLicensesSheet by rememberSaveable { mutableStateOf(false) }
    var versionCopied by remember { mutableStateOf(false) }

    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    val version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    val versionCopyPayload = "SmokingYou $version (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})"
    val versionCopiedMessage = stringResource(R.string.about_version_copied)
    val latestUpdateState by rememberUpdatedState(updateCheckState)

    LaunchedEffect(versionCopied) {
        if (versionCopied) {
            delay(1800L)
            versionCopied = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (latestUpdateState !is UpdateCheckState.NewUpdate) {
                onResetUpdateCheckState()
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies horizontal system insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.about_app),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.lg,
                bottom = navBarBottom + Spacing.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            item(key = "hero_identity") {
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    AppIdentitySegment(
                        version = version,
                        versionCopied = versionCopied,
                        onCopyVersion = {
                            copyToClipboard(context, "SmokingYou Version", versionCopyPayload, versionCopiedMessage)
                            versionCopied = true
                        },
                    )
                    DeveloperIdentitySegment(
                        onGitHubClick = {
                            openSafeUri(uriHandler, context, GITHUB_REPO_URL)
                        },
                        onTelegramClick = {
                            openSafeUri(uriHandler, context, TELEGRAM_URL)
                        },
                    )
                }
            }

            item(key = "support_card") {
                SupportHighlightCard(
                    onSupportClick = {
                        showSupportSheet = true
                    },
                )
            }

            item(key = "project_section") {
                Column {
                    SettingsSectionHeader(
                        text = stringResource(R.string.about_section_project),
                        first = true,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        UpdateCheckRow(
                            updateCheckState = updateCheckState,
                            onCheckForUpdates = onCheckForUpdates,
                        )
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_check_updates_on_start),
                            supporting = stringResource(R.string.settings_check_updates_on_start_desc),
                            icon = Icons.Filled.Autorenew,
                            checked = checkUpdatesOnStart,
                            onCheckedChange = onCheckUpdatesOnStartChange,
                            index = 1,
                            count = 4,
                        )
                        SettingsRow(
                            title = stringResource(R.string.about_report_bug),
                            supporting = stringResource(R.string.about_report_bug_desc),
                            icon = Icons.Filled.BugReport,
                            index = 2,
                            count = 4,
                            onClick = {
                                openSafeUri(uriHandler, context, GITHUB_ISSUES_URL)
                            },
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                )
                            },
                        )
                        SettingsRow(
                            title = stringResource(R.string.about_licenses),
                            supporting = stringResource(R.string.about_licenses_desc),
                            icon = Icons.Filled.Gavel,
                            index = 3,
                            count = 4,
                            onClick = {
                                showLicensesSheet = true
                            },
                        )
                    }
                }
            }
        }
    }

    if (showSupportSheet) {
        SupportBottomSheet(
            onDismissRequest = { showSupportSheet = false },
            vibrationEnabled = vibrationEnabled,
            onSupportEngaged = onSupportEngaged,
        )
    }

    if (showLicensesSheet) {
        LicensesBottomSheet(
            onDismissRequest = { showLicensesSheet = false },
            vibrationEnabled = vibrationEnabled,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppIdentitySegment(
    version: String,
    versionCopied: Boolean,
    onCopyVersion: () -> Unit,
) {
    Surface(
        onClick = onCopyVersion,
        shape = ListItemDefaults.segmentedShapes(0, 2).shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = MaterialShapes.Cookie12Sided.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            text = if (versionCopied) stringResource(R.string.copied_short) else version,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Icon(
                            imageVector = if (versionCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.about_copy_version),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeveloperIdentitySegment(
    onGitHubClick: () -> Unit,
    onTelegramClick: () -> Unit,
) {
    Surface(
        shape = ListItemDefaults.segmentedShapes(1, 2).shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = MaterialShapes.Square.toShape(),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                Text(
                    text = "Bodyaant",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.about_developer_role),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = onGitHubClick,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_github),
                        contentDescription = stringResource(R.string.link_github),
                        modifier = Modifier.size(20.dp),
                    )
                }
                FilledTonalIconButton(
                    onClick = onTelegramClick,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_telegram),
                        contentDescription = stringResource(R.string.link_telegram),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportHighlightCard(
    onSupportClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ContainerIcon(
                    icon = Icons.Filled.Favorite,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    backdropColor = MaterialTheme.colorScheme.primary,
                    size = 44.dp,
                )
                Text(
                    text = stringResource(R.string.support_development),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = stringResource(R.string.support_dev_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )

            Button(
                onClick = onSupportClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.support_treat_button))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdateCheckRow(
    updateCheckState: UpdateCheckState,
    onCheckForUpdates: () -> Unit,
) {
    val supporting = when (updateCheckState) {
        is UpdateCheckState.Checking -> stringResource(R.string.update_checking)
        is UpdateCheckState.NoUpdate -> stringResource(R.string.update_no_updates)
        is UpdateCheckState.Error -> {
            val detail = when (val err = updateCheckState.error) {
                com.smokingtracker.data.manager.GitHubUpdateManager.UpdateError.EmptyResponse ->
                    stringResource(R.string.update_error_empty_response)
                com.smokingtracker.data.manager.GitHubUpdateManager.UpdateError.RateLimitExceeded ->
                    stringResource(R.string.update_error_rate_limit)
                is com.smokingtracker.data.manager.GitHubUpdateManager.UpdateError.AccessForbidden ->
                    stringResource(R.string.update_error_forbidden, err.httpCode)
                is com.smokingtracker.data.manager.GitHubUpdateManager.UpdateError.HttpError ->
                    stringResource(R.string.update_error_http, err.httpCode)
                is com.smokingtracker.data.manager.GitHubUpdateManager.UpdateError.Network ->
                    err.detail?.takeIf { it.isNotBlank() } ?: stringResource(R.string.update_error_network)
            }
            stringResource(R.string.update_error, detail)
        }
        is UpdateCheckState.NewUpdate -> stringResource(
            R.string.about_update_available,
            updateCheckState.release.tagName.orEmpty(),
        )
        UpdateCheckState.Idle -> stringResource(R.string.settings_check_updates_desc)
    }

    val trailing: (@Composable () -> Unit)? = when (updateCheckState) {
        is UpdateCheckState.Checking -> {
            { LoadingIndicator(modifier = Modifier.size(24.dp)) }
        }
        is UpdateCheckState.NoUpdate -> {
            {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        is UpdateCheckState.Error -> {
            {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
        else -> null
    }

    SettingsRow(
        title = stringResource(R.string.settings_check_updates),
        supporting = supporting,
        icon = Icons.Filled.SystemUpdate,
        index = 0,
        count = 4,
        enabled = updateCheckState !is UpdateCheckState.Checking,
        onClick = onCheckForUpdates,
        trailing = trailing,
    )
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AboutScreenPreview() {
    AppTheme {
        AboutScreen(onBack = {}, vibrationEnabled = false)
    }
}

@Preview(name = "Checking Updates")
@Composable
private fun AboutScreenCheckingPreview() {
    AppTheme {
        AboutScreen(
            onBack = {},
            updateCheckState = UpdateCheckState.Checking,
            vibrationEnabled = false,
        )
    }
}

@Preview(name = "Latest Version")
@Composable
private fun AboutScreenNoUpdatePreview() {
    AppTheme {
        AboutScreen(
            onBack = {},
            updateCheckState = UpdateCheckState.NoUpdate,
            vibrationEnabled = false,
        )
    }
}

@Preview(name = "Compact Large Font", widthDp = 320, fontScale = 1.3f)
@Composable
private fun AboutScreenCompactLargeFontPreview() {
    AppTheme {
        AboutScreen(onBack = {}, vibrationEnabled = false)
    }
}
