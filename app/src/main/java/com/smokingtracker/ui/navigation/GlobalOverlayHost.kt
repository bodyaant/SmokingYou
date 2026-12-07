package com.smokingtracker.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.AchievementsViewModel
import com.smokingtracker.MainViewModel
import com.smokingtracker.UpdateCheckState
import com.smokingtracker.ui.AchievementUnlockDialog
import com.smokingtracker.ui.components.UpdateDialog

@Composable
fun BoxScope.GlobalOverlayHost(
    mainViewModel: MainViewModel,
    achievementsViewModel: AchievementsViewModel,
    canShowAchievementOverlay: Boolean,
    vibrationEnabled: Boolean,
    onNavigateToAchievements: () -> Unit,
) {
    UpdateOverlay(viewModel = mainViewModel)

    AchievementOverlay(
        achievementsViewModel = achievementsViewModel,
        canShow = canShowAchievementOverlay,
        vibrationEnabled = vibrationEnabled,
        onNavigateToAchievements = onNavigateToAchievements,
    )
}

@Composable
fun GlobalOverlayHost(
    mainViewModel: MainViewModel,
    achievementsViewModel: AchievementsViewModel,
    canShowAchievementOverlay: Boolean,
    vibrationEnabled: Boolean,
    onNavigateToAchievements: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        GlobalOverlayHost(
            mainViewModel = mainViewModel,
            achievementsViewModel = achievementsViewModel,
            canShowAchievementOverlay = canShowAchievementOverlay,
            vibrationEnabled = vibrationEnabled,
            onNavigateToAchievements = onNavigateToAchievements,
        )
    }
}

@Composable
private fun UpdateOverlay(
    viewModel: MainViewModel,
) {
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
    if (!updateDialogDismissed && activeRelease != null) {
        UpdateDialog(
            release = activeRelease,
            onDismissRequest = {
                updateDialogDismissed = true
                viewModel.resetUpdateCheckState()
            },
        )
    }
}

@Composable
private fun AchievementOverlay(
    achievementsViewModel: AchievementsViewModel,
    canShow: Boolean,
    vibrationEnabled: Boolean,
    onNavigateToAchievements: () -> Unit,
) {
    val pendingAchievementPopup by achievementsViewModel.pendingAchievementPopup.collectAsStateWithLifecycle()

    if (canShow) {
        pendingAchievementPopup?.let { achievement ->
            AchievementUnlockDialog(
                achievement = achievement,
                vibrationEnabled = vibrationEnabled,
                onDismiss = { achievementsViewModel.dismissAchievementPopup() },
                onNavigateToAchievements = {
                    achievementsViewModel.clearAchievementPopupQueue()
                    onNavigateToAchievements()
                },
            )
        }
    }
}
