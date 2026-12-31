package com.smokingtracker.ui.registration.steps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.registration.QuitDatePreset
import com.smokingtracker.ui.registration.RegistrationFormState
import com.smokingtracker.ui.registration.components.PastHabitBaselineControls
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.LocalizedDateTimeFormatter

@Composable
internal fun SmokeFreeSetupStep(
    state: RegistrationFormState,
    onUpdate: ((RegistrationFormState) -> RegistrationFormState) -> Unit,
    onPickCustomQuitDate: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.onboarding_smokefree_setup_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.onboarding_smokefree_setup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SegmentedSelector(
            options = listOf(QuitDatePreset.TODAY, QuitDatePreset.WEEK_AGO, QuitDatePreset.MONTH_AGO),
            selected = state.quitDatePreset,
            onSelect = { preset -> onUpdate { it.copy(quitDatePreset = preset) } },
            itemWeight = { preset ->
                if (preset == QuitDatePreset.TODAY) 0.85f else 1.15f
            },
            label = { preset ->
                stringResource(
                    when (preset) {
                        QuitDatePreset.TODAY -> R.string.onboarding_quit_today
                        QuitDatePreset.WEEK_AGO -> R.string.onboarding_quit_week_ago
                        QuitDatePreset.MONTH_AGO -> R.string.onboarding_quit_month_ago
                    },
                )
            },
        )

        FilledTonalButton(
            onClick = onPickCustomQuitDate,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            val dateText = if (state.quitDatePreset == null) {
                LocalizedDateTimeFormatter.formatMediumDate(state.customQuitDateMillis, locale)
            } else {
                stringResource(R.string.settings_tap_configure)
            }
            Text(
                text = stringResource(R.string.onboarding_quit_custom_date, dateText),
                textAlign = TextAlign.Center,
            )
        }

        SettingsSwitchRow(
            title = stringResource(R.string.onboarding_track_baseline_toggle),
            supporting = stringResource(R.string.onboarding_past_daily_label),
            checked = state.smokeFreeIncludeBaseline,
            onCheckedChange = { enabled -> onUpdate { it.copy(smokeFreeIncludeBaseline = enabled) } },
            index = 0,
            count = 1,
        )

        AnimatedVisibility(
            visible = state.smokeFreeIncludeBaseline,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            PastHabitBaselineControls(
                dailyAvg = state.smokeFreePastAvg,
                onDailyAvgChange = { avg -> onUpdate { it.copy(smokeFreePastAvg = avg) } },
                yearsSmoked = state.smokeFreeBaselineYears,
                onYearsSmokedChange = { years -> onUpdate { it.copy(smokeFreeBaselineYears = years) } },
            )
        }
    }
}
