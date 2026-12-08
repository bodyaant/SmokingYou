package com.smokingtracker.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyLimitBottomSheet(
    dailyLimit: Int,
    taperingPlanEnabled: Boolean = false,
    taperingIntervalDays: Int = TaperingCalculator.DEFAULT_INTERVAL_DAYS,
    showLimitOnGraph: Boolean = true,
    onSetDailyLimit: (Int) -> Unit,
    onSetTaperingPlanSettings: (Boolean, Int) -> Unit = { _, _ -> },
    onSetShowLimitOnGraph: (Boolean) -> Unit = {},
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentLocale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme

    var limitEnabled by rememberSaveable { mutableStateOf(dailyLimit > 0) }
    var limitValue by rememberSaveable {
        mutableIntStateOf(if (dailyLimit > 0) dailyLimit else TaperingCalculator.DEFAULT_DAILY_LIMIT)
    }
    var taperingEnabled by rememberSaveable { mutableStateOf(taperingPlanEnabled && dailyLimit > 0) }
    var taperingInterval by rememberSaveable {
        mutableIntStateOf(
            if (taperingIntervalDays in TaperingCalculator.MIN_INTERVAL_DAYS..TaperingCalculator.MAX_INTERVAL_DAYS) {
                taperingIntervalDays
            } else {
                TaperingCalculator.DEFAULT_INTERVAL_DAYS
            }
        )
    }
    var limitOnGraphEnabled by rememberSaveable { mutableStateOf(showLimitOnGraph) }

    val savedStr = stringResource(R.string.settings_saved)

    AppBottomSheet(
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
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
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_daily_limit),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.daily_limit_bottom_sheet_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SettingsSwitchRow(
                title = stringResource(R.string.daily_limit_switch_label),
                supporting = if (limitEnabled) {
                    stringResource(R.string.daily_limit_active_subtitle, limitValue)
                } else {
                    stringResource(R.string.daily_limit_off_subtitle)
                },
                checked = limitEnabled,
                onCheckedChange = {
                    HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                    limitEnabled = it
                },
                index = 0,
                count = 1
            )

            AnimatedVisibility(
                visible = limitEnabled,
                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    DailyLimitCounterCard(
                        limitValue = limitValue,
                        onLimitChanged = { limitValue = it },
                        vibrationEnabled = vibrationEnabled,
                        haptic = haptic,
                        context = context
                    )

                    DailyLimitPresetsRow(
                        currentLimit = limitValue,
                        onPresetSelected = { limitValue = it },
                        vibrationEnabled = vibrationEnabled
                    )

                    SettingsSwitchRow(
                        title = stringResource(R.string.graph_setting_show_limit),
                        supporting = stringResource(R.string.graph_setting_show_limit_desc),
                        checked = limitOnGraphEnabled,
                        onCheckedChange = {
                            HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                            limitOnGraphEnabled = it
                        },
                        index = 0,
                        count = 1,
                        icon = Icons.Filled.BarChart
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.tapering_plan_dialog_title),
                            supporting = if (taperingEnabled) {
                                stringResource(R.string.tapering_plan_subtitle_active, taperingInterval)
                            } else {
                                stringResource(R.string.tapering_plan_subtitle_off)
                            },
                            checked = taperingEnabled,
                            onCheckedChange = {
                                HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                                taperingEnabled = it
                            },
                            index = 0,
                            count = 1,
                            icon = Icons.AutoMirrored.Filled.TrendingDown
                        )

                        AnimatedVisibility(
                            visible = taperingEnabled,
                            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                        ) {
                            // No wrapping card: the sheet is the container, preview blocks sit one level deep.
                            Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = Spacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                                ) {
                                    TaperingIntervalSelector(
                                        taperingInterval = taperingInterval,
                                        onIntervalChanged = { taperingInterval = it },
                                        vibrationEnabled = vibrationEnabled,
                                        haptic = haptic,
                                        context = context
                                    )

                                    val taperingPlan = remember(limitValue, taperingInterval, currentLocale) {
                                        TaperingCalculator.calculatePlan(
                                            initialLimit = limitValue,
                                            intervalDays = taperingInterval,
                                            locale = currentLocale
                                        )
                                    }

                                    TaperingChartPreview(plan = taperingPlan)
                                }
                        }
                    }

                    SheetHint(stringResource(R.string.daily_limit_info_hint))
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xs))

            Button(
                onClick = {
                    val finalLimit = if (limitEnabled) limitValue else 0
                    val finalTapering = limitEnabled && taperingEnabled
                    HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                    onSetDailyLimit(finalLimit)
                    onSetTaperingPlanSettings(finalTapering, taperingInterval)
                    onSetShowLimitOnGraph(limitOnGraphEnabled)
                    Toast.makeText(context, savedStr, Toast.LENGTH_SHORT).show()
                    onDismissRequest()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(text = stringResource(R.string.pack_save_button))
            }
        }
    }
}
