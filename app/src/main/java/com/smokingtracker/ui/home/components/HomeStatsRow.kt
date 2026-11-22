package com.smokingtracker.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smokingtracker.R
import com.smokingtracker.ui.theme.Spacing

@Composable
fun HomeStatsRow(
    dailyCount: Int,
    weeklyCount: Int,
    monthlyCount: Int,
    vibrationEnabled: Boolean = true,
    onNavigateToGraphs: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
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
