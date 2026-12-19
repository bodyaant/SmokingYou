package com.smokingtracker.ui.statistics.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatDetailScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = title,
                onBack = onBack,
                actions = actions,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.sm,
                    bottom = navBottom + Spacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                content = content,
            )
        }
    }
}

@Composable
fun StatDetailCardHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(Spacing.sm))
            trailing()
        }
    }
}

@Composable
fun StatDetailCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatHeroCard(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    accentContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    onAccentContainerColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    iconShape: Shape = MaterialShapes.Sunny.toShape(),
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    StatDetailCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Surface(
                shape = iconShape,
                color = accentContainerColor,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = onAccentContainerColor,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                val valueStyle = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black)
                Text(
                    text = value,
                    style = valueStyle,
                    color = accentColor,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = MaterialTheme.typography.headlineSmall.fontSize,
                        maxFontSize = valueStyle.fontSize,
                    ),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.subContainer,
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                        )
                    }
                }
            }
        }
        if (footer != null) {
            footer()
        }
    }
}

@Composable
fun StatMetricPairRow(
    firstValue: String,
    firstLabel: String,
    secondValue: String,
    secondLabel: String,
    modifier: Modifier = Modifier,
    firstColor: Color = MaterialTheme.colorScheme.primary,
    secondColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        StatMetricTile(
            value = firstValue,
            label = firstLabel,
            valueColor = firstColor,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        StatMetricTile(
            value = secondValue,
            label = secondLabel,
            valueColor = secondColor,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

@Composable
private fun StatMetricTile(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            val valueStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
            Text(
                text = value,
                style = valueStyle,
                color = valueColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = MaterialTheme.typography.titleSmall.fontSize,
                    maxFontSize = valueStyle.fontSize,
                ),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** [color] must be opaque: bars sit on a track and must never show it through. */
data class StatPillBarEntry(
    val label: String,
    val valueText: String,
    val value: Float,
    val color: Color,
    val highlighted: Boolean = false,
    val icon: ImageVector? = null,
)

/**
 * Opaque bar colours from a quiet tone ([from]) to the full [accent]; no alpha, so tracks never bleed through.
 */
fun statBarRamp(from: Color, accent: Color, steps: Int): List<Color> =
    List(steps) { i ->
        val t = if (steps <= 1) 1f else i / (steps - 1).toFloat()
        androidx.compose.ui.graphics.lerp(from, accent, t)
    }

@Composable
private fun contentColorOnBar(bar: Color): Color {
    val dark = MaterialTheme.colorScheme.surface
    val light = MaterialTheme.colorScheme.onSurface
    val (lo, hi) = if (dark.luminance() < light.luminance()) dark to light else light to dark
    return if (bar.luminance() > 0.45f) lo else hi
}

@Composable
fun StatPillBarChartCard(
    title: String,
    icon: ImageVector,
    bars: List<StatPillBarEntry>,
    modifier: Modifier = Modifier,
    headerTint: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null,
    chartHeight: Dp = 132.dp,
    emptyText: String? = null,
    showZeroBars: Boolean = false,
) {
    val maxVal = bars.maxOfOrNull { it.value }?.takeIf { it > 0f } ?: 0f

    StatDetailCard(modifier = modifier) {
        StatDetailCardHeader(
            title = title,
            icon = icon,
            tint = headerTint,
            trailing = trailing,
        )

        if (maxVal <= 0f && !showZeroBars && emptyText != null) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = Spacing.sm),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.Bottom,
            ) {
                bars.forEach { entry ->
                    val targetFraction = if (maxVal > 0f) {
                        (entry.value / maxVal).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val animatedFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
                        label = "pillBar_${entry.label}",
                    )
                    val clampedFraction = animatedFraction.coerceIn(0f, 1f)
                    val barDp = if (entry.value > 0f) {
                        (chartHeight * clampedFraction).coerceAtLeast(20.dp)
                    } else {
                        14.dp
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            text = entry.valueText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (entry.highlighted) FontWeight.ExtraBold else FontWeight.Bold,
                            ),
                            color = if (entry.highlighted) {
                                entry.color
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = MaterialTheme.typography.labelSmall.fontSize * 0.78f,
                                maxFontSize = MaterialTheme.typography.labelSmall.fontSize,
                            ),
                        )

                        Box(
                            modifier = Modifier.height(chartHeight),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(chartHeight)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            )
                            val fillColor = if (entry.value > 0f) {
                                entry.color
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(barDp)
                                    .clip(CircleShape)
                                    .background(fillColor),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                if (entry.icon != null && entry.value > 0f && barDp >= 38.dp) {
                                    Icon(
                                        imageVector = entry.icon,
                                        contentDescription = null,
                                        tint = contentColorOnBar(fillColor),
                                        modifier = Modifier
                                            .padding(top = Spacing.sm)
                                            .size(22.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (entry.highlighted) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (entry.highlighted) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

data class StatRatioSegment(
    val label: String,
    val valueText: String,
    val value: Float,
    val color: Color,
)

@Composable
fun StatSegmentedRatioCard(
    title: String,
    icon: ImageVector,
    segments: List<StatRatioSegment>,
    modifier: Modifier = Modifier,
    headerTint: Color = MaterialTheme.colorScheme.primary,
) {
    val total = segments.sumOf { it.value.toDouble() }.toFloat()

    StatDetailCard(modifier = modifier) {
        StatDetailCardHeader(title = title, icon = icon, tint = headerTint)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            if (total > 0f) {
                segments.forEach { seg ->
                    if (seg.value > 0f) {
                        Box(
                            modifier = Modifier
                                .weight((seg.value / total).coerceAtLeast(0.04f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(seg.color),
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            segments.forEach { seg ->
                val pct = if (total > 0f) ((seg.value / total) * 100f).roundToInt() else 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(seg.color),
                        )
                        Text(
                            text = seg.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${seg.valueText} • $pct%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun StatRangeGaugeCard(
    title: String,
    icon: ImageVector,
    minLabel: String,
    minValueText: String,
    avgLabel: String,
    avgValueText: String,
    maxLabel: String,
    maxValueText: String,
    avgFraction: Float,
    modifier: Modifier = Modifier,
    secondaryFraction: Float? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.tertiary,
    subtitle: String? = null,
) {
    val animatedAvg by animateFloatAsState(
        targetValue = avgFraction.coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "rangeGaugeAvg",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    StatDetailCard(modifier = modifier) {
        StatDetailCardHeader(title = title, icon = icon, tint = accentColor)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        ) {
            val pad = Spacing.sm.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val midY = size.height / 2f
            val stroke = 8.dp.toPx()

            drawLine(
                color = trackColor,
                start = Offset(pad, midY),
                end = Offset(size.width - pad, midY),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )

            val avgX = pad + usableW * animatedAvg.coerceIn(0f, 1f)
            drawLine(
                color = accentColor.copy(alpha = 0.35f),
                start = Offset(pad, midY),
                end = Offset(avgX, midY),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )

            if (secondaryFraction != null) {
                val secX = pad + usableW * secondaryFraction.coerceIn(0f, 1f)
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.25f),
                    radius = 9.dp.toPx(),
                    center = Offset(secX, midY),
                )
                drawCircle(
                    color = secondaryColor,
                    radius = 5.dp.toPx(),
                    center = Offset(secX, midY),
                )
            }

            drawCircle(
                color = accentColor.copy(alpha = 0.28f),
                radius = 10.dp.toPx(),
                center = Offset(avgX, midY),
            )
            drawCircle(
                color = accentColor,
                radius = 6.dp.toPx(),
                center = Offset(avgX, midY),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RangeEndpoint(label = minLabel, value = minValueText, alignment = Alignment.Start)
            RangeEndpoint(
                label = avgLabel,
                value = avgValueText,
                alignment = Alignment.CenterHorizontally,
                valueColor = accentColor,
            )
            RangeEndpoint(label = maxLabel, value = maxValueText, alignment = Alignment.End)
        }

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RangeEndpoint(
    label: String,
    value: String,
    alignment: Alignment.Horizontal,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}

data class StatScaleItem(
    val title: String,
    val trailingText: String,
    val dotColor: Color,
    val isActive: Boolean = false,
    val isCompleted: Boolean = false,
    val subtitle: String? = null,
)

@Composable
fun StatScaleCard(
    title: String,
    items: List<StatScaleItem>,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.LinearScale,
    headerTint: Color = MaterialTheme.colorScheme.secondary,
) {
    StatDetailCard(modifier = modifier) {
        StatDetailCardHeader(title = title, icon = icon, tint = headerTint)

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            items.forEach { item ->
                val rowBg = if (item.isActive) {
                    item.dotColor.copy(alpha = 0.14f)
                } else {
                    Color.Transparent
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = rowBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {},
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (item.isCompleted || item.isActive) {
                                item.dotColor
                            } else {
                                item.dotColor.copy(alpha = 0.25f)
                            },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (item.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(15.dp),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (item.isActive) MaterialTheme.colorScheme.surface
                                                else item.dotColor,
                                            ),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (item.isActive) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!item.subtitle.isNullOrBlank()) {
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (item.trailingText.isNotEmpty()) {
                            Text(
                                text = item.trailingText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (item.isActive) item.dotColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun StatDetailComponentsPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                StatPillBarChartCard(
                    title = "Forecast at Current Pace",
                    icon = Icons.Filled.BarChart,
                    bars = listOf(
                        StatPillBarEntry("1 mo", "3k", 3000f, MaterialTheme.colorScheme.secondaryContainer),
                        StatPillBarEntry("3 mo", "9k", 9000f, MaterialTheme.colorScheme.secondary),
                        StatPillBarEntry("6 mo", "18k", 18000f, MaterialTheme.colorScheme.tertiary),
                        StatPillBarEntry("1 yr", "36k", 36000f, MaterialTheme.colorScheme.secondary, highlighted = true),
                    ),
                )
                StatScaleCard(
                    title = "Scale",
                    items = listOf(
                        StatScaleItem("Light Exposure", "< 10", MaterialTheme.colorScheme.primary, isActive = true),
                        StatScaleItem("Moderate Exposure", "10–20", MaterialTheme.colorScheme.tertiary),
                        StatScaleItem("Heavy Exposure", "20+", MaterialTheme.colorScheme.error),
                    ),
                )
            }
        }
    }
}
