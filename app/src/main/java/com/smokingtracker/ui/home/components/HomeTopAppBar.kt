package com.smokingtracker.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smokingtracker.AchievementsManager
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeTopAppBar(
    unlockedAchievements: Set<String>,
    achievementsManager: AchievementsManager,
    onNavigateToAchievements: () -> Unit,
    modifier: Modifier = Modifier,
    appMode: AppMode = AppMode.TRACKING,
    winterDecorActive: Boolean = false,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        if (winterDecorActive) {
            WinterHeaderSnowfall(modifier = Modifier.matchParentSize())
        }
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
            ),
            // Brand header like Google apps with a navbar: logo + app name, larger than the default titleLarge.
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = MaterialShapes.Cookie12Sided.toShape(),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = null
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            },
            actions = {
                val availableAchIds = remember(achievementsManager) {
                    achievementsManager.achievementsList
                        .asSequence()
                        .map { it.id }
                        .toSet()
                }
                val validUnlockedCount = remember(unlockedAchievements, availableAchIds) {
                    unlockedAchievements.count { it in availableAchIds }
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
                        text = "$validUnlockedCount/${availableAchIds.size}",
                        modifier = Modifier.padding(start = ButtonDefaults.IconSpacing)
                    )
                }
            }
        )
    }
}
