package com.smokingtracker.ui.achievements.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.smokingtracker.AchievementCategory
import com.smokingtracker.AchievementData
import com.smokingtracker.R
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoryFilterRow(
    allAchievements: List<AchievementData>,
    unlockedAchievements: Set<String>,
    selectedCategory: AchievementCategory?,
    onSelectCategory: (AchievementCategory?) -> Unit,
    modifier: Modifier = Modifier
) {
    val vibrationEnabled = LocalVibrationEnabled.current
    val haptic = LocalHapticFeedback.current
    val categories = remember {
        listOf(
            null,
            AchievementCategory.NO_SMOKE,
            AchievementCategory.WILLPOWER,
            AchievementCategory.LOGIN,
            AchievementCategory.SECRET
        )
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        contentPadding = PaddingValues(vertical = Spacing.xs)
    ) {
        items(categories, key = { it?.name ?: "ALL" }) { category ->
            val isSelected = selectedCategory == category
            val title = if (category == null) {
                stringResource(R.string.ach_category_all)
            } else {
                stringResource(category.titleResId)
            }

            val matchingAchievements = remember(category, allAchievements) {
                if (category == null) allAchievements else allAchievements.filter { it.category == category }
            }
            val countUnlocked = remember(matchingAchievements, unlockedAchievements) {
                matchingAchievements.count { unlockedAchievements.contains(it.id) }
            }

            ToggleButton(
                checked = isSelected,
                onCheckedChange = {
                    if (!isSelected) {
                        HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                    }
                    onSelectCategory(category)
                },
                modifier = Modifier.semantics { role = Role.RadioButton }
            ) {
                Text(stringResource(R.string.ach_filter_label, title, countUnlocked, matchingAchievements.size), maxLines = 1)
            }
        }
    }
}
