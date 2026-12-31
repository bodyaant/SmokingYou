package com.smokingtracker.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.data.TriggerItem
import com.smokingtracker.domain.statistics.EntryPacingStatus
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlin.math.abs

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
    shape: Shape = MaterialTheme.shapes.extraLarge,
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
                val currentAbsOffset = abs(runCatching { dismissStateRef.requireOffset() }.getOrDefault(0f))
                if (currentAbsOffset < minThreshold) {
                    false
                } else {
                    latestOnDelete()
                    true
                }
            } else {
                true
            }
        },
    ).also { dismissStateRef = it }

    LaunchedEffect(dismissState, screenWidthPx, vibrationEnabled) {
        if (screenWidthPx <= 0f) return@LaunchedEffect
        val minThreshold = screenWidthPx * swipeThresholdFraction
        snapshotFlow {
            abs(runCatching { dismissState.requireOffset() }.getOrDefault(0f)) >= minThreshold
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
            val absOffsetDp = with(LocalDensity.current) { abs(currentOffset).toDp() }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = alignment,
            ) {
                if (absOffsetDp > 6.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(absOffsetDp)
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.delete_entry),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        },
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
            shape = shape,
        )
    }
}
