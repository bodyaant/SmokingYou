package com.smokingtracker.ui

import android.content.Context
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.R
import com.smokingtracker.SettingsViewModel
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.settings.SettingsTab
import com.smokingtracker.ui.settings.models.SettingsHubCallbacks
import com.smokingtracker.ui.settings.models.SettingsUiState
import com.smokingtracker.util.LocaleHelper
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalScreen(
    viewModel: SettingsViewModel = koinViewModel(),
    onNavigateToAbout: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onNavigateToAchievements: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToDailyLimit: () -> Unit = {},
    onNavigateToBaseline: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToTriggers: () -> Unit = {},
    onNavigateToWidgets: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val callbacks = remember(
        viewModel,
        onNavigateToAbout,
        onNavigateToAppearance,
        onNavigateToDailyLimit,
        onNavigateToBaseline,
        onNavigateToNotifications,
        onNavigateToTriggers,
        onNavigateToWidgets,
    ) {
        SettingsHubCallbacks(
            onResetBackupState = viewModel::resetBackupOperationState,
            onResetRestoreState = viewModel::resetRestoreOperationState,
            onSwitchToSmokeFreeMode = { quitMillis -> viewModel.switchToSmokeFreeMode(quitMillis) },
            onSwitchToTrackingMode = viewModel::switchToTrackingMode,
            onUpdateQuitDateMillis = { quitMillis -> viewModel.updateQuitDateMillis(quitMillis) },
            onUpdatePackDetails = viewModel::updatePackDetails,
            onBackupData = { uri, onSuccess, onError -> viewModel.backupData(uri, onSuccess, onError) },
            onRestoreData = { uri, onSuccess, onError -> viewModel.restoreData(uri, onSuccess, onError) },
            onRecordLanguageChange = viewModel::recordLanguageChange,
            onNavigateToAbout = onNavigateToAbout,
            onNavigateToAppearance = onNavigateToAppearance,
            onNavigateToDailyLimit = onNavigateToDailyLimit,
            onNavigateToBaseline = onNavigateToBaseline,
            onNavigateToNotifications = onNavigateToNotifications,
            onNavigateToTriggers = onNavigateToTriggers,
            onNavigateToWidgets = onNavigateToWidgets,
            onResetAllData = viewModel::resetAllSmokingData,
        )
    }

    PersonalScreenContent(
        uiState = uiState,
        callbacks = callbacks,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonalScreenContent(
    uiState: SettingsUiState,
    callbacks: SettingsHubCallbacks = SettingsHubCallbacks(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.personal_title),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        SettingsTab(
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
            uiState = uiState,
            callbacks = callbacks,
        )
    }
}

fun changeLanguage(context: Context, languageTag: String) {
    LocaleHelper.changeLanguage(context, languageTag)
}
