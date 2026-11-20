package com.smokingtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.AchievementCategory
import com.smokingtracker.AchievementsManager
import com.smokingtracker.AchievementsViewModel
import com.smokingtracker.R
import com.smokingtracker.StatisticsManager
import com.smokingtracker.ui.achievements.components.AchievementBentoCard
import com.smokingtracker.ui.achievements.components.AchievementGridTile
import com.smokingtracker.ui.achievements.components.AchievementHeroSection
import com.smokingtracker.ui.achievements.components.CategoryFilterRow
import com.smokingtracker.ui.achievements.sheets.AchievementDetailBottomSheet
import com.smokingtracker.ui.components.entrance
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AchievementsScreen(viewModel: AchievementsViewModel = koinViewModel(), onBack: () -> Unit) {
    val entries by viewModel.smokingEntries.collectAsStateWithLifecycle()
    val launches by viewModel.appLaunchDates.collectAsStateWithLifecycle()
    val unlockedAchievements by viewModel.unlockedAchievements.collectAsStateWithLifecycle()
    val achievementUnlockDates by viewModel.achievementUnlockDates.collectAsStateWithLifecycle()

    var isGridView by rememberSaveable { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.my_achievements)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                    }
                },
                actions = {
                    IconButton(onClick = { isGridView = !isGridView }) {
                        Icon(
                            imageVector = if (isGridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                            contentDescription = stringResource(if (isGridView) R.string.ach_view_list else R.string.ach_view_grid)
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        }
    ) { paddingValues ->
        AchievementsTab(
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            entries = entries,
            launches = launches,
            unlockedAchievements = unlockedAchievements,
            achievementUnlockDates = achievementUnlockDates,
            isGridView = isGridView,
            achievementsManager = viewModel.achievementsManager,
            statisticsManager = viewModel.statisticsManager
        )
    }
}

@Composable
fun AchievementsTab(
    modifier: Modifier = Modifier,
    entries: List<Long>,
    launches: List<Long> = emptyList(),
    unlockedAchievements: Set<String>,
    achievementUnlockDates: Map<String, Long> = emptyMap(),
    isGridView: Boolean = false,
    achievementsManager: AchievementsManager = koinInject(),
    statisticsManager: StatisticsManager = koinInject()
) {
    val manager = achievementsManager
    val allAchievements = remember(manager) { manager.achievementsList }

    val smokeFreeStreakDays by produceState(initialValue = 0, entries, launches, statisticsManager) {
        value = statisticsManager.currentSmokeFreeStreakDaysAsync(
            entries = entries,
            trackingStartMillis = launches.minOrNull()
        )
    }

    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = remember(selectedCategoryName) {
        selectedCategoryName?.let { name -> AchievementCategory.entries.find { it.name == name } }
    }
    var detailAchievementId by rememberSaveable { mutableStateOf<String?>(null) }
    val detailAchievement = remember(detailAchievementId, allAchievements) {
        detailAchievementId?.let { id -> allAchievements.find { it.id == id } }
    }

    val displayedAchievements = remember(selectedCategory, allAchievements) {
        if (selectedCategory == null) {
            allAchievements
        } else {
            allAchievements.filter { it.category == selectedCategory }
        }
    }

    val appearedItemKeys = remember { mutableStateMapOf<String, Boolean>() }
    var isInitialCascade by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(600L)
        isInitialCascade = false
    }

    val unlockedCount = remember(unlockedAchievements, allAchievements) {
        allAchievements.count { unlockedAchievements.contains(it.id) }
    }

    val listState = rememberLazyListState()
    val rows = remember(displayedAchievements) {
        displayedAchievements.chunked(3)
    }

    // List cards form one segmented group (2dp gap); hero and filters keep a 12dp gap in both modes.
    val itemGap = if (isGridView) Spacing.md else ListItemDefaults.SegmentedGap
    val sectionGap = Modifier.padding(bottom = Spacing.md - itemGap)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(itemGap)
    ) {
        item(key = "hero_section") {
            val heroKey = "hero_section"
            val heroAppeared = appearedItemKeys[heroKey] == true
            AchievementHeroSection(
                smokeFreeStreakDays = smokeFreeStreakDays,
                unlockedCount = unlockedCount,
                totalCount = allAchievements.size,
                modifier = sectionGap.entrance(
                    index = 0,
                    alreadyAppeared = heroAppeared,
                    delayMs = 0L,
                    onAppeared = { appearedItemKeys[heroKey] = true }
                )
            )
        }

        item(key = "filter_row") {
            val filterKey = "filter_row"
            val filterAppeared = appearedItemKeys[filterKey] == true
            CategoryFilterRow(
                allAchievements = allAchievements,
                unlockedAchievements = unlockedAchievements,
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategoryName = it?.name },
                modifier = sectionGap.entrance(
                    index = 1,
                    alreadyAppeared = filterAppeared,
                    delayMs = if (isInitialCascade) 36L else 0L,
                    onAppeared = { appearedItemKeys[filterKey] = true }
                )
            )
        }

        if (isGridView) {
            itemsIndexed(
                items = rows,
                key = { _, row -> "grid_row_${row.first().id}" }
            ) { rowIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    for ((colIndex, achievement) in row.withIndex()) {
                        val itemIndex = rowIndex * 3 + colIndex
                        val isUnlocked = unlockedAchievements.contains(achievement.id)
                        val progress = remember(achievement.id, entries, launches) {
                            manager.getAchievementProgress(achievement.id, entries, launches)
                        }
                        val key = achievement.id
                        val alreadyAppeared = !isInitialCascade || appearedItemKeys[key] == true

                        AchievementGridTile(
                            achievement = achievement,
                            isUnlocked = isUnlocked,
                            progressFraction = progress.fraction,
                            unlockTimestamp = achievementUnlockDates[achievement.id],
                            onClick = { detailAchievementId = achievement.id },
                            modifier = Modifier
                                .weight(1f)
                                .entrance(
                                    index = 2 + itemIndex,
                                    alreadyAppeared = alreadyAppeared,
                                    delayMs = if (isInitialCascade) ((2 + itemIndex) * 36L).coerceAtMost(360L) else 0L,
                                    onAppeared = { appearedItemKeys[key] = true }
                                )
                        )
                    }
                    repeat(3 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            itemsIndexed(
                items = displayedAchievements,
                key = { _, achievement -> "bento_${achievement.id}" }
            ) { itemIndex, achievement ->
                val isUnlocked = unlockedAchievements.contains(achievement.id)
                val progress = remember(achievement.id, entries, launches) {
                    manager.getAchievementProgress(achievement.id, entries, launches)
                }
                val key = achievement.id
                val alreadyAppeared = !isInitialCascade || appearedItemKeys[key] == true

                AchievementBentoCard(
                    achievement = achievement,
                    isUnlocked = isUnlocked,
                    progress = progress,
                    unlockTimestamp = achievementUnlockDates[achievement.id],
                    onClick = { detailAchievementId = achievement.id },
                    shape = ListItemDefaults.segmentedShapes(itemIndex, displayedAchievements.size).shape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .entrance(
                            index = 2 + itemIndex,
                            alreadyAppeared = alreadyAppeared,
                            delayMs = if (isInitialCascade) ((2 + itemIndex) * 36L).coerceAtMost(360L) else 0L,
                            onAppeared = { appearedItemKeys[key] = true }
                        )
                )
            }
        }
    }

    detailAchievement?.let { achievement ->
        val isUnlocked = unlockedAchievements.contains(achievement.id)
        val progress = remember(achievement.id, entries, launches) {
            manager.getAchievementProgress(achievement.id, entries, launches)
        }

        AchievementDetailBottomSheet(
            achievement = achievement,
            isUnlocked = isUnlocked,
            progress = progress,
            unlockTimestamp = achievementUnlockDates[achievement.id],
            onDismissRequest = { detailAchievementId = null }
        )
    }
}
