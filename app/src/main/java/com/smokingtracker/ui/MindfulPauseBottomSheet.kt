package com.smokingtracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import com.smokingtracker.R
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.MindfulBreathPhase
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MindfulPauseContent(
    selectedTrigger: String?,
    activeTriggers: List<TriggerItem> = emptyList(),
    vibrationEnabled: Boolean = LocalVibrationEnabled.current,
    onDismiss: () -> Unit,
    onSuccess: (String?) -> Unit,
    onFailure: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isInspectionMode = LocalInspectionMode.current

    var chosenTrigger by rememberSaveable(selectedTrigger) { mutableStateOf(selectedTrigger) }

    var totalSeconds by rememberSaveable { mutableIntStateOf(15) }
    var secondsRemaining by rememberSaveable { mutableIntStateOf(15) }
    var elapsedTimeMs by rememberSaveable { mutableLongStateOf(0L) }
    var isTimerRunning by rememberSaveable { mutableStateOf(true) }
    var isTimerFinished by rememberSaveable { mutableStateOf(false) }
    var isActionHandled by rememberSaveable { mutableStateOf(false) }
    var isResumed by remember { mutableStateOf(true) }
    var resumeBreathToken by remember { mutableIntStateOf(0) }
    var lastHandledResumeToken by remember { mutableIntStateOf(0) }

    val motivationalTips = remember {
        listOf(
            R.string.mindful_pause_tip_1,
            R.string.mindful_pause_tip_2,
            R.string.mindful_pause_tip_3,
            R.string.mindful_pause_tip_4,
            R.string.mindful_pause_tip_5
        )
    }

    var tipIndex by rememberSaveable { mutableIntStateOf(0) }

    val elapsedSeconds = (totalSeconds - secondsRemaining).coerceAtLeast(0)
    val breathStep = remember(elapsedSeconds) {
        HapticFeedbackHelper.resolveMindfulBreathStep(elapsedSeconds)
    }
    val breathingPhaseText = when (breathStep.phase) {
        MindfulBreathPhase.INHALE -> stringResource(R.string.mindful_pause_breathe_in)
        MindfulBreathPhase.HOLD -> stringResource(R.string.mindful_pause_hold_breath)
        MindfulBreathPhase.EXHALE -> stringResource(R.string.mindful_pause_breathe_out)
    }

    if (!isInspectionMode) {
        LifecycleResumeEffect(Unit) {
            if (!isResumed) {
                isResumed = true
                resumeBreathToken++
            }
            onPauseOrDispose {
                isResumed = false
                HapticFeedbackHelper.cancel(context)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            HapticFeedbackHelper.cancel(context)
        }
    }

    LaunchedEffect(isTimerRunning, isResumed, elapsedSeconds, vibrationEnabled, resumeBreathToken) {
        if (!isTimerRunning || !isResumed || !vibrationEnabled || secondsRemaining <= 0) {
            if (!vibrationEnabled) {
                HapticFeedbackHelper.cancel(context)
            }
            return@LaunchedEffect
        }
        val isResumeTrigger = resumeBreathToken != lastHandledResumeToken
        lastHandledResumeToken = resumeBreathToken
        if (isResumeTrigger && breathStep.stepInPhase > 0) {
            delay(80L)
        }
        HapticFeedbackHelper.performMindfulBreathStep(
            isVibrationEnabled = vibrationEnabled,
            phase = breathStep.phase,
            stepInPhase = breathStep.stepInPhase,
            context = context,
            forceResumeMidPhase = isResumeTrigger,
        )
    }

    LaunchedEffect(isTimerRunning, totalSeconds) {
        if (isTimerRunning) {
            val startTime = System.currentTimeMillis() - elapsedTimeMs
            while (elapsedTimeMs < totalSeconds * 1000L) {
                delay(16L)
                elapsedTimeMs = System.currentTimeMillis() - startTime
                val currentSecondsRemaining = (totalSeconds - (elapsedTimeMs / 1000L)).toInt().coerceAtLeast(0)
                if (currentSecondsRemaining != secondsRemaining) {
                    secondsRemaining = currentSecondsRemaining
                    if (secondsRemaining % 5 == 0 && secondsRemaining > 0) {
                        tipIndex = (tipIndex + 1) % motivationalTips.size
                    }
                }
            }
            elapsedTimeMs = totalSeconds * 1000L
            secondsRemaining = 0
            isTimerRunning = false
            isTimerFinished = true
            HapticFeedbackHelper.cancel(context)
            HapticFeedbackHelper.performMindfulComplete(vibrationEnabled, haptic, context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = stringResource(R.string.mindful_pause_header),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(200.dp)
                .padding(Spacing.lg)
        ) {
            CircularWavyProgressIndicator(
                progress = {
                    val totalMs = (totalSeconds * 1000f).coerceAtLeast(1f)
                    (elapsedTimeMs.toFloat() / totalMs).coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (!isTimerFinished) {
                    Text(
                        text = "$secondsRemaining",
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.mindful_pause_sec),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.md))

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            shape = MaterialTheme.shapes.large
        ) {
            Text(
                text = if (isTimerFinished) stringResource(R.string.mindful_pause_well_done) else breathingPhaseText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
            )
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        Text(
            text = stringResource(motivationalTips[tipIndex]),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
        )

        Spacer(modifier = Modifier.height(Spacing.xl))

        if (!isTimerFinished) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                OutlinedButton(
                    onClick = {
                        totalSeconds += 15
                        secondsRemaining += 15
                        resumeBreathToken++
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreTime,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.mindful_pause_add_15s))
                }

                Button(
                    onClick = {
                        HapticFeedbackHelper.cancel(context)
                        HapticFeedbackHelper.performMindfulComplete(vibrationEnabled, haptic, context)
                        isTimerRunning = false
                        isTimerFinished = true
                        elapsedTimeMs = totalSeconds * 1000L
                        secondsRemaining = 0
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1.2f),
                ) {
                    Text(stringResource(R.string.mindful_pause_already_held))
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                if (activeTriggers.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = stringResource(R.string.edit_reason_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(activeTriggers, key = { it.key }) { item ->
                                val isSelected = chosenTrigger != null && chosenTrigger.equals(item.key, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                        chosenTrigger = if (isSelected) null else item.key
                                    },
                                    label = { Text(resolveTriggerLabel(item.key)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = getTriggerIcon(item.key),
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (!isActionHandled) {
                            isActionHandled = true
                            onSuccess(chosenTrigger)
                        }
                    },
                    enabled = !isActionHandled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = stringResource(R.string.mindful_pause_resisted))
                }

                TextButton(
                    onClick = {
                        if (!isActionHandled) {
                            isActionHandled = true
                            onFailure(chosenTrigger)
                        }
                    },
                    enabled = !isActionHandled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.SmokingRooms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        text = stringResource(R.string.mindful_pause_smoked_after_all),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
