package com.smokingtracker.ui

import kotlin.math.roundToInt
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.data.AppMode
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer
import org.koin.androidx.compose.koinViewModel

@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val enabled by viewModel.ongoingNotificationEnabled.collectAsStateWithLifecycle()
    val lowPriority by viewModel.notificationLowPriority.collectAsStateWithLifecycle()
    val showTimer by viewModel.notificationShowTimer.collectAsStateWithLifecycle()
    val showProgress by viewModel.notificationShowProgress.collectAsStateWithLifecycle()
    val showAddButton by viewModel.notificationShowAddButton.collectAsStateWithLifecycle()
    val showResistButton by viewModel.notificationShowResistButton.collectAsStateWithLifecycle()
    val dailyLimit by viewModel.dailyLimit.collectAsStateWithLifecycle()
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()

    NotificationSettingsScreenContent(
        enabled = enabled,
        onEnabledChange = viewModel::updateOngoingNotificationEnabled,
        lowPriority = lowPriority,
        onLowPriorityChange = viewModel::updateNotificationLowPriority,
        showTimer = showTimer,
        onShowTimerChange = viewModel::updateNotificationShowTimer,
        showProgress = showProgress,
        onShowProgressChange = viewModel::updateNotificationShowProgress,
        showAddButton = showAddButton,
        onShowAddButtonChange = viewModel::updateNotificationShowAddButton,
        showResistButton = showResistButton,
        onShowResistButtonChange = viewModel::updateNotificationShowResistButton,
        dailyLimit = dailyLimit,
        appMode = appMode,
        vibrationEnabled = vibrationEnabled,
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
    dailyLimit: Int = 0,
    appMode: AppMode = AppMode.TRACKING,
    vibrationEnabled: Boolean = true,
    onBack: () -> Unit = {},
) {
    val isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
    val context = LocalContext.current
    val motion = MaterialTheme.motionScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            onEnabledChange(true)
        }
    }

    fun handleToggle(targetState: Boolean) {
        if (targetState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPerm) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onEnabledChange(true)
            }
        } else {
            onEnabledChange(targetState)
        }
    }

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

            SettingsSwitchRow(
                title = stringResource(R.string.settings_ongoing_notification_title),
                supporting = if (enabled) {
                    stringResource(
                        R.string.notification_status_enabled_format,
                        stringResource(
                            if (lowPriority) {
                                R.string.notification_priority_low
                            } else {
                                R.string.notification_priority_default
                            },
                        ),
                    )
                } else {
                    stringResource(R.string.notification_status_disabled)
                },
                checked = enabled,
                onCheckedChange = { handleToggle(it) },
                index = 0,
                count = 1,
                icon = Icons.Filled.Notifications,
            )

            AnimatedVisibility(
                visible = enabled,
                enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) + fadeIn(animationSpec = motion.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) + fadeOut(animationSpec = motion.fastEffectsSpec()),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    SettingsSectionHeader(
                        text = stringResource(R.string.notification_preview_title),
                        first = true,
                    )

                    NotificationLivePreviewCard(
                        showTimer = showTimer,
                        showProgress = showProgress,
                        showAddButton = showAddButton,
                        showResistButton = showResistButton,
                        dailyLimit = dailyLimit,
                        isSmokeFreeMode = isSmokeFreeMode,
                    )

                    SettingsSectionHeader(
                        text = stringResource(R.string.notification_priority_label),
                    )

                    SegmentedSelector(
                        options = listOf(true, false),
                        selected = lowPriority,
                        onSelect = onLowPriorityChange,
                        label = {
                            stringResource(
                                if (it) {
                                    R.string.notification_priority_low
                                } else {
                                    R.string.notification_priority_default
                                },
                            )
                        },
                        icon = { if (it) Icons.Filled.NotificationsOff else Icons.Filled.NotificationsActive },
                        vibrationEnabled = vibrationEnabled,
                    )

                    Spacer(modifier = Modifier.height(Spacing.xs))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    ) {
                        val rowCount = if (isSmokeFreeMode) 2 else 4
                        SettingsSwitchRow(
                            title = stringResource(R.string.notification_show_timer),
                            checked = showTimer,
                            onCheckedChange = onShowTimerChange,
                            index = 0,
                            count = rowCount,
                        )
                        if (!isSmokeFreeMode) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.notification_show_progress),
                                checked = showProgress,
                                onCheckedChange = onShowProgressChange,
                                index = 1,
                                count = rowCount,
                            )
                            SettingsSwitchRow(
                                title = stringResource(R.string.notification_show_add_button),
                                checked = showAddButton,
                                onCheckedChange = onShowAddButtonChange,
                                index = 2,
                                count = rowCount,
                            )
                        }
                        SettingsSwitchRow(
                            title = stringResource(R.string.notification_show_resist_button),
                            checked = showResistButton,
                            onCheckedChange = onShowResistButtonChange,
                            index = if (isSmokeFreeMode) 1 else 3,
                            count = rowCount,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationLivePreviewCard(
    showTimer: Boolean,
    showProgress: Boolean,
    showAddButton: Boolean,
    showResistButton: Boolean,
    dailyLimit: Int,
    isSmokeFreeMode: Boolean = false,
) {
    val sampleSmoked = if (dailyLimit > 0) (dailyLimit * 0.4f).roundToInt().coerceAtLeast(4) else 4
    val sampleLimit = if (dailyLimit > 0) dailyLimit else 10
    val samplePercent = if (sampleLimit > 0) (sampleSmoked.toFloat() / sampleLimit * 100f).roundToInt() else 40

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(
                                    id = if (isSmokeFreeMode) R.drawable.ic_shield else R.drawable.ic_cigarettebase,
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.notification_title_app_name),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                    Text(
                        text = if (showTimer) {
                            stringResource(R.string.notification_preview_timer_sample)
                        } else {
                            stringResource(R.string.widget_just_now)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }

            val previewBody = if (isSmokeFreeMode) {
                stringResource(R.string.notification_content_smoke_free, 2)
            } else {
                val contentText = if (showProgress && sampleLimit > 0) {
                    stringResource(R.string.notification_content_with_limit, sampleSmoked, sampleLimit, samplePercent)
                } else {
                    stringResource(R.string.notification_content_no_limit, sampleSmoked)
                }
                val resistedPart = if (showResistButton) {
                    stringResource(R.string.notification_content_resisted_count, 2)
                } else {
                    ""
                }
                contentText + resistedPart
            }

            Text(
                text = previewBody,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (!isSmokeFreeMode && showProgress && sampleLimit > 0) {
                LinearProgressIndicator(
                    progress = { samplePercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                )
            }

            val showPreviewAdd = !isSmokeFreeMode && showAddButton
            if (showPreviewAdd || showResistButton) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (showPreviewAdd) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.subContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.height(34.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_cigarettebase),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.notification_action_add),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }

                    if (showResistButton) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.subContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.height(34.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_crosscigarette),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.notification_action_resist),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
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
