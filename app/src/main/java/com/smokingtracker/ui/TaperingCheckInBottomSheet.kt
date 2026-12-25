package com.smokingtracker.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.statistics.TaperingComplianceResult
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.AppSheetContent
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaperingCheckInBottomSheet(
    currentLimit: Int,
    intervalDays: Int = 7,
    compliance: TaperingComplianceResult? = null,
    onReduceLimit: () -> Unit,
    onKeepLimit: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    vibrationEnabled: Boolean = true
) {
    AppBottomSheet(
        onDismissRequest = onDismiss
    ) {
        TaperingCheckInSheetBody(
            currentLimit = currentLimit,
            intervalDays = intervalDays,
            compliance = compliance,
            onReduceLimit = onReduceLimit,
            onKeepLimit = onKeepLimit,
            onSnooze = onSnooze,
            vibrationEnabled = vibrationEnabled
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TaperingCheckInSheetBody(
    currentLimit: Int,
    intervalDays: Int,
    compliance: TaperingComplianceResult? = null,
    onReduceLimit: () -> Unit,
    onKeepLimit: () -> Unit,
    onSnooze: () -> Unit,
    vibrationEnabled: Boolean
) {
    val newLimit = (currentLimit - 1).coerceAtLeast(0)
    val isTransitionToSmokeFree = newLimit == 0
    val isSuccess = compliance?.isSuccess ?: true
    var actionTaken by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        Surface(
            shape = if (isSuccess) MaterialShapes.Sunny.toShape() else CircleShape,
            color = if (isSuccess) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = if (isSuccess) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isSuccess) Icons.Filled.EmojiEvents else Icons.Filled.Info,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = stringResource(
                    when {
                        !isSuccess -> R.string.tapering_checkin_retry_title
                        isTransitionToSmokeFree -> R.string.tapering_checkin_final_title
                        else -> R.string.tapering_checkin_celebration_title
                    }
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )

            val descriptionText = when {
                compliance != null && !compliance.isSuccess ->
                    stringResource(
                        R.string.tapering_checkin_retry_desc,
                        compliance.daysEvaluated,
                        currentLimit,
                        compliance.daysInLimit,
                        compliance.adherencePercent,
                    )
                isTransitionToSmokeFree && intervalDays == 7 ->
                    stringResource(R.string.tapering_checkin_final_desc)
                isTransitionToSmokeFree ->
                    pluralStringResource(
                        R.plurals.tapering_checkin_final_desc_days,
                        intervalDays,
                        intervalDays
                    )
                intervalDays == 7 ->
                    pluralStringResource(R.plurals.tapering_checkin_desc, currentLimit, currentLimit)
                else ->
                    pluralStringResource(
                        R.plurals.tapering_checkin_desc_days,
                        intervalDays,
                        intervalDays,
                        currentLimit
                    )
            }

            Text(
                text = descriptionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (compliance != null && compliance.daysEvaluated > 0) {
                Surface(
                    shape = CircleShape,
                    color = if (isSuccess) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = if (isSuccess) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(top = Spacing.xs)
                ) {
                    Text(
                        text = stringResource(
                            R.string.tapering_checkin_adherence_badge,
                            compliance.daysInLimit,
                            compliance.daysEvaluated,
                            compliance.adherencePercent,
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                    )
                }
            }
        }

        TaperingLimitComparison(
            currentLimit = currentLimit,
            newLimit = newLimit
        )

        SheetHint(
            text = stringResource(
                if (isTransitionToSmokeFree) {
                    R.string.tapering_checkin_final_hint
                } else {
                    R.string.tapering_checkin_savings_hint
                }
            )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            val primaryButtonHeight = ButtonDefaults.MediumContainerHeight
            if (isSuccess) {
                Button(
                    onClick = {
                        if (!actionTaken) {
                            actionTaken = true
                            HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
                            onReduceLimit()
                        }
                    },
                    shapes = ButtonDefaults.shapesFor(primaryButtonHeight),
                    enabled = !actionTaken,
                    contentPadding = ButtonDefaults.contentPaddingFor(primaryButtonHeight, hasStartIcon = true),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = primaryButtonHeight)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(primaryButtonHeight))
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(primaryButtonHeight)))
                    Text(
                        text = if (isTransitionToSmokeFree) {
                            stringResource(R.string.tapering_checkin_become_smoke_free)
                        } else {
                            stringResource(R.string.tapering_checkin_reduce_to, newLimit)
                        },
                        style = ButtonDefaults.textStyleFor(primaryButtonHeight),
                        textAlign = TextAlign.Center
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (!actionTaken) {
                            actionTaken = true
                            onKeepLimit()
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = !actionTaken,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.tapering_checkin_keep_limit, currentLimit, currentLimit),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Button(
                    onClick = {
                        if (!actionTaken) {
                            actionTaken = true
                            onKeepLimit()
                        }
                    },
                    shapes = ButtonDefaults.shapesFor(primaryButtonHeight),
                    enabled = !actionTaken,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = primaryButtonHeight)
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.tapering_checkin_keep_limit, currentLimit, currentLimit),
                        style = ButtonDefaults.textStyleFor(primaryButtonHeight),
                        textAlign = TextAlign.Center
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (!actionTaken) {
                            actionTaken = true
                            HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
                            onReduceLimit()
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = !actionTaken,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isTransitionToSmokeFree) {
                            stringResource(R.string.tapering_checkin_become_smoke_free)
                        } else {
                            stringResource(R.string.tapering_checkin_reduce_anyway, newLimit)
                        },
                        textAlign = TextAlign.Center
                    )
                }
            }

            TextButton(
                onClick = {
                    if (!actionTaken) {
                        actionTaken = true
                        onSnooze()
                    }
                },
                shapes = ButtonDefaults.shapes(),
                enabled = !actionTaken,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.tapering_checkin_snooze),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaperingLimitComparison(
    currentLimit: Int,
    newLimit: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics(mergeDescendants = true) { traversalIndex = 0f },
                shape = MaterialTheme.shapes.largeIncreased,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.lg, horizontal = Spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically)
                ) {
                    Text(
                        text = stringResource(R.string.tapering_checkin_was),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$currentLimit",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.tapering_checkin_cigs_per_day_unit),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics(mergeDescendants = true) { traversalIndex = 2f },
                shape = MaterialTheme.shapes.largeIncreased,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.lg, horizontal = Spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically)
                ) {
                    Text(
                        text = stringResource(R.string.tapering_checkin_new_goal),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$newLimit",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.tapering_checkin_cigs_per_day_unit),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .semantics(mergeDescendants = true) { traversalIndex = 1f },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            border = BorderStroke(Spacing.xs, BottomSheetDefaults.ContainerColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "-1",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Compact Large Font", widthDp = 320, fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TaperingCheckInBottomSheetPreview() {
    AppTheme {
        Surface(
            shape = BottomSheetDefaults.ExpandedShape,
            color = BottomSheetDefaults.ContainerColor,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BottomSheetDefaults.DragHandle()
                AppSheetContent(title = null) {
                    TaperingCheckInSheetBody(
                        currentLimit = 8,
                        intervalDays = 7,
                        onReduceLimit = {},
                        onKeepLimit = {},
                        onSnooze = {},
                        vibrationEnabled = false
                    )
                }
            }
        }
    }
}
