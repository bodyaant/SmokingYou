package com.smokingtracker.ui.widget

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.smokingtracker.R
import com.smokingtracker.data.QuickAddWidgetAction
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.widget.CookieShapeDrawable

enum class WidgetOption {
    TIMER_3X1,
    QUICK_ADD_1X1
}

@Composable
fun rememberWidgetCookieBitmap(
    sizeDp: Int,
    petals: Int = 12
): ImageBitmap {
    val context = LocalContext.current
    val pillBgColorInt = ContextCompat.getColor(context, R.color.widget_pill_bg_color)
    return remember(pillBgColorInt, sizeDp, petals) {
        CookieShapeDrawable.createCookieBitmap(context, sizeDp, pillBgColorInt, petals = petals).asImageBitmap()
    }
}

@Composable
fun WidgetPreviewCard(
    selectedOption: WidgetOption,
    widgetShowResistButton: Boolean,
    dailyLimit: Int,
    modifier: Modifier = Modifier,
    quickAddWidgetAction: QuickAddWidgetAction = QuickAddWidgetAction.LOG_SMOKE,
    isSmokeFreeMode: Boolean = false
) {
    val motion = MaterialTheme.motionScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    )
                    Text(
                        text = stringResource(R.string.widget_preview_screen_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Text(
                        text = if (selectedOption == WidgetOption.TIMER_3X1) "3 × 1" else "1 × 1",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xxs)
                    )
                }
            }

            AnimatedContent(
                targetState = selectedOption,
                transitionSpec = {
                    fadeIn(animationSpec = motion.defaultEffectsSpec()) + scaleIn(initialScale = 0.95f, animationSpec = motion.defaultSpatialSpec()) togetherWith
                            fadeOut(animationSpec = motion.fastEffectsSpec()) + scaleOut(targetScale = 0.95f, animationSpec = motion.fastSpatialSpec())
                },
                label = "widget_preview_content"
            ) { option ->
                when (option) {
                    WidgetOption.TIMER_3X1 -> {
                        TimerWidgetPreview(
                            widgetShowResistButton = widgetShowResistButton,
                            dailyLimit = dailyLimit,
                            isSmokeFreeMode = isSmokeFreeMode
                        )
                    }
                    WidgetOption.QUICK_ADD_1X1 -> {
                        QuickAddWidgetPreview(
                            quickAddWidgetAction = quickAddWidgetAction
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.padding(top = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val active = (selectedOption == WidgetOption.TIMER_3X1 && index == 0) ||
                            (selectedOption == WidgetOption.QUICK_ADD_1X1 && index == 1)
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (active) 14.dp else 4.dp)
                            .clip(CircleShape)
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
fun TimerWidgetPreview(
    widgetShowResistButton: Boolean,
    dailyLimit: Int,
    modifier: Modifier = Modifier,
    isSmokeFreeMode: Boolean = false
) {
    val widgetBgColor = colorResource(R.color.widget_bg_color)
    val widgetPrimaryTextColor = colorResource(R.color.widget_primary_text_color)
    val widgetSecondaryTextColor = colorResource(R.color.widget_secondary_text_color)
    val widgetAccentColor = colorResource(R.color.widget_accent_color)
    val widgetShieldAccentColor = colorResource(R.color.widget_shield_accent_color)
    val cookieBitmap = rememberWidgetCookieBitmap(sizeDp = 48, petals = 12)

    // custom: mimics system home screen widget corner radius
    val widgetShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, shape = widgetShape, clip = false)
            .clip(widgetShape)
            .background(widgetBgColor)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(
                        if (isSmokeFreeMode) R.string.widget_smoke_free_label else R.string.widget_last_smoke
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = widgetSecondaryTextColor,
                    fontSize = 11.sp
                )
                Text(
                    text = "1${stringResource(R.string.widget_unit_h)} 25${stringResource(R.string.widget_unit_m)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = widgetPrimaryTextColor,
                    fontSize = 19.sp,
                    modifier = Modifier.padding(vertical = 1.dp)
                )
                val countText = when {
                    isSmokeFreeMode -> stringResource(R.string.widget_today_resisted_count, 2)
                    dailyLimit > 0 -> stringResource(R.string.widget_today_limit_format, 4, dailyLimit)
                    else -> stringResource(R.string.widget_today_count, 4)
                }
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = widgetAccentColor,
                    fontSize = 11.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedVisibility(
                    visible = isSmokeFreeMode || widgetShowResistButton,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + expandHorizontally(
                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                        expandFrom = Alignment.End
                    ),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkHorizontally(
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        shrinkTowards = Alignment.End
                    )
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = cookieBitmap,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_shield),
                            contentDescription = stringResource(R.string.action_resisted_craving),
                            tint = widgetShieldAccentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (!isSmokeFreeMode) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = cookieBitmap,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_cigarettebase),
                                contentDescription = null,
                                tint = widgetAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "+1",
                                color = widgetAccentColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickAddWidgetPreview(
    modifier: Modifier = Modifier,
    quickAddWidgetAction: QuickAddWidgetAction = QuickAddWidgetAction.LOG_SMOKE
) {
    val widgetBgColor = colorResource(R.color.widget_bg_color)
    val widgetAccentColor = colorResource(R.color.widget_accent_color)
    val widgetShieldAccentColor = colorResource(R.color.widget_shield_accent_color)
    val cookieBitmap = rememberWidgetCookieBitmap(sizeDp = 50, petals = 12)
    val isResist = quickAddWidgetAction == QuickAddWidgetAction.LOG_RESIST
    val actionTint = if (isResist) widgetShieldAccentColor else widgetAccentColor

    Row(
        modifier = modifier.padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // custom: fake launcher icons imitate third-party apps, not theme colors
        MockLauncherIcon(iconTint = Color(0xFF5C6BC0), label = "Phone")

        // custom: mimics system 1x1 home screen widget corner radius
        val miniWidgetShape = RoundedCornerShape(22.dp)
        Box(
            modifier = Modifier
                .size(72.dp)
                .shadow(12.dp, shape = miniWidgetShape, clip = false)
                .clip(miniWidgetShape)
                .background(widgetBgColor)
                .padding(Spacing.xs),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = cookieBitmap,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                    Icon(
                        painter = painterResource(
                            id = if (isResist) R.drawable.ic_shield else R.drawable.ic_cigarettebase
                        ),
                        contentDescription = null,
                        tint = actionTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (isResist) stringResource(R.string.widget_quick_resist_label) else "+1",
                    color = actionTint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 12.sp,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }

        MockLauncherIcon(iconTint = Color(0xFF26A69A), label = "Chat")
    }
}

@Composable
fun MockLauncherIcon(
    iconTint: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.size(72.dp)
    ) {
        // custom: mimics launcher adaptive app icon
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = iconTint.copy(alpha = 0.25f),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.7f))
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            fontSize = 10.sp
        )
    }
}

@Composable
fun WidgetFeatureBadges(
    selectedOption: WidgetOption,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selectedOption == WidgetOption.TIMER_3X1) {
            FeatureBadge(
                text = stringResource(R.string.widget_feature_bg_update),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            FeatureBadge(
                text = stringResource(R.string.action_resisted_craving),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            FeatureBadge(
                text = stringResource(R.string.widget_feature_one_tap),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        } else {
            FeatureBadge(
                text = stringResource(R.string.widget_feature_one_tap),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            FeatureBadge(
                text = stringResource(R.string.widget_feature_instant),
                modifier = Modifier.weight(1.3f).fillMaxHeight()
            )
            FeatureBadge(
                text = stringResource(R.string.widget_feature_1x1_launcher),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
fun FeatureBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs)
        )
    }
}
