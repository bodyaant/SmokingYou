package com.smokingtracker.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.theme.Spacing

@Composable
fun HomeStatsRow(
    dailyCount: Int,
    weeklyCount: Int,
    monthlyCount: Int,
    onNavigateToGraphs: (String) -> Unit,
    modifier: Modifier = Modifier,
    isSmokeFreeMode: Boolean = false,
    vibrationEnabled: Boolean = true
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (isSmokeFreeMode) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = Spacing.xs),
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(Spacing.xs))
                Text(
                    text = stringResource(R.string.home_stats_resisted_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            StatItem(
                label = stringResource(R.string.stat_daily),
                value = dailyCount.toString(),
                onClick = { onNavigateToGraphs("daily") },
                vibrationEnabled = vibrationEnabled,
                modifier = Modifier.weight(1f)
            )
            StatItem(
                label = stringResource(R.string.stat_weekly),
                value = weeklyCount.toString(),
                onClick = { onNavigateToGraphs("weekly") },
                vibrationEnabled = vibrationEnabled,
                modifier = Modifier.weight(1f)
            )
            StatItem(
                label = stringResource(R.string.stat_monthly),
                value = monthlyCount.toString(),
                onClick = { onNavigateToGraphs("monthly") },
                vibrationEnabled = vibrationEnabled,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
