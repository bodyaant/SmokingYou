package com.smokingtracker.ui.home.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.data.TriggerType
import com.smokingtracker.domain.statistics.EntryPacingStatus
import com.smokingtracker.ui.components.triggers.getTriggerIcon
import com.smokingtracker.ui.components.triggers.resolveTriggerLabel
import com.smokingtracker.ui.designsystem.AppTimePickerDialog
import com.smokingtracker.ui.theme.ResistedDark
import com.smokingtracker.ui.theme.ResistedLight
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Preview(showBackground = true)
@Composable
fun EntryItemPreview() {
    EntryItem()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntryItem(
    entryTime: Long = System.currentTimeMillis(),
    prevEntryTime: Long? = null,
    isResisted: Boolean = false,
    isOverLimit: Boolean = false,
    pacingStatus: EntryPacingStatus? = null,
    index: Int = 0,
    trigger: String? = null,
    allTriggers: List<TriggerItem> = remember { TriggerType.allEntries().map { TriggerItem.fromBuiltIn(it) } },
    vibrationEnabled: Boolean = true,
    onDelete: () -> Unit = {},
    onEdit: (Long) -> Unit = {},
    onUpdateTrigger: (String?) -> Unit = {},
    shape: Shape = MaterialTheme.shapes.extraLarge
) {
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val timeStr = remember(entryTime, locale, is24Hour) {
        LocalizedDateTimeFormatter.formatTime(entryTime, locale, is24Hour)
    }
    var isExpanded by rememberSaveable(entryTime) { mutableStateOf(false) }
    var showTimePicker by rememberSaveable(entryTime) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val futureDateError = if (!LocalInspectionMode.current) stringResource(R.string.edit_future_time_error) else ""

    val motion = MaterialTheme.motionScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = motion.fastSpatialSpec(),
        label = "chevron_rotation"
    )

    if (showTimePicker) {
        val timePickerState = remember(entryTime, is24Hour) {
            val cal = Calendar.getInstance().apply { timeInMillis = entryTime }
            TimePickerState(
                initialHour = cal.get(Calendar.HOUR_OF_DAY),
                initialMinute = cal.get(Calendar.MINUTE),
                is24Hour = is24Hour,
            )
        }
        AppTimePickerDialog(
            title = stringResource(R.string.edit_entry),
            onDismissRequest = { showTimePicker = false },
            onConfirm = {
                val newCal = Calendar.getInstance().apply { timeInMillis = entryTime }
                newCal.set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                newCal.set(Calendar.MINUTE, timePickerState.minute)
                newCal.set(Calendar.SECOND, 0)
                newCal.set(Calendar.MILLISECOND, 0)
                if (newCal.timeInMillis > System.currentTimeMillis()) {
                    HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                    android.widget.Toast.makeText(context, futureDateError, android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    onEdit(newCal.timeInMillis)
                    showTimePicker = false
                }
            },
        ) {
            val pastelContainer = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
            TimePicker(
                state = timePickerState,
                colors = TimePickerDefaults.colors(
                    clockDialColor = pastelContainer,
                    timeSelectorContainerColor = pastelContainer,
                    timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    timeSelectorContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f

    val (accentColor, accentContainer, onAccentContainer) = when (index % 3) {
        0 -> Triple(colorScheme.tertiary, colorScheme.tertiaryContainer, colorScheme.onTertiaryContainer)
        1 -> Triple(colorScheme.secondary, colorScheme.secondaryContainer, colorScheme.onSecondaryContainer)
        else -> Triple(colorScheme.primary, colorScheme.primaryContainer, colorScheme.onPrimaryContainer)
    }

    val resisted = if (isDark) ResistedDark else ResistedLight

    val cardBgColor = when {
        isResisted -> resisted.surface
        isOverLimit -> colorScheme.errorContainer.copy(alpha = if (isDark) 0.28f else 0.32f).compositeOver(colorScheme.surfaceContainer)
        else -> colorScheme.surfaceContainer
    }

    val timePillBg = when {
        isResisted -> resisted.container
        isOverLimit -> colorScheme.errorContainer
        else -> accentContainer
    }

    val timePillContent = when {
        isResisted -> resisted.onContainer
        isOverLimit -> colorScheme.onErrorContainer
        else -> onAccentContainer
    }

    Card(
        onClick = { isExpanded = !isExpanded },
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = cardBgColor
        ),
        shape = shape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Surface(
                    onClick = { showTimePicker = true },
                    shape = CircleShape,
                    color = timePillBg,
                    contentColor = timePillContent
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                    ) {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                val triggerLabel = trigger?.takeIf { it.isNotBlank() }?.let { resolveTriggerLabel(it) }
                    ?: if (isResisted) stringResource(R.string.mindful_pause_resisted) else stringResource(R.string.trigger_none)

                val triggerChipBg = when {
                    isResisted -> resisted.container.copy(alpha = 0.6f)
                    isOverLimit -> colorScheme.errorContainer.copy(alpha = if (isDark) 0.35f else 0.45f)
                    trigger != null -> accentContainer.copy(alpha = 0.35f)
                    else -> colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }

                val triggerChipContent = when {
                    isResisted -> resisted.onContainer
                    isOverLimit -> colorScheme.error
                    trigger != null -> accentColor
                    else -> colorScheme.onSurfaceVariant
                }

                // Middle slot takes the leftover width; trigger chip shrinks first, interval text and expand button keep their size.
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    if (isResisted) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = resisted.container.copy(alpha = 0.6f),
                            contentColor = resisted.onContainer,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (!trigger.isNullOrBlank()) {
                                        "${stringResource(R.string.mindful_pause_resisted)} · $triggerLabel"
                                    } else {
                                        stringResource(R.string.mindful_pause_resisted)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (!isOverLimit || trigger != null) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = triggerChipBg,
                            contentColor = triggerChipContent,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .widthIn(max = if (isOverLimit) 105.dp else 145.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                Icon(
                                    imageVector = getTriggerIcon(trigger),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = triggerLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                if (isOverLimit) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = colorScheme.errorContainer.copy(alpha = if (isDark) 0.45f else 0.6f),
                        contentColor = colorScheme.error,
                        modifier = Modifier.widthIn(max = 120.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.entry_over_limit_badge),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                }

                if (!isResisted) {
                    if (prevEntryTime != null) {
                        val (hours, minutes) = remember(entryTime, prevEntryTime) {
                            val diffMs = entryTime - prevEntryTime
                            val h = TimeUnit.MILLISECONDS.toHours(diffMs)
                            val m = (TimeUnit.MILLISECONDS.toMinutes(diffMs) % 60)
                            h to m
                        }
                        val intervalStr = if (hours > 0) {
                            stringResource(R.string.time_over_limit_hm, hours, minutes)
                        } else {
                            stringResource(R.string.time_over_limit_m, minutes)
                        }
                        val showPacingBadge = !isOverLimit && pacingStatus != null
                        val intervalColor = when {
                            isOverLimit -> colorScheme.error.copy(alpha = 0.8f)
                            pacingStatus == EntryPacingStatus.ON_PACE -> resisted.onContainer
                            pacingStatus == EntryPacingStatus.EARLY -> colorScheme.tertiary
                            else -> colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
                        ) {
                            if (showPacingBadge) {
                                Icon(
                                    imageVector = if (pacingStatus == EntryPacingStatus.ON_PACE) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.Schedule
                                    },
                                    contentDescription = null,
                                    tint = intervalColor,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = intervalStr,
                                style = MaterialTheme.typography.bodySmall,
                                color = intervalColor,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.first_of_the_day),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOverLimit) colorScheme.error.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = { isExpanded = !isExpanded }
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(if (isExpanded) R.string.btn_collapse else R.string.btn_expand),
                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = Spacing.xxs),
                        color = colorScheme.outlineVariant.copy(alpha = 0.25f)
                    )

                    Surface(
                        onClick = { showTimePicker = true },
                        shape = MaterialTheme.shapes.large,
                        color = colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        contentColor = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = Spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccessTime,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.edit_time_label),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colorScheme.onSurface
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.edit_reason_label),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = Spacing.xs, end = Spacing.xs, top = Spacing.xxs)
                            .semantics { heading() }
                    )

                    val displayTriggers = remember(allTriggers, trigger) {
                        val cleanTrigger = trigger?.trim()?.takeIf { it.isNotEmpty() }
                        val hasExisting = cleanTrigger != null && allTriggers.any {
                            it.key.equals(cleanTrigger, ignoreCase = true)
                        }
                        if (cleanTrigger != null && !hasExisting) {
                            allTriggers + TriggerItem(
                                key = cleanTrigger,
                                labelResId = null,
                                customName = cleanTrigger.removePrefix(TriggerItem.CUSTOM_KEY_PREFIX),
                                isCustom = true,
                                isEnabled = false
                            )
                        } else {
                            allTriggers
                        }
                    }
                    val chunkedTriggers = remember(displayTriggers) { displayTriggers.chunked(2) }

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        chunkedTriggers.forEach { rowTriggers ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                rowTriggers.forEach { triggerItem ->
                                    val isSelected = trigger != null && trigger.equals(triggerItem.key, ignoreCase = true)
                                    Surface(
                                        onClick = {
                                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                            if (isSelected) {
                                                onUpdateTrigger(null)
                                            } else {
                                                onUpdateTrigger(triggerItem.key)
                                            }
                                        },
                                        shape = MaterialTheme.shapes.large,
                                        color = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        contentColor = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = Spacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = getTriggerIcon(triggerItem.key),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(Spacing.sm))
                                            val itemLabel = resolveTriggerLabel(triggerItem.key)
                                            Text(
                                                text = itemLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (rowTriggers.size < 2) {
                                    repeat(2 - rowTriggers.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onDelete,
                        shape = MaterialTheme.shapes.large,
                        color = colorScheme.errorContainer.copy(alpha = 0.4f),
                        contentColor = colorScheme.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = Spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Text(
                                text = stringResource(R.string.delete_entry),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableEntryItem(
    entryTime: Long,
    allTriggers: List<TriggerItem>,
    onDelete: () -> Unit,
    onEdit: (Long) -> Unit,
    onUpdateTrigger: (String?) -> Unit,
    modifier: Modifier = Modifier,
    prevEntryTime: Long? = null,
    isResisted: Boolean = false,
    isOverLimit: Boolean = false,
    pacingStatus: EntryPacingStatus? = null,
    index: Int = 0,
    trigger: String? = null,
    vibrationEnabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.extraLarge
) {
    val windowInfo = LocalWindowInfo.current
    val screenWidthPx = windowInfo.containerSize.width.toFloat()
    val latestScreenWidthPx by rememberUpdatedState(screenWidthPx)
    val latestOnDelete by rememberUpdatedState(onDelete)
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    val swipeThresholdFraction = 0.40f
    @Suppress("DEPRECATION")
    lateinit var dismissStateRef: SwipeToDismissBoxState
    @Suppress("DEPRECATION")
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { distance -> distance * swipeThresholdFraction },
        confirmValueChange = { dismissValue ->
            if (dismissValue == SwipeToDismissBoxValue.StartToEnd || dismissValue == SwipeToDismissBoxValue.EndToStart) {
                val minThreshold = latestScreenWidthPx * swipeThresholdFraction
                val currentAbsOffset = kotlin.math.abs(runCatching { dismissStateRef.requireOffset() }.getOrDefault(0f))
                if (currentAbsOffset < minThreshold) {
                    false
                } else {
                    latestOnDelete()
                    true
                }
            } else {
                true
            }
        }
    ).also { dismissStateRef = it }

    LaunchedEffect(dismissState, screenWidthPx, vibrationEnabled) {
        if (screenWidthPx <= 0f) return@LaunchedEffect
        val minThreshold = screenWidthPx * swipeThresholdFraction
        snapshotFlow {
            kotlin.math.abs(runCatching { dismissState.requireOffset() }.getOrDefault(0f)) >= minThreshold
        }
            .distinctUntilChanged()
            .drop(1)
            .collect { crossed ->
                HapticFeedbackHelper.performGestureThreshold(
                    isVibrationEnabled = vibrationEnabled,
                    activated = crossed,
                    view = view,
                    haptic = haptic,
                )
            }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        modifier = modifier,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isEndToStart = direction == SwipeToDismissBoxValue.EndToStart
            val alignment = if (isEndToStart) Alignment.CenterEnd else Alignment.CenterStart
            val currentOffset = runCatching { dismissState.requireOffset() }.getOrDefault(0f)
            val absOffset = kotlin.math.abs(currentOffset)
            val absOffsetDp = with(LocalDensity.current) { absOffset.toDp() }

            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = alignment
            ) {
                if (absOffsetDp > 6.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(absOffsetDp)
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.delete_entry),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    ) {
        EntryItem(
            entryTime = entryTime,
            prevEntryTime = prevEntryTime,
            isResisted = isResisted,
            isOverLimit = isOverLimit,
            pacingStatus = pacingStatus,
            index = index,
            trigger = trigger,
            allTriggers = allTriggers,
            vibrationEnabled = vibrationEnabled,
            onDelete = {
                HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
                onDelete()
            },
            onEdit = onEdit,
            onUpdateTrigger = onUpdateTrigger,
            shape = shape
        )
    }
}
