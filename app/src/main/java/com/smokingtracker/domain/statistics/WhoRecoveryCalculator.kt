package com.smokingtracker.domain.statistics

import com.smokingtracker.R
import com.smokingtracker.ui.components.statistics.WhoRecoveryMilestone
import kotlin.math.ceil

data class WhoRecoveryProgress(
    val completedCount: Int,
    val totalCount: Int,
    val overallPercent: Int,
    val nextMilestone: WhoRecoveryMilestone?,
    val nextStageProgress: Float,
    val remainingMinutes: Int,
    val allCompleted: Boolean,
) {
    companion object {
        val EMPTY = WhoRecoveryProgress(
            completedCount = 0,
            totalCount = 12,
            overallPercent = 0,
            nextMilestone = null,
            nextStageProgress = 0f,
            remainingMinutes = 0,
            allCompleted = false,
        )
    }
}

object WhoRecoveryCalculator {

    val DEFAULT_MILESTONES: List<WhoRecoveryMilestone> = listOf(
        WhoRecoveryMilestone(R.string.who_bp_desc, R.string.who_bp_time, 20f),
        WhoRecoveryMilestone(R.string.who_oxygen_desc, R.string.who_oxygen_time, 480f),
        WhoRecoveryMilestone(R.string.who_co_desc, R.string.who_co_time, 720f),
        WhoRecoveryMilestone(R.string.who_heart_attack_desc, R.string.who_heart_attack_time, 1440f),
        WhoRecoveryMilestone(R.string.who_taste_smell_desc, R.string.who_taste_smell_time, 2880f),
        WhoRecoveryMilestone(R.string.who_nicotine_desc, R.string.who_nicotine_time, 4320f),
        WhoRecoveryMilestone(R.string.who_lung_desc, R.string.who_lung_time, 20160f),
        WhoRecoveryMilestone(R.string.who_cough_desc, R.string.who_cough_time, 43200f),
        WhoRecoveryMilestone(R.string.who_circulation_desc, R.string.who_circulation_time, 129600f),
        WhoRecoveryMilestone(R.string.who_cilia_desc, R.string.who_cilia_time, 259200f),
        WhoRecoveryMilestone(R.string.who_bronchi_desc, R.string.who_bronchi_time, 388800f),
        WhoRecoveryMilestone(R.string.who_coronary_desc, R.string.who_coronary_time, 525600f),
    )

    fun calculateProgress(
        elapsedMinutes: Float,
        hasAnchor: Boolean,
        milestones: List<WhoRecoveryMilestone> = DEFAULT_MILESTONES,
    ): WhoRecoveryProgress {
        if (milestones.isEmpty()) {
            return WhoRecoveryProgress(
                completedCount = 0,
                totalCount = 0,
                overallPercent = 0,
                nextMilestone = null,
                nextStageProgress = 0f,
                remainingMinutes = 0,
                allCompleted = false,
            )
        }
        if (!hasAnchor) {
            return WhoRecoveryProgress(
                completedCount = 0,
                totalCount = milestones.size,
                overallPercent = 0,
                nextMilestone = null,
                nextStageProgress = 0f,
                remainingMinutes = 0,
                allCompleted = false,
            )
        }
        val safeElapsed = elapsedMinutes.takeIf { it.isFinite() }?.coerceAtLeast(0f) ?: 0f
        val completedCount = milestones.count { safeElapsed >= it.targetMinutes }
        val overallPercent = (completedCount * 100) / milestones.size
        val next = milestones.firstOrNull { safeElapsed < it.targetMinutes }
        return if (next != null) {
            val stageProgress = (safeElapsed / next.targetMinutes).coerceIn(0f, 1f)
            val remaining = ceil((next.targetMinutes - safeElapsed).coerceAtLeast(1f)).toInt()
            WhoRecoveryProgress(
                completedCount = completedCount,
                totalCount = milestones.size,
                overallPercent = overallPercent,
                nextMilestone = next,
                nextStageProgress = stageProgress,
                remainingMinutes = remaining,
                allCompleted = false,
            )
        } else {
            WhoRecoveryProgress(
                completedCount = milestones.size,
                totalCount = milestones.size,
                overallPercent = 100,
                nextMilestone = milestones.last(),
                nextStageProgress = 1f,
                remainingMinutes = 0,
                allCompleted = true,
            )
        }
    }
}
