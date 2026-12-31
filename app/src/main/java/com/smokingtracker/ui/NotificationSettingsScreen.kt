package com.smokingtracker.ui

import kotlin.math.roundToInt
import android.Manifest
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.data.AppMode
import com.smokingtracker.notification.NotificationAccessState
import com.smokingtracker.notification.NotificationPermissionHelper
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.findActivity
import com.smokingtracker.ui.theme.subContainer
import com.smokingtracker.util.LocalizedDateTimeFormatter
import org.koin.androidx.compose.koinViewModel
import java.time.LocalTime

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
    val showPacing by viewModel.notificationShowPacing.collectAsStateWithLifecycle()
    val pacingTimerEnabled by viewModel.pacingTimerEnabled.collectAsStateWithLifecycle()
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
        showPacing = showPacing,
        onShowPacingChange = viewModel::updateNotificationShowPacing,
        pacingTimerEnabled = pacingTimerEnabled,
        dailyLimit = dailyLimit,
        appMode = appMode,
        vibrationEnabled = vibrationEnabled,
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
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val motion = MaterialTheme.motionScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var accessState by remember {
        mutableStateOf(
            if (isInspectionMode) {
                NotificationAccessState.GRANTED
            } else {
                NotificationPermissionHelper.checkOngoingNotificationAccess(context, lowPriority)
            }
        )
    }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var pendingEnableAfterSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(lowPriority) {
        if (!isInspectionMode) {
            accessState = NotificationPermissionHelper.checkOngoingNotificationAccess(context, lowPriority)
        }
    }

    if (!isInspectionMode) {
        LifecycleResumeEffect(context, enabled, lowPriority, pendingEnableAfterSettings) {
            val refreshed = NotificationPermissionHelper.checkOngoingNotificationAccess(context, lowPriority)
            accessState = refreshed
            if (pendingEnableAfterSettings) {
                pendingEnableAfterSettings = false
                if (refreshed == NotificationAccessState.GRANTED) {
                    onEnabledChange(true)
                }
            } else if (enabled && refreshed == NotificationAccessState.GRANTED) {
                onRefreshNotification()
            }
            onPauseOrDispose { }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        val updatedAccess = NotificationPermissionHelper.checkOngoingNotificationAccess(context, lowPriority)
        accessState = updatedAccess
        if (updatedAccess == NotificationAccessState.GRANTED) {
            onEnabledChange(true)
        } else if (isGranted && updatedAccess == NotificationAccessState.CHANNEL_DISABLED) {
            pendingEnableAfterSettings = true
            NotificationPermissionHelper.openNotificationSettingsForState(context, updatedAccess, lowPriority)
        }
    }

    fun requestOrOpenNotificationAccess(autoEnableOnReturn: Boolean) {
        val currentAccess = NotificationPermissionHelper.checkOngoingNotificationAccess(context, lowPriority)
        accessState = currentAccess
        when {
            currentAccess == NotificationAccessState.GRANTED -> {
                if (autoEnableOnReturn) {
                    onEnabledChange(true)
                } else {
                    onRefreshNotification()
                }
            }
            currentAccess == NotificationAccessState.RUNTIME_PERMISSION_REQUIRED &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                NotificationPermissionHelper.canShowRuntimePermissionDialog(
                    activity = context.findActivity(),
                    permissionRequestedOnce = permissionRequestedOnce,
                ) -> {
                permissionRequestedOnce = true
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> {
                if (autoEnableOnReturn) {
                    pendingEnableAfterSettings = true
                }
                NotificationPermissionHelper.openNotificationSettingsForState(context, currentAccess, lowPriority)
            }
        }
    }

    fun handleToggle(targetState: Boolean) {
        if (targetState) {
            requestOrOpenNotificationAccess(autoEnableOnReturn = true)
        } else {
            pendingEnableAfterSettings = false
            onEnabledChange(false)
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
                supporting = when {
                    !enabled -> stringResource(R.string.notification_status_disabled)
                    accessState == NotificationAccessState.CHANNEL_DISABLED ->
                        stringResource(R.string.notification_status_channel_disabled)
                    accessState != NotificationAccessState.GRANTED ->
                        stringResource(R.string.notification_status_permission_required)
                    else -> stringResource(
                        R.string.notification_status_enabled_format,
                        stringResource(
                            if (lowPriority) {
                                R.string.notification_priority_low
                            } else {
                                R.string.notification_priority_default
                            },
                        ),
                    )
                },
                checked = enabled,
                onCheckedChange = { handleToggle(it) },
                index = 0,
                count = 1,
                icon = Icons.Filled.Notifications,
            )

            AnimatedVisibility(
                visible = enabled && accessState != NotificationAccessState.GRANTED,
                enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) + fadeIn(animationSpec = motion.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) + fadeOut(animationSpec = motion.fastEffectsSpec()),
            ) {
                val isChannelDisabled = accessState == NotificationAccessState.CHANNEL_DISABLED
                val canLaunchRuntimeDialog =
                    accessState == NotificationAccessState.RUNTIME_PERMISSION_REQUIRED &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        NotificationPermissionHelper.canShowRuntimePermissionDialog(
                            activity = context.findActivity(),
                            permissionRequestedOnce = permissionRequestedOnce,
                        )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.largeIncreased,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = stringResource(
                                    if (isChannelDisabled) {
                                        R.string.notification_channel_banner_title
                                    } else {
                                        R.string.notification_permission_banner_title
                                    },
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        Text(
                            text = stringResource(
                                if (isChannelDisabled) {
                                    R.string.notification_channel_banner_desc
                                } else {
                                    R.string.notification_permission_banner_desc
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Button(
                            onClick = { requestOrOpenNotificationAccess(autoEnableOnReturn = false) },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text(
                                text = stringResource(
                                    if (canLaunchRuntimeDialog) {
                                        R.string.onboarding_notif_allow
                                    } else {
                                        R.string.notification_open_settings
                                    },
                                ),
                            )
                        }
                    }
                }
            }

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
                        showPacing = showPacing,
                        pacingTimerEnabled = pacingTimerEnabled,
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

                    val showPacingToggle = !isSmokeFreeMode && pacingTimerEnabled && dailyLimit > 0
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    ) {
                        val rowCount = when {
                            isSmokeFreeMode -> 2
                            showPacingToggle -> 5
                            else -> 4
                        }
                        SettingsSwitchRow(
                            title = stringResource(R.string.notification_show_timer),
                            checked = showTimer,
                            onCheckedChange = onShowTimerChange,
                            index = 0,
                            count = rowCount,
                        )
                        if (showPacingToggle) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.notification_show_pacing),
                                supporting = stringResource(R.string.notification_show_pacing_desc),
                                checked = showPacing,
                                onCheckedChange = onShowPacingChange,
                                index = 1,
                                count = rowCount,
                            )
                        }
                        if (!isSmokeFreeMode) {
                            val offset = if (showPacingToggle) 1 else 0
                            SettingsSwitchRow(
                                title = stringResource(R.string.notification_show_progress),
                                checked = showProgress,
                                onCheckedChange = onShowProgressChange,
                                index = 1 + offset,
                                count = rowCount,
                            )
                            SettingsSwitchRow(
                                title = stringResource(R.string.notification_show_add_button),
                                checked = showAddButton,
                                onCheckedChange = onShowAddButtonChange,
                                index = 2 + offset,
                                count = rowCount,
                            )
                        }
                        SettingsSwitchRow(
                            title = stringResource(R.string.notification_show_resist_button),
                            checked = showResistButton,
                            onCheckedChange = onShowResistButtonChange,
                            index = rowCount - 1,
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
    showPacing: Boolean = true,
    pacingTimerEnabled: Boolean = false,
    dailyLimit: Int,
    isSmokeFreeMode: Boolean = false,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
    val showPacingPreview = !isSmokeFreeMode && pacingTimerEnabled && showPacing && dailyLimit > 0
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
                        text = when {
                            showPacingPreview -> stringResource(R.string.notification_preview_pacing_sample)
                            showTimer -> stringResource(R.string.notification_preview_timer_sample)
                            else -> stringResource(R.string.widget_just_now)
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
                val pacingPart = if (showPacingPreview) {
                    val sampleTime = remember(locale, is24Hour) {
                        LocalizedDateTimeFormatter.formatLocalTime(LocalTime.of(15, 30), locale, is24Hour)
                    }
                    " • " + stringResource(R.string.pacing_notif_next_at, sampleTime)
                } else {
                    ""
                }
                val resistedPart = if (showResistButton) {
                    stringResource(R.string.notification_content_resisted_count, 2)
                } else {
                    ""
                }
                contentText + pacingPart + resistedPart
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
