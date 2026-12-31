package com.smokingtracker.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.NotificationSettingsViewModel
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.notifications.NotificationAccessWarningBanner
import com.smokingtracker.ui.notifications.NotificationContentOptionsSection
import com.smokingtracker.ui.notifications.NotificationLivePreviewCard
import com.smokingtracker.ui.notifications.NotificationMasterToggleRow
import com.smokingtracker.ui.notifications.NotificationOptionsCallbacks
import com.smokingtracker.ui.notifications.NotificationOptionsState
import com.smokingtracker.ui.notifications.NotificationPrioritySection
import com.smokingtracker.ui.notifications.rememberNotificationPermissionController
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NotificationSettingsScreenContent(
        enabled = uiState.enabled,
        onEnabledChange = viewModel::updateOngoingNotificationEnabled,
        lowPriority = uiState.lowPriority,
        onLowPriorityChange = viewModel::updateNotificationLowPriority,
        showTimer = uiState.showTimer,
        onShowTimerChange = viewModel::updateNotificationShowTimer,
        showProgress = uiState.showProgress,
        onShowProgressChange = viewModel::updateNotificationShowProgress,
        showAddButton = uiState.showAddButton,
        onShowAddButtonChange = viewModel::updateNotificationShowAddButton,
        showResistButton = uiState.showResistButton,
        onShowResistButtonChange = viewModel::updateNotificationShowResistButton,
        showPacing = uiState.showPacing,
        onShowPacingChange = viewModel::updateNotificationShowPacing,
        pacingTimerEnabled = uiState.pacingTimerEnabled,
        dailyLimit = uiState.dailyLimit,
        appMode = uiState.appMode,
        vibrationEnabled = uiState.vibrationEnabled,
        onRefreshNotification = { viewModel.refreshOngoingNotification(refreshChannels = false) },
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NotificationSettingsScreenContent(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit = {},
    lowPriority: Boolean = true,
    onLowPriorityChange: (Boolean) -> Unit = {},
    showTimer: Boolean = true,
    onShowTimerChange: (Boolean) -> Unit = {},
    showProgress: Boolean = true,
    onShowProgressChange: (Boolean) -> Unit = {},
    showAddButton: Boolean = true,
    onShowAddButtonChange: (Boolean) -> Unit = {},
    showResistButton: Boolean = false,
    onShowResistButtonChange: (Boolean) -> Unit = {},
    showPacing: Boolean = true,
    onShowPacingChange: (Boolean) -> Unit = {},
    pacingTimerEnabled: Boolean = false,
    dailyLimit: Int = 0,
    appMode: AppMode = AppMode.TRACKING,
    vibrationEnabled: Boolean = true,
    onRefreshNotification: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
    val motion = MaterialTheme.motionScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val permissionController = rememberNotificationPermissionController(
        enabled = enabled,
        lowPriority = lowPriority,
        onEnabledChange = onEnabledChange,
        onRefreshNotification = onRefreshNotification,
    )

    val options = NotificationOptionsState(
        showTimer = showTimer,
        showProgress = showProgress,
        showAddButton = showAddButton,
        showResistButton = showResistButton,
        showPacing = showPacing,
        pacingTimerEnabled = pacingTimerEnabled,
        dailyLimit = dailyLimit,
        isSmokeFreeMode = isSmokeFreeMode,
    )
    val callbacks = NotificationOptionsCallbacks(
        onShowTimerChange = onShowTimerChange,
        onShowProgressChange = onShowProgressChange,
        onShowAddButtonChange = onShowAddButtonChange,
        onShowResistButtonChange = onShowResistButtonChange,
        onShowPacingChange = onShowPacingChange,
    )

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies horizontal safeDrawing insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.settings_ongoing_notification_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.lg,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + Spacing.xxl,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text(
                text = stringResource(R.string.settings_ongoing_notification_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            NotificationMasterToggleRow(
                enabled = enabled,
                accessState = permissionController.accessState,
                lowPriority = lowPriority,
                onToggle = permissionController.onToggleEnabled,
            )

            AnimatedVisibility(
                visible = enabled && permissionController.accessState != NotificationAccessState.GRANTED,
                enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) +
                    fadeIn(animationSpec = motion.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) +
                    fadeOut(animationSpec = motion.fastEffectsSpec()),
            ) {
                NotificationAccessWarningBanner(
                    accessState = permissionController.accessState,
                    canLaunchRuntimeDialog = permissionController.canLaunchRuntimeDialog,
                    onActionClick = permissionController.onRequestOrOpenAccess,
                )
            }

            AnimatedVisibility(
                visible = enabled,
                enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) +
                    fadeIn(animationSpec = motion.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) +
                    fadeOut(animationSpec = motion.fastEffectsSpec()),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    SettingsSectionHeader(
                        text = stringResource(R.string.notification_preview_title),
                        first = true,
                    )

                    NotificationLivePreviewCard(options = options)

                    NotificationPrioritySection(
                        lowPriority = lowPriority,
                        vibrationEnabled = vibrationEnabled,
                        onLowPriorityChange = onLowPriorityChange,
                    )

                    Spacer(modifier = Modifier.height(Spacing.xs))

                    NotificationContentOptionsSection(
                        options = options,
                        callbacks = callbacks,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun NotificationSettingsScreenPreview() {
    AppTheme {
        NotificationSettingsScreenContent(
            enabled = true,
            showResistButton = true,
            dailyLimit = 10,
        )
    }
}
