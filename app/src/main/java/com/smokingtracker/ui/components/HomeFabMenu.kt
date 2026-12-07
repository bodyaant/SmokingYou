package com.smokingtracker.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.layout.layout
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlin.math.ceil
import kotlin.math.floor

private data class HomeFabMenuAction(
    val icon: ImageVector,
    val labelRes: Int,
    val onClick: () -> Unit,
)

/**
 * Floating 80.dp Material 3 Expressive Medium FAB with expandable [FloatingActionButtonMenu].
 * Renders a background scrim while expanded and handles back/keyboard/a11y dismissal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFabMenu(
    visible: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSmokedClick: () -> Unit,
    onResistedClick: () -> Unit,
    onMindfulPauseClick: () -> Unit,
    modifier: Modifier = Modifier,
    appMode: AppMode = AppMode.TRACKING,
    vibrationEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val motion = MaterialTheme.motionScheme
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(visible) {
        if (!visible && expanded) {
            onExpandedChange(false)
        }
    }

    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    val addEntryLabel = stringResource(R.string.add_entry)
    val closeMenuLabel = stringResource(R.string.close_menu)
    val toggleLabel = if (expanded) closeMenuLabel else addEntryLabel

    val actions = if (appMode == AppMode.SMOKE_FREE) {
        listOf(
            HomeFabMenuAction(
                icon = Icons.Filled.SmokingRooms,
                labelRes = R.string.action_relapse_slip,
                onClick = onSmokedClick,
            ),
            HomeFabMenuAction(
                icon = Icons.Outlined.SelfImprovement,
                labelRes = R.string.action_mindful_pause,
                onClick = onMindfulPauseClick,
            ),
            HomeFabMenuAction(
                icon = Icons.Filled.Shield,
                labelRes = R.string.action_resisted_craving,
                onClick = onResistedClick,
            ),
        )
    } else {
        listOf(
            HomeFabMenuAction(
                icon = Icons.Outlined.SelfImprovement,
                labelRes = R.string.action_mindful_pause,
                onClick = onMindfulPauseClick,
            ),
            HomeFabMenuAction(
                icon = Icons.Filled.Shield,
                labelRes = R.string.action_resisted_craving,
                onClick = onResistedClick,
            ),
            HomeFabMenuAction(
                icon = Icons.Filled.SmokingRooms,
                labelRes = R.string.action_smoked_cigarette,
                onClick = onSmokedClick,
            ),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(motion.defaultEffectsSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = closeMenuLabel,
                    ) {
                        onExpandedChange(false)
                    },
            )
        }

        // Wrap the whole FloatingActionButtonMenu in AnimatedVisibility instead of using
        // Modifier.animateFloatingActionButton on ToggleFloatingActionButton: the latter wraps
        // an inner Box while leaving ToggleFloatingActionButton's 80.dp Box and TooltipBox's
        // pointerInput active over the bottom-right corner on non-Home screens.
        AnimatedVisibility(
            visible = visible || expanded,
            enter = scaleIn(
                initialScale = 0.6f,
                animationSpec = motion.defaultSpatialSpec(),
            ) + fadeIn(motion.defaultEffectsSpec()),
            exit = scaleOut(
                targetScale = 0.6f,
                animationSpec = motion.fastSpatialSpec(),
            ) + fadeOut(motion.fastEffectsSpec()),
            modifier = modifier.align(Alignment.BottomEnd),
        ) {
            FloatingActionButtonMenu(
                expanded = expanded,
                button = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            if (expanded) TooltipAnchorPosition.Start else TooltipAnchorPosition.Above,
                        ),
                        tooltip = { PlainTooltip { Text(toggleLabel) } },
                        state = rememberTooltipState(),
                        enableUserInput = visible || expanded,
                    ) {
                        ToggleFloatingActionButton(
                            checked = expanded,
                            onCheckedChange = {
                                if (visible || expanded) {
                                    HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                                    onExpandedChange(!expanded)
                                }
                            },
                            containerSize = ToggleFloatingActionButtonDefaults.containerSizeMedium(),
                            containerCornerRadius = ToggleFloatingActionButtonDefaults.containerCornerRadiusMedium(),
                            containerColor = ToggleFloatingActionButtonDefaults.containerColor(),
                            modifier = Modifier
                                .semantics {
                                    traversalIndex = -1f
                                    stateDescription = toggleLabel
                                    contentDescription = toggleLabel
                                }
                                .focusRequester(focusRequester),
                        ) {
                            val imageVector by remember {
                                derivedStateOf {
                                    if (checkedProgress > 0.5f) Icons.Filled.Close else Icons.Filled.Add
                                }
                            }
                            Icon(
                                painter = rememberVectorPainter(imageVector),
                                contentDescription = null,
                                modifier = Modifier.animateIcon(
                                    checkedProgress = { checkedProgress },
                                    size = ToggleFloatingActionButtonDefaults.iconSizeMedium(),
                                ),
                            )
                        }
                    }
                },
            ) {
                actions.forEachIndexed { index, action ->
                    val actionLabel = stringResource(action.labelRes)
                    FloatingActionButtonMenuItem(
                        onClick = {
                            HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                            onExpandedChange(false)
                            action.onClick()
                        },
                        icon = { Icon(imageVector = action.icon, contentDescription = null) },
                        text = {
                            var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                            Text(
                                text = actionLabel,
                                maxLines = 2,
                                onTextLayout = { textLayoutResult = it },
                                modifier = Modifier.layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    val layoutResult = textLayoutResult
                                    if (layoutResult == null || layoutResult.lineCount == 0) {
                                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                    } else {
                                        val minX = (0 until layoutResult.lineCount).minOf(layoutResult::getLineLeft)
                                        val maxX = (0 until layoutResult.lineCount).maxOf(layoutResult::getLineRight)
                                        layout(ceil(maxX - minX).toInt(), placeable.height) {
                                            placeable.place(-floor(minX).toInt(), 0)
                                        }
                                    }
                                },
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .semantics {
                                isTraversalGroup = true
                                if (index == actions.lastIndex) {
                                    customActions = listOf(
                                        CustomAccessibilityAction(label = closeMenuLabel) {
                                            onExpandedChange(false)
                                            true
                                        },
                                    )
                                }
                            }
                            .then(
                                if (index == 0) {
                                    Modifier.onKeyEvent { keyEvent ->
                                        if (
                                            keyEvent.type == KeyEventType.KeyDown &&
                                            (keyEvent.key == Key.DirectionUp ||
                                                keyEvent.key == Key.NumPadDirectionUp ||
                                                (keyEvent.isShiftPressed && keyEvent.key == Key.Tab))
                                        ) {
                                            focusRequester.requestFocus()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun HomeFabMenuPreview() {
    AppTheme {
        HomeFabMenu(
            visible = true,
            expanded = true,
            onExpandedChange = {},
            onSmokedClick = {},
            onResistedClick = {},
            onMindfulPauseClick = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}
