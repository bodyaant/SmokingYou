package com.smokingtracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.domain.support.SupportPromptHeadlineKind
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.AppSheetContent
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.launch

/** Quiet footer note for Appearance settings: no card container, matching SheetHint style. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppearanceSupportFooter(
    onSupportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        horizontalAlignment = Alignment.Start,
    ) {
        SheetHint(
            text = stringResource(R.string.support_appearance_hint),
            icon = Icons.Outlined.FavoriteBorder,
        )
        TextButton(
            onClick = onSupportClick,
            shapes = ButtonDefaults.shapes(),
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(text = stringResource(R.string.support_project_action))
        }
    }
}

/** Compact dismissible banner for the bottom of the Statistics screen. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatisticsSupportBanner(
    moneySavedFormatted: String,
    onSupportClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ContainerIcon(
                    icon = Icons.Filled.Favorite,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    backdropColor = MaterialTheme.colorScheme.primary,
                    size = 38.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.support_saved_money_title, moneySavedFormatted),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.support_saved_money_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                TextButton(
                    onClick = onDismissClick,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    Text(text = stringResource(R.string.support_prompt_later))
                }
                Button(
                    onClick = onSupportClick,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = stringResource(R.string.support_treat_button))
                }
            }
        }
    }
}

/** Gentle proactive bottom sheet with clear snooze and permanent opt-out actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProactiveSupportBottomSheet(
    headlineKind: SupportPromptHeadlineKind,
    moneySavedFormatted: String,
    activeDays: Int,
    onSupportClick: () -> Unit,
    onSnooze: () -> Unit,
    onNeverShow: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val hideThen: (() -> Unit) -> Unit = { action ->
        scope.launch {
            try {
                sheetState.hide()
            } finally {
                action()
            }
        }
    }

    AppBottomSheet(
        onDismissRequest = onSnooze,
        sheetState = sheetState,
    ) {
        ProactiveSupportSheetBody(
            headlineKind = headlineKind,
            moneySavedFormatted = moneySavedFormatted,
            activeDays = activeDays,
            onSupportClick = { hideThen(onSupportClick) },
            onSnooze = { hideThen(onSnooze) },
            onNeverShow = { hideThen(onNeverShow) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProactiveSupportSheetBody(
    headlineKind: SupportPromptHeadlineKind,
    moneySavedFormatted: String,
    activeDays: Int,
    onSupportClick: () -> Unit,
    onSnooze: () -> Unit,
    onNeverShow: () -> Unit,
) {
    val title = when (headlineKind) {
        SupportPromptHeadlineKind.MONEY_SAVED ->
            stringResource(R.string.support_saved_money_title, moneySavedFormatted)
        SupportPromptHeadlineKind.ACTIVE_DAYS ->
            pluralStringResource(R.plurals.support_prompt_days_title, activeDays, activeDays)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = MaterialShapes.Sunny.toShape(),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.support_prompt_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            SupportValueChip(stringResource(R.string.support_chip_no_ads))
            SupportValueChip(stringResource(R.string.support_chip_open_source))
            SupportValueChip(stringResource(R.string.support_chip_solo_dev))
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            val primaryHeight = ButtonDefaults.MediumContainerHeight
            Button(
                onClick = onSupportClick,
                shapes = ButtonDefaults.shapesFor(primaryHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(primaryHeight, hasStartIcon = true),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = primaryHeight),
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.iconSizeFor(primaryHeight)),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(primaryHeight)))
                Text(
                    text = stringResource(R.string.support_prompt_cta),
                    style = ButtonDefaults.textStyleFor(primaryHeight),
                    textAlign = TextAlign.Center,
                )
            }

            TextButton(
                onClick = onSnooze,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.support_prompt_later))
            }

            TextButton(
                onClick = onNeverShow,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.support_prompt_never_show))
            }
        }
    }
}

@Composable
private fun SupportValueChip(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
        )
    }
}

@PreviewLightDark
@Composable
private fun AppearanceSupportFooterPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            AppearanceSupportFooter(
                onSupportClick = {},
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun StatisticsSupportBannerPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            StatisticsSupportBanner(
                moneySavedFormatted = "1 200 ₽",
                onSupportClick = {},
                onDismissClick = {},
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun ProactiveSupportBottomSheetPreview() {
    AppTheme {
        Surface(
            shape = BottomSheetDefaults.ExpandedShape,
            color = BottomSheetDefaults.ContainerColor,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BottomSheetDefaults.DragHandle()
                AppSheetContent(title = null) {
                    ProactiveSupportSheetBody(
                        headlineKind = SupportPromptHeadlineKind.MONEY_SAVED,
                        moneySavedFormatted = "2 400 ₽",
                        activeDays = 14,
                        onSupportClick = {},
                        onSnooze = {},
                        onNeverShow = {},
                    )
                }
            }
        }
    }
}
