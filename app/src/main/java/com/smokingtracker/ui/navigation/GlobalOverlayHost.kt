package com.smokingtracker.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.AchievementsViewModel
import com.smokingtracker.MainViewModel
import com.smokingtracker.UpdateCheckState
import com.smokingtracker.ui.components.AchievementUnlockBanner
import com.smokingtracker.ui.components.ProactiveSupportBottomSheet
import com.smokingtracker.ui.components.SupportBottomSheet
import com.smokingtracker.ui.components.UpdateDialog
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.delay

private const val ACHIEVEMENT_BANNER_AUTO_DISMISS_MS = 4_000L
private const val PROACTIVE_SUPPORT_DELAY_MS = 1_500L

@Composable
fun BoxScope.GlobalOverlayHost(
    mainViewModel: MainViewModel,
    achievementsViewModel: AchievementsViewModel,
    canShowAchievementOverlay: Boolean,
    canShowProactiveSupport: Boolean = false,
    vibrationEnabled: Boolean,
    onOpenAchievement: (String) -> Unit,
) {
    val isUpdateVisible = UpdateOverlay(viewModel = mainViewModel)

    val hasPendingAchievements = AchievementOverlay(
        achievementsViewModel = achievementsViewModel,
        canShow = canShowAchievementOverlay,
        vibrationEnabled = vibrationEnabled,
        onOpenAchievement = onOpenAchievement,
        modifier = Modifier.align(Alignment.TopCenter),
    )

    ProactiveSupportOverlay(
        mainViewModel = mainViewModel,
        canShow = canShowProactiveSupport && !isUpdateVisible && !hasPendingAchievements,
        vibrationEnabled = vibrationEnabled,
    )
}

@Composable
fun GlobalOverlayHost(
    mainViewModel: MainViewModel,
    achievementsViewModel: AchievementsViewModel,
    canShowAchievementOverlay: Boolean,
    canShowProactiveSupport: Boolean = false,
    vibrationEnabled: Boolean,
    onOpenAchievement: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        GlobalOverlayHost(
            mainViewModel = mainViewModel,
            achievementsViewModel = achievementsViewModel,
            canShowAchievementOverlay = canShowAchievementOverlay,
            canShowProactiveSupport = canShowProactiveSupport,
            vibrationEnabled = vibrationEnabled,
            onOpenAchievement = onOpenAchievement,
        )
    }
}

@Composable
private fun UpdateOverlay(
    viewModel: MainViewModel,
): Boolean {
    val checkUpdatesOnStart by viewModel.checkUpdatesOnStart.collectAsStateWithLifecycle()
    val updateCheckState by viewModel.updateCheckState.collectAsStateWithLifecycle()
    var updateDialogDismissed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(checkUpdatesOnStart) {
        if (checkUpdatesOnStart) {
            viewModel.checkForUpdates(isManual = false)
        }
    }

    LaunchedEffect(updateCheckState) {
        if (updateCheckState is UpdateCheckState.NewUpdate) {
            updateDialogDismissed = false
        }
    }

    val activeRelease = (updateCheckState as? UpdateCheckState.NewUpdate)?.release
    val isVisible = !updateDialogDismissed && activeRelease != null
    if (isVisible) {
        UpdateDialog(
            release = activeRelease,
            onDismissRequest = {
                updateDialogDismissed = true
                viewModel.resetUpdateCheckState()
            },
        )
    }
    return isVisible
}

