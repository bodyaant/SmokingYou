package com.smokingtracker.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smokingtracker.data.AppMode
import com.smokingtracker.ui.home.models.HomeUiState
import com.smokingtracker.ui.theme.Spacing

@Composable
internal fun HomeHeroCard(
    uiState: HomeUiState,
    heroTimestamp: Long?,
    selectedDateSmokedCount: Int,
    isViewingToday: Boolean,
    winterDecorActive: Boolean,
    vibrationEnabled: Boolean,
    onMilestoneClick: () -> Unit,
    onMilestoneReached: () -> Unit,
    onOpenDailyLimit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSmokeFreeMode = uiState.appMode == AppMode.SMOKE_FREE

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                HeroTimerSection(
                    lastEntryTimestamp = heroTimestamp,
                    isSmokeFreeMode = isSmokeFreeMode,
                    unlockedAchievements = uiState.unlockedAchievements,
                    showMilestone = uiState.showTimerMilestone,
                    vibrationEnabled = vibrationEnabled,
                    onMilestoneClick = onMilestoneClick,
                    onMilestoneReached = onMilestoneReached,
                )
                if (!isSmokeFreeMode) {
                    HomeDailyLimitSection(
                        currentCount = selectedDateSmokedCount,
                        dailyLimit = uiState.dailyLimit,
                    )
                    HomePacingSection(
                        entries = uiState.smokingEntries,
                        dailyLimit = uiState.dailyLimit,
                        appMode = uiState.appMode,
                        pacingTimerEnabled = uiState.pacingTimerEnabled,
                        wakingSchedule = uiState.wakingSchedule,
                        isViewingToday = isViewingToday,
                        onOpenSettings = onOpenDailyLimit,
                    )
                }
            }
            if (winterDecorActive) {
                WinterCardSnowRim(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(12.dp),
                )
            }
        }
    }
}
