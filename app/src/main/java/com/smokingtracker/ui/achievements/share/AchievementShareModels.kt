package com.smokingtracker.ui.achievements.share

import androidx.annotation.StringRes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smokingtracker.AchievementData
import com.smokingtracker.R

enum class ShareCardFormat(
    val widthDp: Dp,
    val heightDp: Dp,
    val widthPx: Int,
    val heightPx: Int,
    @param:StringRes val labelRes: Int,
) {
    POST_4_5(
        widthDp = 360.dp,
        heightDp = 450.dp,
        widthPx = 1080,
        heightPx = 1350,
        labelRes = R.string.ach_share_format_post,
    ),
    STORY_9_16(
        widthDp = 360.dp,
        heightDp = 640.dp,
        widthPx = 1080,
        heightPx = 1920,
        labelRes = R.string.ach_share_format_story,
    ),
}

enum class ShareCardStyle(@param:StringRes val labelRes: Int) {
    TONAL(R.string.ach_share_style_tonal),
    DARK(R.string.ach_share_style_dark),
    LIGHT(R.string.ach_share_style_light),
    CATEGORY(R.string.ach_share_style_category),
}

data class AchievementShareCardData(
    val achievement: AchievementData,
    val unlockTimestamp: Long?,
    val smokeFreeStreakDays: Int,
    val unlockedCount: Int,
    val totalCount: Int,
)
