package com.smokingtracker.ui.achievements.share

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.smokingtracker.AchievementCategory
import com.smokingtracker.AchievementData
import com.smokingtracker.R
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.ui.theme.AppTheme

private val PreviewNoSmokeData = AchievementShareCardData(
    achievement = AchievementData(
        id = "nosmoke_1m",
        titleResId = R.string.ach_nosmoke_1m_title,
        descResId = R.string.ach_nosmoke_1m_desc,
        category = AchievementCategory.NO_SMOKE,
    ),
    unlockTimestamp = 1798200000000L,
    smokeFreeStreakDays = 34,
    unlockedCount = 12,
    totalCount = 21,
)

private val PreviewSecretData = AchievementShareCardData(
    achievement = AchievementData(
        id = "secret_archivist",
        titleResId = R.string.ach_archivist_title,
        descResId = R.string.ach_archivist_desc,
        category = AchievementCategory.SECRET,
        isSecret = true,
    ),
    unlockTimestamp = 1798200000000L,
    smokeFreeStreakDays = 14,
    unlockedCount = 8,
    totalCount = 21,
)

@Preview(name = "Tonal 4:5 Light")
@Preview(name = "Tonal 4:5 Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ShareCardTonalPreview() {
    AppTheme {
        AchievementShareCard(
            data = PreviewNoSmokeData,
            format = ShareCardFormat.POST_4_5,
            style = ShareCardStyle.TONAL,
            showStreak = true,
            colorPreset = ColorPreset.SYSTEM,
        )
    }
}

@Preview(name = "Dark 4:5")
@Composable
private fun ShareCardDarkPreview() {
    AppTheme {
        AchievementShareCard(
            data = PreviewNoSmokeData,
            format = ShareCardFormat.POST_4_5,
            style = ShareCardStyle.DARK,
            showStreak = true,
            colorPreset = ColorPreset.SYSTEM,
        )
    }
}

@Preview(name = "Light 4:5")
@Composable
private fun ShareCardLightPreview() {
    AppTheme {
        AchievementShareCard(
            data = PreviewNoSmokeData,
            format = ShareCardFormat.POST_4_5,
            style = ShareCardStyle.LIGHT,
            showStreak = true,
            colorPreset = ColorPreset.SYSTEM,
        )
    }
}

@Preview(name = "Category 9:16 Secret")
@Composable
private fun ShareCardCategoryStorySecretPreview() {
    AppTheme {
        AchievementShareCard(
            data = PreviewSecretData,
            format = ShareCardFormat.STORY_9_16,
            style = ShareCardStyle.CATEGORY,
            showStreak = true,
            colorPreset = ColorPreset.SYSTEM,
        )
    }
}
