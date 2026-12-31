package com.smokingtracker.ui.registration

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.smokingtracker.ui.RegistrationScreenContent
import com.smokingtracker.ui.theme.AppTheme

@Preview(name = "Goals - Light", showBackground = true)
@Composable
private fun RegistrationGoalsPreview() {
    AppTheme {
        RegistrationScreenContent(onRegister = { }, initialPage = 1)
    }
}

@Preview(name = "Calibration Smoke-Free - Compact RU", locale = "ru", widthDp = 320, fontScale = 1.3f, showBackground = true)
@Composable
private fun RegistrationSmokeFreeCalibrationPreview() {
    AppTheme {
        RegistrationScreenContent(
            onRegister = { },
            initialPage = 2,
            initialGoal = OnboardingGoal.ALREADY_SMOKE_FREE,
        )
    }
}

@Preview(name = "Calibration Track - Compact DE", locale = "de", widthDp = 320, fontScale = 1.3f, showBackground = true)
@Composable
private fun RegistrationTrackCalibrationDePreview() {
    AppTheme {
        RegistrationScreenContent(
            onRegister = { },
            initialPage = 2,
            initialGoal = OnboardingGoal.TRACK_ONLY,
        )
    }
}

@Preview(name = "Calibration Reduce", showBackground = true)
@Composable
private fun RegistrationReduceCalibrationPreview() {
    AppTheme {
        RegistrationScreenContent(
            onRegister = { },
            initialPage = 2,
            initialGoal = OnboardingGoal.REDUCE_AND_QUIT,
        )
    }
}

@Preview(name = "Pack & Currency - Light", showBackground = true)
@Composable
private fun RegistrationPackAndCurrencyPreview() {
    AppTheme {
        RegistrationScreenContent(
            onRegister = { },
            initialPage = 2,
            initialGoal = OnboardingGoal.TRACK_ONLY,
        )
    }
}

@Preview(name = "Notifications - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun RegistrationNotificationsPreview() {
    AppTheme {
        RegistrationScreenContent(
            onRegister = { },
            initialPage = 3,
            initialGoal = OnboardingGoal.TRACK_ONLY,
            includeNotificationsStep = true,
        )
    }
}
