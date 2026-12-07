package com.smokingtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.QuickAddWidgetAction
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.widget.WidgetFeatureBadges
import com.smokingtracker.ui.widget.WidgetOption
import com.smokingtracker.ui.widget.WidgetPreviewCard
import com.smokingtracker.widget.WidgetPinningHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetSettingsBottomSheet(
    widgetShowResistButton: Boolean = true,
    onWidgetShowResistButtonChange: (Boolean) -> Unit = {},
    quickAddWidgetAction: QuickAddWidgetAction = QuickAddWidgetAction.LOG_SMOKE,
    onQuickAddWidgetActionChange: (QuickAddWidgetAction) -> Unit = {},
    appMode: AppMode = AppMode.TRACKING,
    dailyLimit: Int = 0,
    vibrationEnabled: Boolean = true,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var selectedOption by rememberSaveable { mutableStateOf(WidgetOption.TIMER_3X1) }

    AppBottomSheet(
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_widgets_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_widgets_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SegmentedSelector(
                options = listOf(WidgetOption.TIMER_3X1, WidgetOption.QUICK_ADD_1X1),
                selected = selectedOption,
                onSelect = { selectedOption = it },
                label = {
                    stringResource(if (it == WidgetOption.TIMER_3X1) R.string.widget_tab_timer else R.string.widget_tab_quick_add)
                },
                icon = { if (it == WidgetOption.TIMER_3X1) Icons.Default.Timer else Icons.Default.TouchApp },
                vibrationEnabled = vibrationEnabled,
            )

            WidgetPreviewCard(
                selectedOption = selectedOption,
                widgetShowResistButton = widgetShowResistButton,
                dailyLimit = dailyLimit,
                quickAddWidgetAction = quickAddWidgetAction,
                isSmokeFreeMode = appMode == AppMode.SMOKE_FREE
            )

            WidgetFeatureBadges(selectedOption = selectedOption)

            if (selectedOption == WidgetOption.TIMER_3X1) {
                if (appMode == AppMode.TRACKING) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.widget_show_resist_button_title),
                        supporting = stringResource(R.string.widget_show_resist_button_desc),
                        checked = widgetShowResistButton,
                        onCheckedChange = {
                            HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                            onWidgetShowResistButtonChange(it)
                        },
                        index = 0,
                        count = 1,
                        icon = Icons.Filled.Security
                    )
                }
            } else {
                val isResistSelected = quickAddWidgetAction == QuickAddWidgetAction.LOG_RESIST
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.widget_quick_action_selector_label),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    SegmentedSelector(
                        options = listOf(QuickAddWidgetAction.LOG_SMOKE, QuickAddWidgetAction.LOG_RESIST),
                        selected = quickAddWidgetAction,
                        onSelect = onQuickAddWidgetActionChange,
                        label = {
                            stringResource(
                                if (it == QuickAddWidgetAction.LOG_RESIST) {
                                    R.string.widget_quick_action_resist
                                } else {
                                    R.string.widget_quick_action_smoke
                                }
                            )
                        },
                        icon = {
                            if (it == QuickAddWidgetAction.LOG_RESIST) {
                                Icons.Filled.Security
                            } else {
                                Icons.Filled.SmokingRooms
                            }
                        },
                        vibrationEnabled = vibrationEnabled,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isResistSelected) Icons.Filled.Security else Icons.Filled.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (isResistSelected) R.string.widget_quick_action_resist else R.string.widget_quick_add_title
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                if (isResistSelected) R.string.widget_quick_resist_info_text else R.string.widget_quick_add_info_text
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val dispatched = when (selectedOption) {
                        WidgetOption.TIMER_3X1 -> WidgetPinningHelper.requestPinTimerWidget(context)
                        WidgetOption.QUICK_ADD_1X1 -> WidgetPinningHelper.requestPinQuickAddWidget(context)
                    }
                    if (dispatched) {
                        HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.widget_add_to_home_screen),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 2.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
                Text(
                    text = stringResource(R.string.widget_pin_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    lineHeight = 16.sp
                )
            }
        }
    }
}
