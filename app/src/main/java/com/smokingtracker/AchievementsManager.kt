package com.smokingtracker

import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.domain.statistics.SmokeFreeAnchorResolver
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class AchievementCategory(val titleResId: Int) {
    NO_SMOKE(R.string.ach_category_nosmoke),
    WILLPOWER(R.string.ach_category_willpower),
    LOGIN(R.string.ach_category_login),
    SECRET(R.string.ach_category_secret)
}

data class AchievementContext(
    val timeWithoutSmoking: Long,
    val entries: List<Long>,
    val launches: List<Long>,
    val resistedEntries: List<Long> = emptyList(),
    val dailyLimit: Int = 0,
    val hasMadeBackup: Boolean = false,
    val hasChangedPackPrice: Boolean = false,
    val hasCancelledWithin10s: Boolean = false,
    val hasCompletedMindfulPause: Boolean = false,
    val themeLangChangesToday: Int = 0,
    val analyticsVisitsToday: Int = 0,
    val nowMillis: Long = System.currentTimeMillis(),
    val zoneId: ZoneId = ZoneId.systemDefault(),
    val appMode: AppMode = AppMode.TRACKING,
    val quitDateMillis: Long = 0L,
    val useLaunchFallbackWhenEmpty: Boolean = true
) {
    internal val sortedEntries: List<Long> by lazy(LazyThreadSafetyMode.NONE) {
        if (entries.isAscending()) entries else entries.sorted()
    }

    internal val sortedLaunches: List<Long> by lazy(LazyThreadSafetyMode.NONE) {
        if (launches.isAscending()) launches else launches.sorted()
    }

    internal val sortedResistedEntries: List<Long> by lazy(LazyThreadSafetyMode.NONE) {
        val valid = resistedEntries.filter { it in 1L..nowMillis }
        if (valid.isAscending()) valid else valid.sorted()
    }

    internal val maxConsecutiveLaunchDays: Int by lazy(LazyThreadSafetyMode.NONE) {
        AchievementsManager.calculateMaxConsecutiveDays(sortedLaunches, zoneId)
    }

    internal val maxSmokeFreeDurationMs: Long by lazy(LazyThreadSafetyMode.NONE) {
        maxOf(
            timeWithoutSmoking.coerceAtLeast(0L),
            AchievementsManager.calculateMaxSmokeFreeDuration(
                sortedEntries = sortedEntries,
                sortedLaunches = sortedLaunches,
                nowMillis = nowMillis,
                appMode = appMode,
                quitDateMillis = quitDateMillis,
                useLaunchFallbackWhenEmpty = useLaunchFallbackWhenEmpty
            )
        )
    }

    internal val entriesCountByDay: Map<LocalDate, Int> by lazy(LazyThreadSafetyMode.NONE) {
        groupCountByDay(sortedEntries, zoneId)
    }
}

data class AchievementData(
    val id: String,
    val titleResId: Int,
    val descResId: Int,
    val category: AchievementCategory,
    val isSecret: Boolean = false
)

data class NoSmokeMilestone(
    val achievement: AchievementData,
    val targetDays: Int,
    val targetDurationMs: Long
)

data class NextNoSmokeMilestoneState(
    val achievement: AchievementData,
    val targetDurationMs: Long,
    val remainingMs: Long,
    val fraction: Float,
    val isAlreadyUnlocked: Boolean,
    val allMilestonesCompleted: Boolean
)

internal fun List<Long>.isAscending(): Boolean {
    for (i in 1 until size) {
        if (this[i] < this[i - 1]) return false
    }
    return true
}

class AchievementsManager {