@Composable
private fun AchievementOverlay(
    achievementsViewModel: AchievementsViewModel,
    canShow: Boolean,
    vibrationEnabled: Boolean,
    onOpenAchievement: (String) -> Unit,
    modifier: Modifier = Modifier,
): Boolean {
    val queue by achievementsViewModel.pendingAchievementQueue.collectAsStateWithLifecycle()
    val visibleAchievement = if (canShow) queue.firstOrNull() else null
    val remainingCount = (queue.size - 1).coerceAtLeast(0)

    val haptic = LocalHapticFeedback.current
    var wasShowing by remember { mutableStateOf(false) }
    LaunchedEffect(visibleAchievement != null) {
        val isShowing = visibleAchievement != null
        if (isShowing && !wasShowing) {
            HapticFeedbackHelper.performSuccess(
                isVibrationEnabled = vibrationEnabled,
                haptic = haptic,
            )
        }
        wasShowing = isShowing
    }

    var dragOffsetPx by remember(visibleAchievement?.id) { mutableFloatStateOf(0f) }
    var isDragging by remember(visibleAchievement?.id) { mutableStateOf(false) }
    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 48.dp.toPx() } }
    val maxDownPx = remember(density) { with(density) { 12.dp.toPx() } }
    val motion = MaterialTheme.motionScheme

    val animatedOffsetPx by animateFloatAsState(
        targetValue = if (isDragging) dragOffsetPx else 0f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "AchievementBannerOffset",
    )

    LaunchedEffect(visibleAchievement?.id, isDragging) {
        if (visibleAchievement != null && !isDragging) {
            delay(ACHIEVEMENT_BANNER_AUTO_DISMISS_MS)
            achievementsViewModel.dismissAchievementPopup()
        }
    }

    AnimatedContent(
        targetState = visibleAchievement,
        contentKey = { it?.id },
        modifier = modifier
            .windowInsetsPadding(
                WindowInsets.statusBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .padding(top = Spacing.sm, start = Spacing.lg, end = Spacing.lg),
        transitionSpec = {
            if (targetState != null) {
                (slideInVertically(motion.defaultSpatialSpec()) { -it } +
                    fadeIn(motion.defaultEffectsSpec()) +
                    scaleIn(initialScale = 0.94f, animationSpec = motion.defaultSpatialSpec())) togetherWith
                    (slideOutVertically(motion.fastSpatialSpec()) { -it } +
                        fadeOut(motion.fastEffectsSpec()))
            } else {
                fadeIn(motion.fastEffectsSpec()) togetherWith
                    (slideOutVertically(motion.fastSpatialSpec()) { -it } +
                        fadeOut(motion.fastEffectsSpec()))
            }
        },
        label = "AchievementBannerTransition",
    ) { achievement ->
        if (achievement != null) {
            AchievementUnlockBanner(
                achievement = achievement,
                remainingCount = remainingCount,
                onOpen = {
                    achievementsViewModel.clearAchievementPopupQueue()
                    onOpenAchievement(achievement.id)
                },
                onDismiss = {
                    achievementsViewModel.dismissAchievementPopup()
                },
                modifier = Modifier
                    .graphicsLayer {
                        translationY = animatedOffsetPx
                    }
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            isDragging = true
                            val next = if (delta > 0f && dragOffsetPx >= 0f) {
                                dragOffsetPx + delta * 0.2f
                            } else {
                                dragOffsetPx + delta
                            }
                            dragOffsetPx = next.coerceAtMost(maxDownPx)
                        },
                        onDragStopped = {
                            if (dragOffsetPx < -dismissThresholdPx) {
                                achievementsViewModel.dismissAchievementPopup()
                            }
                            dragOffsetPx = 0f
                            isDragging = false
                        },
                    ),
            )
        }
    }
    return queue.isNotEmpty()
}

@Composable
private fun ProactiveSupportOverlay(
    mainViewModel: MainViewModel,
    canShow: Boolean,
    vibrationEnabled: Boolean,
) {
    val promptState by mainViewModel.proactiveSupportPrompt.collectAsStateWithLifecycle()
    var showSupportBottomSheet by rememberSaveable { mutableStateOf(false) }
    val locale = LocalLocale.current.platformLocale

    LaunchedEffect(canShow) {
        if (canShow) {
            delay(PROACTIVE_SUPPORT_DELAY_MS)
            mainViewModel.evaluateProactiveSupportPromptIfNeeded()
        }
    }

    val activePrompt = promptState
    if (activePrompt != null && canShow && !showSupportBottomSheet) {
        val symbol = remember(activePrompt.currency) { currencySymbol(activePrompt.currency) }
        val formattedSaved = remember(activePrompt.totalMoneySaved, symbol, locale) {
            com.smokingtracker.util.CurrencyFormatter.formatMoney(activePrompt.totalMoneySaved, symbol, locale, decimals = 0)
        }
        ProactiveSupportBottomSheet(
            headlineKind = activePrompt.headlineKind,
            moneySavedFormatted = formattedSaved,
            activeDays = activePrompt.activeDays,
            onSupportClick = {
                mainViewModel.snoozeSupportPrompt()
                showSupportBottomSheet = true
            },
            onSnooze = mainViewModel::snoozeSupportPrompt,
            onNeverShow = mainViewModel::optOutSupportPrompt,
        )
    }

    if (showSupportBottomSheet) {
        SupportBottomSheet(
            onDismissRequest = { showSupportBottomSheet = false },
            vibrationEnabled = vibrationEnabled,
            onSupportEngaged = mainViewModel::optOutSupportPrompt,
        )
    }
}
