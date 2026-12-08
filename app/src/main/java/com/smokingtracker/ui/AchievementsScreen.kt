package com.smokingtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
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
import com.smokingtracker.AchievementsUiState
import com.smokingtracker.AchievementsViewModel
import com.smokingtracker.R
import com.smokingtracker.data.preferences.AppMode
import com.smokingtracker.ui.achievements.components.AchievementBentoCard
import com.smokingtracker.ui.achievements.components.AchievementGridTile
import com.smokingtracker.ui.achievements.components.AchievementHeroSection
import com.smokingtracker.ui.achievements.components.CategoryFilterRow
import com.smokingtracker.ui.achievements.sheets.AchievementDetailBottomSheet
import com.smokingtracker.ui.components.entrance
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AchievementsScreen(viewModel: AchievementsViewModel = koinViewModel(), onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var isGridView by rememberSaveable { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.my_achievements),
                onBack = onBack,
                actions = {
                    AppTopBarIconButton(
                        onClick = { isGridView = !isGridView },
                        icon = if (isGridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                        contentDescription = stringResource(
                            if (isGridView) R.string.ach_view_list else R.string.ach_view_grid
                        ),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        }
    ) { paddingValues ->
        AchievementsTab(
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            uiState = uiState,
            isGridView = isGridView,
        )
    }
}

@Composable
fun AchievementsTab(
    modifier: Modifier = Modifier,
    uiState: AchievementsUiState,
    isGridView: Boolean = false,
) {
    val availableItems = remember(uiState.items) {
        uiState.items.filter { it.isAvailableInCurrentMode || it.isUnlocked }
    }
    val availableAchievements = remember(availableItems) {
        availableItems.map { it.achievement }
    }

    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = remember(selectedCategoryName) {
        selectedCategoryName?.let { name -> AchievementCategory.entries.find { it.name == name } }
    }
    var detailAchievementId by rememberSaveable { mutableStateOf<String?>(null) }
    val detailItem = remember(detailAchievementId, uiState.items) {
        detailAchievementId?.let { id -> uiState.items.find { it.achievement.id == id } }
    }

    val displayedAvailableItems = remember(selectedCategory, availableItems) {
        if (selectedCategory == null) {
            availableItems
        } else {
            availableItems.filter { it.achievement.category == selectedCategory }
        }
    }
    val mutedSmokingOnlyItems = remember(selectedCategory, uiState.appMode, uiState.items) {
        if (
            uiState.appMode == AppMode.SMOKE_FREE &&
            (selectedCategory == null || selectedCategory == AchievementCategory.SECRET)
        ) {
            uiState.items.filter { !it.isAvailableInCurrentMode && !it.isUnlocked }
        } else {
            emptyList()
        }
    }

    val appearedItemKeys = remember { mutableStateMapOf<String, Boolean>() }
    var isInitialCascade by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(600L)
        isInitialCascade = false
    }

    val listState = rememberLazyListState()
    val availableRows = remember(displayedAvailableItems) {
        displayedAvailableItems.chunked(3)
    }
    val mutedRows = remember(mutedSmokingOnlyItems) {
        mutedSmokingOnlyItems.chunked(3)
    }

    // List cards form one segmented group (2dp gap); hero and filters keep a 12dp gap in both modes.
    val itemGap = if (isGridView) Spacing.md else ListItemDefaults.SegmentedGap
    val sectionGap = Modifier.padding(bottom = Spacing.md - itemGap)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            top = Spacing.sm,
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + Spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(itemGap)
    ) {
        item(key = "hero_section") {
            val heroKey = "hero_section"
            val heroAppeared = appearedItemKeys[heroKey] == true
            AchievementHeroSection(
                smokeFreeStreakDays = uiState.smokeFreeStreakDays,
                unlockedCount = uiState.unlockedCount,
                totalCount = uiState.totalCount,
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
                allAchievements = availableAchievements,
                unlockedAchievements = uiState.unlockedAchievements,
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
                items = availableRows,
                key = { _, row -> "grid_row_${row.first().achievement.id}" }
            ) { rowIndex, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    for ((colIndex, item) in row.withIndex()) {
                        val itemIndex = rowIndex * 3 + colIndex
                        val achievement = item.achievement
                        val key = achievement.id
                        val alreadyAppeared = !isInitialCascade || appearedItemKeys[key] == true

                        AchievementGridTile(
                            achievement = achievement,
                            isUnlocked = item.isUnlocked,
                            progressFraction = item.progress.fraction,
                            unlockTimestamp = item.unlockDateMillis,
                            onClick = { detailAchievementId = achievement.id },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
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

            if (mutedSmokingOnlyItems.isNotEmpty()) {
                item(key = "smoking_only_section_header") {
                    SettingsSectionHeader(
                        text = stringResource(R.string.ach_section_smoking_only),
                        modifier = Modifier.padding(top = Spacing.sm)
                    )
                }
                itemsIndexed(
                    items = mutedRows,
                    key = { _, row -> "muted_grid_row_${row.first().achievement.id}" }
                ) { _, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        for (item in row) {
                            val achievement = item.achievement
                            AchievementGridTile(
                                achievement = achievement,
                                isUnlocked = false,
                                progressFraction = 0f,
                                isUnavailableInSmokeFree = true,
                                unlockTimestamp = null,
                                onClick = { detailAchievementId = achievement.id },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        repeat(3 - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = displayedAvailableItems,
                key = { _, item -> "bento_${item.achievement.id}" }
            ) { itemIndex, item ->
                val achievement = item.achievement
                val key = achievement.id
                val alreadyAppeared = !isInitialCascade || appearedItemKeys[key] == true

                AchievementBentoCard(
                    achievement = achievement,
                    isUnlocked = item.isUnlocked,
                    progress = item.progress,
                    unlockTimestamp = item.unlockDateMillis,
                    onClick = { detailAchievementId = achievement.id },
                    shape = ListItemDefaults.segmentedShapes(itemIndex, displayedAvailableItems.size).shape,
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

            if (mutedSmokingOnlyItems.isNotEmpty()) {
                item(key = "smoking_only_section_header") {
                    SettingsSectionHeader(
                        text = stringResource(R.string.ach_section_smoking_only),
                        modifier = Modifier.padding(top = Spacing.sm)
                    )
                }
                itemsIndexed(
                    items = mutedSmokingOnlyItems,
                    key = { _, item -> "muted_bento_${item.achievement.id}" }
                ) { itemIndex, item ->
                    AchievementBentoCard(
                        achievement = item.achievement,
                        isUnlocked = false,
                        progress = item.progress,
                        isUnavailableInSmokeFree = true,
                        unlockTimestamp = null,
                        onClick = { detailAchievementId = item.achievement.id },
                        shape = ListItemDefaults.segmentedShapes(itemIndex, mutedSmokingOnlyItems.size).shape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    detailItem?.let { item ->
        AchievementDetailBottomSheet(
            achievement = item.achievement,
            isUnlocked = item.isUnlocked,
            progress = item.progress,
            unlockTimestamp = item.unlockDateMillis,
            isUnavailableInSmokeFree = !item.isAvailableInCurrentMode && !item.isUnlocked,
            onDismissRequest = { detailAchievementId = null }
        )
    }
}
