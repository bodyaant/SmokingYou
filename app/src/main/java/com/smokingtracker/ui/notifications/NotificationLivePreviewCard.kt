package com.smokingtracker.ui.notifications

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.subContainer
import com.smokingtracker.util.LocalizedDateTimeFormatter
import java.time.LocalTime
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
internal data class NotificationOptionsState(
    val showTimer: Boolean,
    val showProgress: Boolean,
    val showAddButton: Boolean,
    val showResistButton: Boolean,
    val showPacing: Boolean,
    val pacingTimerEnabled: Boolean,
    val dailyLimit: Int,
    val isSmokeFreeMode: Boolean,
)

@Immutable
internal data class NotificationOptionsCallbacks(
    val onShowTimerChange: (Boolean) -> Unit,
    val onShowProgressChange: (Boolean) -> Unit,
    val onShowAddButtonChange: (Boolean) -> Unit,
    val onShowResistButtonChange: (Boolean) -> Unit,
    val onShowPacingChange: (Boolean) -> Unit,
)

internal enum class NotificationPreviewTimestampKind {
    PACING,
    TIMER,
    JUST_NOW,
}

internal data class NotificationPreviewSpec(
    val showPacingPreview: Boolean,
    val sampleSmoked: Int,
    val sampleLimit: Int,
    val samplePercent: Int,
    val timestampKind: NotificationPreviewTimestampKind,
    val showProgressBar: Boolean,
    val showAddAction: Boolean,
    val showResistAction: Boolean,
)

internal fun resolveNotificationPreviewSpec(options: NotificationOptionsState): NotificationPreviewSpec {
    val showPacingPreview = !options.isSmokeFreeMode &&
        options.pacingTimerEnabled &&
        options.showPacing &&
        options.dailyLimit > 0
    val sampleSmoked = if (options.dailyLimit > 0) {
        (options.dailyLimit * 0.4f).roundToInt().coerceAtLeast(4)
    } else {
        4
    }
    val sampleLimit = if (options.dailyLimit > 0) options.dailyLimit else 10
    val samplePercent = if (sampleLimit > 0) {
        (sampleSmoked.toFloat() / sampleLimit * 100f).roundToInt()
    } else {
        40
    }
    val timestampKind = when {
        showPacingPreview -> NotificationPreviewTimestampKind.PACING
        options.showTimer -> NotificationPreviewTimestampKind.TIMER
        else -> NotificationPreviewTimestampKind.JUST_NOW
    }
    return NotificationPreviewSpec(
        showPacingPreview = showPacingPreview,
        sampleSmoked = sampleSmoked,
        sampleLimit = sampleLimit,
        samplePercent = samplePercent,
        timestampKind = timestampKind,
        showProgressBar = !options.isSmokeFreeMode && options.showProgress && sampleLimit > 0,
        showAddAction = !options.isSmokeFreeMode && options.showAddButton,
        showResistAction = options.showResistButton,
    )
}

@Composable
internal fun NotificationLivePreviewCard(
    options: NotificationOptionsState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val spec = remember(options) { resolveNotificationPreviewSpec(options) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            NotificationPreviewHeaderRow(
                isSmokeFreeMode = options.isSmokeFreeMode,
                timestampKind = spec.timestampKind,
            )

            Text(
                text = resolveNotificationPreviewBody(
                    options = options,
                    spec = spec,
                    locale = locale,
                    is24Hour = is24Hour,
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (spec.showProgressBar) {
                LinearProgressIndicator(
                    progress = { spec.samplePercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                )
            }

            if (spec.showAddAction || spec.showResistAction) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (spec.showAddAction) {
                        NotificationPreviewActionChip(
                            iconRes = R.drawable.ic_cigarettebase,
                            label = stringResource(R.string.notification_action_add),
                        )
                    }
                    if (spec.showResistAction) {
                        NotificationPreviewActionChip(
                            iconRes = R.drawable.ic_crosscigarette,
                            label = stringResource(R.string.notification_action_resist),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPreviewHeaderRow(
    isSmokeFreeMode: Boolean,
    timestampKind: NotificationPreviewTimestampKind,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            id = if (isSmokeFreeMode) R.drawable.ic_shield else R.drawable.ic_cigarettebase,
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.notification_title_app_name),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "•",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
            Text(
                text = stringResource(
                    when (timestampKind) {
                        NotificationPreviewTimestampKind.PACING -> R.string.notification_preview_pacing_sample
                        NotificationPreviewTimestampKind.TIMER -> R.string.notification_preview_timer_sample
                        NotificationPreviewTimestampKind.JUST_NOW -> R.string.widget_just_now
                    },
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun resolveNotificationPreviewBody(
    options: NotificationOptionsState,
    spec: NotificationPreviewSpec,
    locale: Locale,
    is24Hour: Boolean,
): String {
    if (options.isSmokeFreeMode) {
        return stringResource(R.string.notification_content_smoke_free, 2)
    }
    val contentText = if (options.showProgress && spec.sampleLimit > 0) {
        stringResource(
            R.string.notification_content_with_limit,
            spec.sampleSmoked,
            spec.sampleLimit,
            spec.samplePercent,
        )
    } else {
        stringResource(R.string.notification_content_no_limit, spec.sampleSmoked)
    }
    val pacingPart = if (spec.showPacingPreview) {
        val sampleTime = remember(locale, is24Hour) {
            LocalizedDateTimeFormatter.formatLocalTime(LocalTime.of(15, 30), locale, is24Hour)
        }
        " • " + stringResource(R.string.pacing_notif_next_at, sampleTime)
    } else {
        ""
    }
    val resistedPart = if (options.showResistButton) {
        stringResource(R.string.notification_content_resisted_count, 2)
    } else {
        ""
    }
    return contentText + pacingPart + resistedPart
}

@Composable
private fun NotificationPreviewActionChip(
    @DrawableRes iconRes: Int,
    label: String,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.subContainer,
        contentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.height(34.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}