    companion object {
        private val NO_SMOKE_TARGET_DAYS: Map<String, Int> = linkedMapOf(
            "nosmoke_1d" to 1,
            "nosmoke_3d" to 3,
            "nosmoke_1w" to 7,
            "nosmoke_1m" to 30,
            "nosmoke_3m" to 90,
            "nosmoke_6m" to 180,
            "nosmoke_1y" to 365
        )

        private val WILLPOWER_RESIST_TARGETS: Map<String, Int> = linkedMapOf(
            "resist_1" to 1,
            "resist_10" to 10,
            "resist_50" to 50,
            "resist_100" to 100
        )

        private val DEFAULT_ACHIEVEMENTS: List<AchievementData> = listOf(
            AchievementData("login_1", R.string.ach_curiosity_title, R.string.ach_curiosity_desc, AchievementCategory.LOGIN),
            AchievementData("login_3", R.string.ach_interest_title, R.string.ach_interest_desc, AchievementCategory.LOGIN),
            AchievementData("login_7", R.string.ach_exploration_title, R.string.ach_exploration_desc, AchievementCategory.LOGIN),
            AchievementData("login_30", R.string.ach_discipline_title, R.string.ach_discipline_desc, AchievementCategory.LOGIN),
            AchievementData("login_90", R.string.ach_habit_title, R.string.ach_habit_desc, AchievementCategory.LOGIN),
            AchievementData("login_180", R.string.ach_dedication_title, R.string.ach_dedication_desc, AchievementCategory.LOGIN),
            AchievementData("login_365", R.string.ach_statistics_title, R.string.ach_statistics_desc, AchievementCategory.LOGIN),
            AchievementData("nosmoke_1d", R.string.ach_nosmoke_1d_title, R.string.ach_nosmoke_1d_desc, AchievementCategory.NO_SMOKE),
            AchievementData("nosmoke_3d", R.string.ach_nosmoke_3d_title, R.string.ach_nosmoke_3d_desc, AchievementCategory.NO_SMOKE),
            AchievementData("nosmoke_1w", R.string.ach_nosmoke_1w_title, R.string.ach_nosmoke_1w_desc, AchievementCategory.NO_SMOKE),
            AchievementData("nosmoke_1m", R.string.ach_nosmoke_1m_title, R.string.ach_nosmoke_1m_desc, AchievementCategory.NO_SMOKE),
            AchievementData("nosmoke_3m", R.string.ach_nosmoke_3m_title, R.string.ach_nosmoke_3m_desc, AchievementCategory.NO_SMOKE),
            AchievementData("nosmoke_6m", R.string.ach_nosmoke_6m_title, R.string.ach_nosmoke_6m_desc, AchievementCategory.NO_SMOKE),
            AchievementData("nosmoke_1y", R.string.ach_nosmoke_1y_title, R.string.ach_nosmoke_1y_desc, AchievementCategory.NO_SMOKE),
            AchievementData("resist_1", R.string.ach_resist_1_title, R.string.ach_resist_1_desc, AchievementCategory.WILLPOWER),
            AchievementData("resist_10", R.string.ach_resist_10_title, R.string.ach_resist_10_desc, AchievementCategory.WILLPOWER),
            AchievementData("resist_50", R.string.ach_resist_50_title, R.string.ach_resist_50_desc, AchievementCategory.WILLPOWER),
            AchievementData("resist_100", R.string.ach_resist_100_title, R.string.ach_resist_100_desc, AchievementCategory.WILLPOWER),
            AchievementData("mindful_1", R.string.ach_mindful_1_title, R.string.ach_mindful_1_desc, AchievementCategory.WILLPOWER),
            AchievementData("secret_archivist", R.string.ach_archivist_title, R.string.ach_archivist_desc, AchievementCategory.SECRET, isSecret = true),
            AchievementData("secret_inflation", R.string.ach_inflation_title, R.string.ach_inflation_desc, AchievementCategory.SECRET, isSecret = true)
        )

        private val DEFAULT_NO_SMOKE_MILESTONES: List<NoSmokeMilestone> = DEFAULT_ACHIEVEMENTS
            .mapNotNull { achievement ->
                val days = NO_SMOKE_TARGET_DAYS[achievement.id] ?: return@mapNotNull null
                NoSmokeMilestone(
                    achievement = achievement,
                    targetDays = days,
                    targetDurationMs = TimeUnit.DAYS.toMillis(days.toLong())
                )
            }

        fun nextNoSmokeMilestone(
            elapsedMillis: Long,
            unlockedAchievements: Set<String> = emptySet()
        ): NextNoSmokeMilestoneState? {
            if (elapsedMillis < 0L) return null
            val next = DEFAULT_NO_SMOKE_MILESTONES.firstOrNull { elapsedMillis < it.targetDurationMs }
            if (next != null) {
                val remaining = (next.targetDurationMs - elapsedMillis).coerceAtLeast(0L)
                val fraction = (elapsedMillis.toFloat() / next.targetDurationMs.toFloat()).coerceIn(0f, 1f)
                return NextNoSmokeMilestoneState(
                    achievement = next.achievement,
                    targetDurationMs = next.targetDurationMs,
                    remainingMs = remaining,
                    fraction = fraction,
                    isAlreadyUnlocked = next.achievement.id in unlockedAchievements,
                    allMilestonesCompleted = false
                )
            }
            val finalMilestone = DEFAULT_NO_SMOKE_MILESTONES.lastOrNull() ?: return null
            return NextNoSmokeMilestoneState(
                achievement = finalMilestone.achievement,
                targetDurationMs = finalMilestone.targetDurationMs,
                remainingMs = 0L,
                fraction = 1f,
                isAlreadyUnlocked = finalMilestone.achievement.id in unlockedAchievements,
                allMilestonesCompleted = true
            )
        }

        fun findFirstReachedLockedNoSmokeId(
            elapsedMillis: Long,
            unlockedAchievements: Set<String>
        ): String? {
            if (elapsedMillis < 0L) return null
            return DEFAULT_NO_SMOKE_MILESTONES.firstOrNull { milestone ->
                elapsedMillis >= milestone.targetDurationMs &&
                    milestone.achievement.id !in unlockedAchievements
            }?.achievement?.id
        }

        internal fun calculateMaxConsecutiveDays(
            dates: List<Long>,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Int {
            if (dates.isEmpty()) return 0
            val sorted = if (dates.isAscending()) dates else dates.sorted()
            var prevDay = toLocalDate(sorted[0], zoneId)
            var currentStreak = 1
            var maxStreak = 1

            for (i in 1 until sorted.size) {
                val day = toLocalDate(sorted[i], zoneId)
                if (day == prevDay) continue
                val daysDiff = daysBetween(prevDay, day)
                if (daysDiff == 1L) {
                    currentStreak++
                    if (currentStreak > maxStreak) maxStreak = currentStreak
                } else if (daysDiff > 1L) {
                    currentStreak = 1
                }
                prevDay = day
            }
            return maxStreak
        }

        internal fun calculateMaxSmokeFreeDuration(
            sortedEntries: List<Long>,
            sortedLaunches: List<Long>,
            nowMillis: Long,
            appMode: AppMode = AppMode.TRACKING,
            quitDateMillis: Long = 0L,
            useLaunchFallbackWhenEmpty: Boolean = true
        ): Long {
            val filteredEntries = sortedEntries.filter { it in 1L..nowMillis }
            val filteredLaunches = sortedLaunches.filter { it in 1L..nowMillis }
            val entries = if (filteredEntries.isAscending()) filteredEntries else filteredEntries.sorted()
            val launches = if (filteredLaunches.isAscending()) filteredLaunches else filteredLaunches.sorted()
            val firstLaunch = launches.firstOrNull()

            if (appMode == AppMode.SMOKE_FREE) {
                val validQuitDate = quitDateMillis.takeIf { it in 1L..nowMillis }
                var maxDuration = SmokeFreeAnchorResolver.resolveElapsedSmokeFreeMillis(
                    appMode = AppMode.SMOKE_FREE,
                    quitDateMillis = quitDateMillis,
                    lastSmokedTimestamp = entries.lastOrNull(),
                    firstAppLaunchMillis = firstLaunch,
                    nowMillis = nowMillis
                )
                if (validQuitDate != null) {
                    val preQuit = entries.filter { it < validQuitDate }
                    val postQuit = entries.filter { it >= validQuitDate }
                    for (i in 0 until preQuit.size - 1) {
                        val gap = (preQuit[i + 1] - preQuit[i]).coerceAtLeast(0L)
                        if (gap > maxDuration) maxDuration = gap
                    }
                    postQuit.firstOrNull()?.let { firstPostQuit ->
                        val preRelapseGap = (firstPostQuit - validQuitDate).coerceAtLeast(0L)
                        if (preRelapseGap > maxDuration) maxDuration = preRelapseGap
                    }
                    for (i in 0 until postQuit.size - 1) {
                        val gap = (postQuit[i + 1] - postQuit[i]).coerceAtLeast(0L)
                        if (gap > maxDuration) maxDuration = gap
                    }
                } else {
                    for (i in 0 until entries.size - 1) {
                        val gap = (entries[i + 1] - entries[i]).coerceAtLeast(0L)
                        if (gap > maxDuration) maxDuration = gap
                    }
                }
                return maxDuration
            }

            if (entries.isEmpty()) {
                return if (useLaunchFallbackWhenEmpty && firstLaunch != null) {
                    (nowMillis - firstLaunch).coerceAtLeast(0L)
                } else {
                    0L
                }
            }

            var maxDuration = (nowMillis - entries.last()).coerceAtLeast(0L)
            if (useLaunchFallbackWhenEmpty && firstLaunch != null) {
                val initialGap = (entries.first() - firstLaunch).coerceAtLeast(0L)
                if (initialGap > maxDuration) maxDuration = initialGap
            }
            for (i in 0 until entries.size - 1) {
                val gap = (entries[i + 1] - entries[i]).coerceAtLeast(0L)
                if (gap > maxDuration) maxDuration = gap
            }
            return maxDuration
        }
    }

    val achievementsList: List<AchievementData> = DEFAULT_ACHIEVEMENTS

    private val achievementsById: Map<String, AchievementData> = achievementsList.associateBy { it.id }

    fun getAchievementById(id: String): AchievementData? = achievementsById[id]

    private val conditions: Map<String, (AchievementContext) -> Boolean> = buildMap {
        put("login_1") { ctx -> ctx.sortedLaunches.isNotEmpty() }
        put("login_3") { ctx -> ctx.maxConsecutiveLaunchDays >= 3 }
        put("login_7") { ctx -> ctx.maxConsecutiveLaunchDays >= 7 }
        put("login_30") { ctx -> ctx.maxConsecutiveLaunchDays >= 30 }
        put("login_90") { ctx -> ctx.maxConsecutiveLaunchDays >= 90 }
        put("login_180") { ctx -> ctx.maxConsecutiveLaunchDays >= 180 }
        put("login_365") { ctx -> ctx.maxConsecutiveLaunchDays >= 365 }
        NO_SMOKE_TARGET_DAYS.forEach { (id, days) ->
            val targetMs = TimeUnit.DAYS.toMillis(days.toLong())
            put(id) { ctx -> hasSmokeFreeDuration(ctx, targetMs) }
        }
        WILLPOWER_RESIST_TARGETS.forEach { (id, target) ->
            put(id) { ctx -> ctx.sortedResistedEntries.size >= target }
        }
        put("mindful_1") { ctx -> ctx.hasCompletedMindfulPause }
        put("secret_archivist") { ctx -> ctx.hasMadeBackup }
        put("secret_inflation") { ctx -> ctx.hasChangedPackPrice }
    }

    private fun hasSmokeFreeDuration(ctx: AchievementContext, duration: Long): Boolean {
        return ctx.maxSmokeFreeDurationMs >= duration
    }

    fun calculateUnlockedAchievements(ctx: AchievementContext): Set<String> {
        val unlocked = mutableSetOf<String>()
        for (achievement in achievementsList) {
            val condition = conditions[achievement.id]
            if (condition?.invoke(ctx) == true) {
                unlocked.add(achievement.id)
            }
        }
        return unlocked
    }

    fun calculateUnlockedAchievements(
        entries: List<Long>,
        launches: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): Set<String> {
        val sortedEntries = if (entries.isAscending()) entries else entries.sorted()
        val sortedLaunches = if (launches.isAscending()) launches else launches.sorted()
        val lastEntry = sortedEntries.lastOrNull()
        val timeWithoutSmoking = if (lastEntry != null) {
            (nowMillis - lastEntry).coerceAtLeast(0L)
        } else {
            val firstLaunch = sortedLaunches.firstOrNull()
            if (firstLaunch != null) (nowMillis - firstLaunch).coerceAtLeast(0L) else 0L
        }
        val ctx = AchievementContext(
            timeWithoutSmoking = timeWithoutSmoking,
            entries = sortedEntries,
            launches = sortedLaunches,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
        return calculateUnlockedAchievements(ctx)
    }

    data class AchievementProgress(
        val fraction: Float,
        val currentDisplay: String,
        val targetDisplay: String,
        val remainingDisplay: String? = null,
        val remainingDurationMs: Long? = null,
        val remainingDays: Int? = null
    )

    fun getAchievementProgress(
        achievementId: String,
        entries: List<Long>,
        launches: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L,
        useLaunchFallbackWhenEmpty: Boolean = true,
        resistedEntries: List<Long> = emptyList(),
        hasCompletedMindfulPause: Boolean = false
    ): AchievementProgress {
        val noSmokeTargetDays = NO_SMOKE_TARGET_DAYS[achievementId]
        if (noSmokeTargetDays != null) {
            val bestSmokeFreeMs = calculateMaxSmokeFreeDuration(
                sortedEntries = entries,
                sortedLaunches = launches,
                nowMillis = nowMillis,
                appMode = appMode,
                quitDateMillis = quitDateMillis,
                useLaunchFallbackWhenEmpty = useLaunchFallbackWhenEmpty
            )
            if (achievementId == "nosmoke_1d") {
                val targetMillis = TimeUnit.DAYS.toMillis(1)
                val smokeFreeHours = (bestSmokeFreeMs / TimeUnit.HOURS.toMillis(1)).toInt()
                val fraction = (bestSmokeFreeMs.toFloat() / targetMillis).coerceIn(0f, 1f)
                val cappedHours = smokeFreeHours.coerceIn(0, 24)
                val remainingHours = (24 - cappedHours).coerceAtLeast(0)
                val remainingMs = (targetMillis - bestSmokeFreeMs).coerceAtLeast(0L)
                return AchievementProgress(
                    fraction = fraction,
                    currentDisplay = "${cappedHours}h",
                    targetDisplay = "24h",
                    remainingDisplay = if (remainingHours > 0) "${remainingHours}h" else null,
                    remainingDurationMs = remainingMs.takeIf { it > 0L }
                )
            }
            val smokeFreeDays = (bestSmokeFreeMs / TimeUnit.DAYS.toMillis(1)).toInt()
            return calcSmokeFreeDaysProgress(bestSmokeFreeMs, smokeFreeDays, noSmokeTargetDays)
        }

        val resistTarget = WILLPOWER_RESIST_TARGETS[achievementId]
        if (resistTarget != null) {
            val validCount = resistedEntries.count { it in 1L..nowMillis }
            val capped = validCount.coerceIn(0, resistTarget)
            val fraction = (capped.toFloat() / resistTarget).coerceIn(0f, 1f)
            val rem = (resistTarget - capped).coerceAtLeast(0)
            return AchievementProgress(
                fraction = fraction,
                currentDisplay = "$capped",
                targetDisplay = "$resistTarget",
                remainingDisplay = if (rem > 0) "$rem" else null
            )
        }

        return when (achievementId) {
            "mindful_1" -> {
                val curr = if (hasCompletedMindfulPause) 1 else 0
                AchievementProgress(
                    fraction = curr.toFloat(),
                    currentDisplay = "$curr",
                    targetDisplay = "1",
                    remainingDisplay = if (curr == 0) "1" else null
                )
            }
            "login_1" -> {
                val curr = if (launches.isNotEmpty()) 1 else 0
                AchievementProgress(curr.toFloat(), "$curr", "1")
            }
            "login_3" -> calcLoginProgress(launches, 3, zoneId)
            "login_7" -> calcLoginProgress(launches, 7, zoneId)
            "login_30" -> calcLoginProgress(launches, 30, zoneId)
            "login_90" -> calcLoginProgress(launches, 90, zoneId)
            "login_180" -> calcLoginProgress(launches, 180, zoneId)
            "login_365" -> calcLoginProgress(launches, 365, zoneId)
            else -> AchievementProgress(0f, "0", "1")
        }
    }

    private fun calcLoginProgress(
        dates: List<Long>,
        target: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AchievementProgress {
        val maxStreak = calculateMaxConsecutiveDays(dates, zoneId).coerceAtMost(target)
        val fraction = (maxStreak.toFloat() / target).coerceIn(0f, 1f)
        val rem = (target - maxStreak).coerceAtLeast(0)
        return AchievementProgress(
            fraction = fraction,
            currentDisplay = "$maxStreak",
            targetDisplay = "$target",
            remainingDisplay = if (rem > 0) "$rem" else null,
            remainingDays = rem.takeIf { it > 0 }
        )
    }

    private fun calcSmokeFreeDaysProgress(
        bestSmokeFreeMs: Long,
        currentDays: Int,
        targetDays: Int
    ): AchievementProgress {
        val targetMillis = TimeUnit.DAYS.toMillis(targetDays.toLong())
        val fraction = (bestSmokeFreeMs.toFloat() / targetMillis).coerceIn(0f, 1f)
        val cappedDays = currentDays.coerceIn(0, targetDays)
        val rem = (targetDays - cappedDays).coerceAtLeast(0)
        val remainingMs = (targetMillis - bestSmokeFreeMs).coerceAtLeast(0L)
        return AchievementProgress(
            fraction = fraction,
            currentDisplay = "$cappedDays",
            targetDisplay = "$targetDays",
            remainingDisplay = if (rem > 0) "$rem" else null,
            remainingDurationMs = remainingMs.takeIf { it > 0L },
            remainingDays = rem.takeIf { it > 0 }
        )
    }

    fun progressFraction(
        achievementId: String,
        entries: List<Long>,
        launches: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L,
        useLaunchFallbackWhenEmpty: Boolean = true,
        resistedEntries: List<Long> = emptyList(),
        hasCompletedMindfulPause: Boolean = false
    ): Float {
        return getAchievementProgress(
            achievementId = achievementId,
            entries = entries,
            launches = launches,
            zoneId = zoneId,
            nowMillis = nowMillis,
            appMode = appMode,
            quitDateMillis = quitDateMillis,
            useLaunchFallbackWhenEmpty = useLaunchFallbackWhenEmpty,
            resistedEntries = resistedEntries,
            hasCompletedMindfulPause = hasCompletedMindfulPause
        ).fraction
    }

    fun estimateHistoricalUnlockTimestamp(
        achievementId: String,
        entries: List<Long>,
        launches: List<Long>,
        dailyLimit: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L,
        useLaunchFallbackWhenEmpty: Boolean = true,
        resistedEntries: List<Long> = emptyList(),
        hasCompletedMindfulPause: Boolean = false
    ): Long? {
        val sortedEntries = if (entries.isAscending()) entries else entries.sorted()
        val sortedLaunches = if (launches.isAscending()) launches else launches.sorted()
        val sortedValidResisted = resistedEntries.filter { it in 1L..nowMillis }.let {
            if (it.isAscending()) it else it.sorted()
        }

        NO_SMOKE_TARGET_DAYS[achievementId]?.let { targetDays ->
            return findSmokeFreeCrossingDate(
                sortedEntries = sortedEntries,
                sortedLaunches = sortedLaunches,
                duration = TimeUnit.DAYS.toMillis(targetDays.toLong()),
                nowMillis = nowMillis,
                appMode = appMode,
                quitDateMillis = quitDateMillis,
                useLaunchFallbackWhenEmpty = useLaunchFallbackWhenEmpty
            )
        }

        WILLPOWER_RESIST_TARGETS[achievementId]?.let { targetCount ->
            return sortedValidResisted.getOrNull(targetCount - 1)
        }

        return when (achievementId) {
            "login_1" -> sortedLaunches.firstOrNull() ?: sortedEntries.firstOrNull()
            "login_3" -> findStreakDate(sortedLaunches, 3, zoneId)
            "login_7" -> findStreakDate(sortedLaunches, 7, zoneId)
            "login_30" -> findStreakDate(sortedLaunches, 30, zoneId)
            "login_90" -> findStreakDate(sortedLaunches, 90, zoneId)
            "login_180" -> findStreakDate(sortedLaunches, 180, zoneId)
            "login_365" -> findStreakDate(sortedLaunches, 365, zoneId)
            "mindful_1" -> if (hasCompletedMindfulPause) nowMillis else null
            else -> null
        }
    }

    internal fun findStreakDate(
        dates: List<Long>,
        targetDays: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (targetDays <= 0 || dates.isEmpty()) return null
        val sorted = if (dates.isAscending()) dates else dates.sorted()
        if (targetDays == 1) return sorted.first()

        var prevDay = toLocalDate(sorted[0], zoneId)
        var currentStreak = 1

        for (i in 1 until sorted.size) {
            val ts = sorted[i]
            val day = toLocalDate(ts, zoneId)
            if (day == prevDay) continue
            val daysDiff = daysBetween(prevDay, day)
            if (daysDiff == 1L) {
                currentStreak++
                if (currentStreak >= targetDays) {
                    return ts
                }
            } else if (daysDiff > 1L) {
                currentStreak = 1
            }
            prevDay = day
        }
        return null
    }

    private fun findSmokeFreeCrossingDate(
        sortedEntries: List<Long>,
        sortedLaunches: List<Long>,
        duration: Long,
        nowMillis: Long,
        appMode: AppMode = AppMode.TRACKING,
        quitDateMillis: Long = 0L,
        useLaunchFallbackWhenEmpty: Boolean = true
    ): Long? {
        val validEntries = sortedEntries.filter { it in 1L..nowMillis }
        val validLaunches = sortedLaunches.filter { it in 1L..nowMillis }
        val firstLaunch = validLaunches.firstOrNull()
        if (appMode == AppMode.SMOKE_FREE) {
            val validQuitDate = quitDateMillis.takeIf { it in 1L..nowMillis }
            val candidates = ArrayList<Long>()
            if (validQuitDate != null) {
                val preQuit = validEntries.filter { it < validQuitDate }
                val postQuit = validEntries.filter { it >= validQuitDate }
                for (i in 0 until preQuit.size - 1) {
                    val gap = preQuit[i + 1] - preQuit[i]
                    if (gap >= duration) {
                        candidates.add((preQuit[i] + duration).coerceAtMost(nowMillis))
                    }
                }
                val firstPostQuit = postQuit.firstOrNull()
                if (firstPostQuit != null && firstPostQuit - validQuitDate >= duration) {
                    candidates.add((validQuitDate + duration).coerceAtMost(nowMillis))
                }
                for (i in 0 until postQuit.size - 1) {
                    val gap = postQuit[i + 1] - postQuit[i]
                    if (gap >= duration) {
                        candidates.add((postQuit[i] + duration).coerceAtMost(nowMillis))
                    }
                }
                val activeStart = postQuit.lastOrNull() ?: validQuitDate
                if (nowMillis - activeStart >= duration) {
                    candidates.add((activeStart + duration).coerceAtMost(nowMillis))
                }
            } else {
                for (i in 0 until validEntries.size - 1) {
                    val gap = validEntries[i + 1] - validEntries[i]
                    if (gap >= duration) {
                        candidates.add((validEntries[i] + duration).coerceAtMost(nowMillis))
                    }
                }
                val anchor = SmokeFreeAnchorResolver.resolveTimerAnchorMillis(
                    appMode = AppMode.SMOKE_FREE,
                    quitDateMillis = quitDateMillis,
                    lastSmokedTimestamp = validEntries.lastOrNull(),
                    firstAppLaunchMillis = firstLaunch,
                    nowMillis = nowMillis
                )
                if (anchor != null && nowMillis - anchor >= duration) {
                    candidates.add((anchor + duration).coerceAtMost(nowMillis))
                }
            }
            return candidates.minOrNull()
        }

        if (validEntries.isEmpty()) {
            if (!useLaunchFallbackWhenEmpty || firstLaunch == null) return null
            return if (nowMillis - firstLaunch >= duration) {
                (firstLaunch + duration).coerceAtMost(nowMillis)
            } else {
                null
            }
        }

        if (useLaunchFallbackWhenEmpty && firstLaunch != null && validEntries.first() - firstLaunch >= duration) {
            return firstLaunch + duration
        }
        for (i in 0 until validEntries.size - 1) {
            val gap = validEntries[i + 1] - validEntries[i]
            if (gap >= duration) {
                return validEntries[i] + duration
            }
        }
        val lastEntry = validEntries.last()
        if (nowMillis - lastEntry >= duration) {
            return (lastEntry + duration).coerceAtMost(nowMillis)
        }
        return null
    }
}
