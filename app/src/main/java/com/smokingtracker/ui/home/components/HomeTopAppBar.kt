package com.smokingtracker.ui.home.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smokingtracker.AchievementsManager
import com.smokingtracker.R
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopAppBar(
    unlockedAchievements: Set<String>,
    achievementsManager: AchievementsManager,
    onNavigateToAchievements: () -> Unit,
    modifier: Modifier = Modifier
) {
    CenterAlignedTopAppBar(
        modifier = modifier,
        title = { Text(stringResource(R.string.home_title)) },
        actions = {
            val allAchIds = remember(achievementsManager) {
                achievementsManager.achievementsList.map { it.id }.toSet()
            }
            val validUnlockedCount = remember(unlockedAchievements, allAchIds) {
                unlockedAchievements.count { it in allAchIds }
            }
            FilledTonalButton(
                onClick = onNavigateToAchievements,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                modifier = Modifier.padding(end = Spacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = stringResource(R.string.settings_achievements),
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Text(
                    text = "$validUnlockedCount/${allAchIds.size}",
                    modifier = Modifier.padding(start = ButtonDefaults.IconSpacing)
                )
            }
        }
    )
}
