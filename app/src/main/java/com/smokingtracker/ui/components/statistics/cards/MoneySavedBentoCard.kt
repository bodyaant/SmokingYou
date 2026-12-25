package com.smokingtracker.ui.components.statistics.cards

import kotlin.math.roundToInt
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MoneySavedBentoCard(
    moneySaved: Float,
    currencySymbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    savingsGoalTitle: String = "",
    savingsGoalAmount: Float = 0f,
) {
    val locale = LocalLocale.current.platformLocale

    val secondaryColor = MaterialTheme.colorScheme.secondary
    val hasGoal = savingsGoalAmount > 0f && savingsGoalTitle.isNotBlank()

    val targetProgress = if (hasGoal) {
        (moneySaved / savingsGoalAmount).coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedFill by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "fillProgress",
    )

    val goalPercent = (targetProgress.coerceIn(0f, 1f) * 100f).roundToInt()
    val formattedSaved = remember(moneySaved, currencySymbol, locale) {
        com.smokingtracker.util.CurrencyFormatter.formatMoney(moneySaved, currencySymbol, locale, decimals = 2)
    }
    val formattedTarget = remember(savingsGoalAmount, currencySymbol, locale) {
        com.smokingtracker.util.CurrencyFormatter.formatMoney(
            amount = savingsGoalAmount,
            symbol = currencySymbol,
            locale = locale,
            decimals = 2,
            trimZeroDecimals = true,
        )
    }

    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MaterialShapes.Burst.toShape(),
                    color = secondaryColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AttachMoney,
                            contentDescription = null,
                            tint = secondaryColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                if (hasGoal) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "$goalPercent%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            if (hasGoal) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = savingsGoalTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val amountStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
                    Text(
                        text = formattedSaved,
                        style = amountStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = MaterialTheme.typography.titleSmall.fontSize,
                            maxFontSize = amountStyle.fontSize,
                        ),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    LinearWavyProgressIndicator(
                        progress = { animatedFill.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = secondaryColor,
                        trackColor = secondaryColor.copy(alpha = 0.18f),
                    )
                    Text(
                        text = if (moneySaved >= savingsGoalAmount) {
                            stringResource(R.string.stats_goal_reached)
                        } else {
                            "/ $formattedTarget"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (moneySaved >= savingsGoalAmount) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.stats_money_saved),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xxs))
                    val amountStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
                    Text(
                        text = formattedSaved,
                        style = amountStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = MaterialTheme.typography.titleSmall.fontSize,
                            maxFontSize = amountStyle.fontSize,
                        ),
                    )
                }

                Text(
                    text = stringResource(R.string.stats_financial_goal_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun MoneySavedBentoCardWithGoalPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            MoneySavedBentoCard(
                moneySaved = 6400f,
                currencySymbol = "₽",
                savingsGoalTitle = "AirPods Pro",
                savingsGoalAmount = 15000f,
                onClick = {},
                modifier = Modifier
                    .padding(Spacing.lg)
                    .size(172.dp),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun MoneySavedBentoCardNoGoalPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            MoneySavedBentoCard(
                moneySaved = 142.50f,
                currencySymbol = "$",
                onClick = {},
                modifier = Modifier
                    .padding(Spacing.lg)
                    .size(172.dp),
            )
        }
    }
}
