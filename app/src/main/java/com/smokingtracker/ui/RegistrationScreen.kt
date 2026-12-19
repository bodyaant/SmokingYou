package com.smokingtracker.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smokingtracker.BackupRestoreUiState
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.rememberPolygonMorphShape
import com.smokingtracker.ui.theme.rememberStepMorphShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class OnboardingConfig(
    val appMode: AppMode = AppMode.TRACKING,
    val quitDateMillis: Long = 0L,
    val dailyLimit: Int = 0,
    val taperingPlanEnabled: Boolean = false,
    val taperingIntervalDays: Int = UserPreferences.DEFAULT_TAPERING_INTERVAL_DAYS,
    val packPrice: Float? = null,
    val packSize: Int? = null,
    val currency: String? = null,
    val baselineStartDate: Long? = null,
    val baselineDailyAvg: Int? = null,
)

internal enum class OnboardingGoal {
    TRACK_ONLY,
    REDUCE_AND_QUIT,
    ALREADY_SMOKE_FREE,
}

internal enum class OnboardingStep {
    WELCOME,
    GOAL,
    REDUCE_SETUP,
    SMOKE_FREE_SETUP,
    PACK,
    NOTIFICATIONS,
}

internal fun stepsForGoal(
    goal: OnboardingGoal,
    includeNotifications: Boolean = true,
): List<OnboardingStep> = buildList {
    add(OnboardingStep.WELCOME)
    add(OnboardingStep.GOAL)
    when (goal) {
        OnboardingGoal.TRACK_ONLY -> Unit
        OnboardingGoal.REDUCE_AND_QUIT -> add(OnboardingStep.REDUCE_SETUP)
        OnboardingGoal.ALREADY_SMOKE_FREE -> add(OnboardingStep.SMOKE_FREE_SETUP)
    }
    add(OnboardingStep.PACK)
    if (includeNotifications) {
        add(OnboardingStep.NOTIFICATIONS)
    }
}

private enum class QuitDatePreset {
    TODAY,
    WEEK_AGO,
    MONTH_AGO,
}

private val BASELINE_AVG_PRESETS = listOf(5, 10, 15, 20, 25)
private val BASELINE_YEARS_PRESETS = listOf(1, 3, 5, 10, 20)
private const val MIN_BASELINE_AVG = 1
private const val MAX_BASELINE_AVG = 50
private const val MIN_BASELINE_YEARS = 1
private const val MAX_BASELINE_YEARS = 30

@Composable
fun RegistrationScreen(
    onRegister: (OnboardingConfig) -> Unit,
    onSubmitWithResult: ((OnboardingConfig, (Boolean) -> Unit) -> Unit)? = null,
    restoreOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    onRestoreBackup: ((Uri, onSuccess: () -> Unit, onError: () -> Unit) -> Unit)? = null,
    onResetRestoreState: () -> Unit = {},
) {
    RegistrationScreenContent(
        onRegister = onRegister,
        onSubmitWithResult = onSubmitWithResult,
        restoreOperationState = restoreOperationState,
        onRestoreBackup = onRestoreBackup,
        onResetRestoreState = onResetRestoreState,
    )
}

private data class OnboardingFeature(
    val icon: ImageVector,
    val title: Int,
    val desc: Int,
)

private val features = listOf(
    OnboardingFeature(Icons.Filled.Timer, R.string.onboarding_feat_timer_title, R.string.onboarding_feat_timer_desc),
    OnboardingFeature(Icons.Filled.Analytics, R.string.onboarding_feat_analytics_title, R.string.onboarding_feat_analytics_desc),
    OnboardingFeature(Icons.Filled.Shield, R.string.onboarding_feat_mindful_title, R.string.onboarding_feat_mindful_desc),
)

// No top app bar: onboarding has custom page chrome and handles system bar insets directly.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RegistrationScreenContent(
    onRegister: (OnboardingConfig) -> Unit,
    onSubmitWithResult: ((OnboardingConfig, (Boolean) -> Unit) -> Unit)? = null,
    initialPage: Int = 0,
    initialGoal: OnboardingGoal = OnboardingGoal.TRACK_ONLY,
    includeNotificationsStep: Boolean? = null,
    restoreOperationState: BackupRestoreUiState = BackupRestoreUiState.Idle,
    onRestoreBackup: ((Uri, onSuccess: () -> Unit, onError: () -> Unit) -> Unit)? = null,
    onResetRestoreState: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val focusManager = LocalFocusManager.current
    val isInspectionMode = LocalInspectionMode.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    var selectedGoal by rememberSaveable { mutableStateOf(initialGoal) }
    val showNotificationsStep = rememberSaveable(includeNotificationsStep) {
        includeNotificationsStep ?: (if (isInspectionMode) true else !areAppNotificationsGranted(context))
    }
    val steps = remember(selectedGoal, showNotificationsStep) {
        stepsForGoal(selectedGoal, includeNotifications = showNotificationsStep)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, steps.lastIndex),
        pageCount = { steps.size },
    )
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    var showRestoreSheet by rememberSaveable { mutableStateOf(false) }
    var showMedicalDisclaimerSheet by rememberSaveable { mutableStateOf(false) }

    var limitValue by rememberSaveable { mutableIntStateOf(TaperingCalculator.DEFAULT_DAILY_LIMIT) }
    var taperingEnabled by rememberSaveable { mutableStateOf(true) }
    var taperingInterval by rememberSaveable { mutableIntStateOf(TaperingCalculator.DEFAULT_INTERVAL_DAYS) }

    var quitDatePreset by rememberSaveable { mutableStateOf<QuitDatePreset?>(QuitDatePreset.TODAY) }
    var customQuitDateMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var showQuitDatePicker by rememberSaveable { mutableStateOf(false) }
    var smokeFreeIncludeBaseline by rememberSaveable { mutableStateOf(false) }
    var smokeFreePastAvg by rememberSaveable { mutableIntStateOf(15) }
    var smokeFreeBaselineYears by rememberSaveable { mutableIntStateOf(3) }

    var trackIncludeBaseline by rememberSaveable { mutableStateOf(false) }
    var trackBaselineAvg by rememberSaveable { mutableIntStateOf(15) }
    var trackBaselineAvgEdited by rememberSaveable { mutableStateOf(false) }
    var trackBaselineYears by rememberSaveable { mutableIntStateOf(3) }

    val defaultCurrency = remember(locale) { detectDefaultCurrency(locale) }
    var selectedCurrency by rememberSaveable { mutableStateOf(defaultCurrency) }
    var packPriceText by rememberSaveable { mutableStateOf("") }
    var isCustomPackSize by rememberSaveable { mutableStateOf(false) }
    var selectedPackSize by rememberSaveable { mutableIntStateOf(UserPreferences.DEFAULT_PACK_SIZE) }
    var customPackSizeText by rememberSaveable { mutableStateOf("") }

    var hasNotifPermission by remember {
        mutableStateOf(if (isInspectionMode) false else areAppNotificationsGranted(context))
    }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }

    if (!isInspectionMode) {
        LifecycleResumeEffect(context) {
            hasNotifPermission = areAppNotificationsGranted(context)
            onPauseOrDispose { }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        hasNotifPermission = areAppNotificationsGranted(context)
    }

    val activePage = pagerState.targetPage.coerceIn(0, steps.lastIndex)
    val activeStep = steps[activePage]

    fun navigateToPage(targetPage: Int) {
        if (pagerState.isScrollInProgress || isSubmitting) return
        val clamped = targetPage.coerceIn(0, steps.lastIndex)
        if (clamped == pagerState.settledPage) return
        focusManager.clearFocus()
        scope.launch { pagerState.animateScrollToPage(clamped) }
    }

    BackHandler(enabled = activePage > 0 && !isSubmitting) {
        navigateToPage(pagerState.settledPage - 1)
    }

    if (showQuitDatePicker) {
        AppDatePickerDialog(
            initialDateMillis = customQuitDateMillis,
            onDateSelected = { utcMillis ->
                customQuitDateMillis = resolveQuitTimestampFromPickerMillis(
                    utcPickerMillis = utcMillis,
                    preserveNowIfToday = true,
                )
                quitDatePreset = null
            },
            onDismissRequest = { showQuitDatePicker = false },
        )
    }

    val parsedPrice = packPriceText.toFloatOrNull()
    val priceValid = packPriceText.isEmpty() ||
        (parsedPrice != null && parsedPrice.isFinite() && parsedPrice in 0f..MAX_PACK_PRICE_INPUT)
    val customSizeVal = customPackSizeText.toIntOrNull() ?: 0
    val sizeValid = !isCustomPackSize || (customSizeVal in 1..MAX_CUSTOM_PACK_SIZE)
    val isNextEnabled = !isSubmitting && (activeStep != OnboardingStep.PACK || (priceValid && sizeValid))
    val isLastPage = activePage == steps.lastIndex

    val (topTargetPolygon, bottomTargetPolygon) = remember(activeStep) {
        when (activeStep) {
            OnboardingStep.WELCOME -> MaterialShapes.Cookie12Sided to MaterialShapes.Cookie12Sided
            OnboardingStep.GOAL -> MaterialShapes.Cookie9Sided to MaterialShapes.Clover4Leaf
            OnboardingStep.REDUCE_SETUP -> MaterialShapes.Cookie6Sided to MaterialShapes.SoftBurst
            OnboardingStep.SMOKE_FREE_SETUP -> MaterialShapes.Sunny to MaterialShapes.Clover4Leaf
            OnboardingStep.PACK -> MaterialShapes.Cookie4Sided to MaterialShapes.Cookie9Sided
            OnboardingStep.NOTIFICATIONS -> MaterialShapes.Sunny to MaterialShapes.Cookie12Sided
        }
    }
    val topBlobShape = rememberStepMorphShape(
        target = topTargetPolygon,
        animationSpec = motion.slowSpatialSpec(),
    )
    val bottomBlobShape = rememberStepMorphShape(
        target = bottomTargetPolygon,
        animationSpec = motion.slowSpatialSpec(),
    )

    // custom: infinite background rotation
    val infiniteTransition = rememberInfiniteTransition(label = "background_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            // custom: infinite background rotation
            animation = tween(28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rotation",
    )

    val buildConfig: () -> OnboardingConfig = {
        val now = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val currentParsedPrice = packPriceText.toFloatOrNull()
        val currentCustomSizeVal = customPackSizeText.toIntOrNull() ?: 0
        val cleanPrice = currentParsedPrice?.takeIf { it > 0f && it.isFinite() && it <= MAX_PACK_PRICE_INPUT }
        val effectivePackSize = if (isCustomPackSize && currentCustomSizeVal in 1..MAX_CUSTOM_PACK_SIZE) {
            currentCustomSizeVal
        } else {
            selectedPackSize
        }

        when (selectedGoal) {
            OnboardingGoal.TRACK_ONLY -> {
                val baseStart = if (trackIncludeBaseline) {
                    subtractYearsMillis(now, trackBaselineYears, zoneId)
                } else {
                    null
                }
                val baseAvg = if (trackIncludeBaseline) trackBaselineAvg else null
                OnboardingConfig(
                    appMode = AppMode.TRACKING,
                    packPrice = cleanPrice,
                    packSize = effectivePackSize,
                    currency = selectedCurrency,
                    baselineStartDate = baseStart,
                    baselineDailyAvg = baseAvg,
                )
            }
            OnboardingGoal.REDUCE_AND_QUIT -> {
                val baseStart = if (trackIncludeBaseline) {
                    subtractYearsMillis(now, trackBaselineYears, zoneId)
                } else {
                    null
                }
                val baseAvg = if (trackIncludeBaseline) trackBaselineAvg else null
                OnboardingConfig(
                    appMode = AppMode.TRACKING,
                    dailyLimit = limitValue,
                    taperingPlanEnabled = taperingEnabled,
                    taperingIntervalDays = taperingInterval,
                    packPrice = cleanPrice,
                    packSize = effectivePackSize,
                    currency = selectedCurrency,
                    baselineStartDate = baseStart,
                    baselineDailyAvg = baseAvg,
                )
            }
            OnboardingGoal.ALREADY_SMOKE_FREE -> {
                val today = LocalDate.now(zoneId)
                val resolvedQuit = when (quitDatePreset) {
                    QuitDatePreset.TODAY -> now
                    QuitDatePreset.WEEK_AGO -> startOfDayMillis(today.minusWeeks(1), zoneId).coerceIn(1L, now)
                    QuitDatePreset.MONTH_AGO -> startOfDayMillis(today.minusMonths(1), zoneId).coerceIn(1L, now)
                    null -> customQuitDateMillis.coerceIn(1L, now)
                }
                val pastStart = if (smokeFreeIncludeBaseline) {
                    subtractYearsMillis(resolvedQuit, smokeFreeBaselineYears, zoneId)
                } else {
                    null
                }
                val pastAvg = if (smokeFreeIncludeBaseline) smokeFreePastAvg else null
                OnboardingConfig(
                    appMode = AppMode.SMOKE_FREE,
                    quitDateMillis = resolvedQuit,
                    packPrice = cleanPrice,
                    packSize = effectivePackSize,
                    currency = selectedCurrency,
                    baselineStartDate = pastStart,
                    baselineDailyAvg = pastAvg,
                )
            }
        }
    }

    LaunchedEffect(isSubmitting) {
        if (isSubmitting) {
            delay(6_000L)
            isSubmitting = false
        }
    }

    fun submitOnboarding() {
        if (isSubmitting) return
        isSubmitting = true
        focusManager.clearFocus()
        HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
        val config = buildConfig()
        if (onSubmitWithResult != null) {
            onSubmitWithResult(config) { success ->
                if (!success) {
                    isSubmitting = false
                }
            }
        } else {
            onRegister(config)
        }
    }

    if (showRestoreSheet && onRestoreBackup != null) {
        RestoreBottomSheet(
            onDismissRequest = {
                onResetRestoreState()
                showRestoreSheet = false
            },
            onRestoreData = onRestoreBackup,
            operationState = restoreOperationState,
            onResetOperationState = onResetRestoreState,
        )
    }

    if (showMedicalDisclaimerSheet) {
        OnboardingMedicalDisclaimerSheet(
            onDismissRequest = { showMedicalDisclaimerSheet = false },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .offset(x = (-80).dp, y = (-120).dp)
                .size(280.dp)
                .graphicsLayer { rotationZ = rotation }
                .clip(topBlobShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 90.dp, y = 140.dp)
                .size(320.dp)
                .graphicsLayer { rotationZ = -rotation * 1.3f }
                .clip(bottomBlobShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = Spacing.md, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (activePage > 0) {
                        AppTopBarIconButton(
                            onClick = {
                                if (!pagerState.isScrollInProgress && !isSubmitting) {
                                    navigateToPage(pagerState.settledPage - 1)
                                }
                            },
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(steps.size) { index ->
                        val active = activePage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 8.dp,
                            animationSpec = motion.fastSpatialSpec(),
                            label = "pageDotWidth",
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            animationSpec = motion.defaultEffectsSpec(),
                            label = "pageDotColor",
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    val showSkip = activeStep == OnboardingStep.PACK ||
                        (activeStep == OnboardingStep.NOTIFICATIONS && !hasNotifPermission)
                    if (showSkip) {
                        TextButton(
                            onClick = {
                                if (!pagerState.isScrollInProgress && !isSubmitting) {
                                    val settled = pagerState.settledPage.coerceIn(0, steps.lastIndex)
                                    when (steps[settled]) {
                                        OnboardingStep.PACK -> {
                                            packPriceText = ""
                                            isCustomPackSize = false
                                            selectedPackSize = UserPreferences.DEFAULT_PACK_SIZE
                                            customPackSizeText = ""
                                            if (selectedGoal == OnboardingGoal.TRACK_ONLY) {
                                                trackIncludeBaseline = false
                                            }
                                            if (settled == steps.lastIndex) {
                                                submitOnboarding()
                                            } else {
                                                navigateToPage(settled + 1)
                                            }
                                        }
                                        OnboardingStep.NOTIFICATIONS -> submitOnboarding()
                                        else -> navigateToPage(settled + 1)
                                    }
                                }
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier.weight(1f),
            ) { page ->
                when (steps.getOrElse(page) { OnboardingStep.PACK }) {
                    OnboardingStep.WELCOME -> WelcomePage(
                        onOpenRestoreBackup = if (onRestoreBackup != null) {
                            { showRestoreSheet = true }
                        } else {
                            null
                        },
                    )
                    OnboardingStep.GOAL -> GoalSelectionPage(
                        selectedGoal = selectedGoal,
                        onSelectGoal = { selectedGoal = it },
                    )
                    OnboardingStep.REDUCE_SETUP -> ReduceSetupPage(
                        limitValue = limitValue,
                        onLimitChanged = { limitValue = it },
                        taperingEnabled = taperingEnabled,
                        onTaperingEnabledChange = { taperingEnabled = it },
                        taperingInterval = taperingInterval,
                        onIntervalChanged = { taperingInterval = it },
                        includeBaseline = trackIncludeBaseline,
                        onIncludeBaselineChange = { enabled ->
                            if (enabled && !trackBaselineAvgEdited) {
                                trackBaselineAvg = maxOf(15, limitValue).coerceIn(MIN_BASELINE_AVG, MAX_BASELINE_AVG)
                            }
                            trackIncludeBaseline = enabled
                        },
                        baselineAvg = trackBaselineAvg,
                        onBaselineAvgChange = {
                            trackBaselineAvg = it
                            trackBaselineAvgEdited = true
                        },
                        baselineYears = trackBaselineYears,
                        onBaselineYearsChange = { trackBaselineYears = it },
                    )
                    OnboardingStep.SMOKE_FREE_SETUP -> SmokeFreeSetupPage(
                        quitDatePreset = quitDatePreset,
                        customQuitDateMillis = customQuitDateMillis,
                        onSelectQuitPreset = { quitDatePreset = it },
                        onPickCustomQuitDate = { showQuitDatePicker = true },
                        includeBaseline = smokeFreeIncludeBaseline,
                        onIncludeBaselineChange = { smokeFreeIncludeBaseline = it },
                        pastAvg = smokeFreePastAvg,
                        onPastAvgChange = { smokeFreePastAvg = it },
                        baselineYears = smokeFreeBaselineYears,
                        onBaselineYearsChange = { smokeFreeBaselineYears = it },
                    )
                    OnboardingStep.PACK -> {
                        val estimatedDailyCigs = when (selectedGoal) {
                            OnboardingGoal.TRACK_ONLY -> trackBaselineAvg.takeIf { trackIncludeBaseline }
                            OnboardingGoal.REDUCE_AND_QUIT -> limitValue.takeIf { it > 0 }
                            OnboardingGoal.ALREADY_SMOKE_FREE -> smokeFreePastAvg.takeIf { smokeFreeIncludeBaseline }
                        }
                        PackAndCurrencyPage(
                            defaultCurrency = defaultCurrency,
                            selectedCurrency = selectedCurrency,
                            onCurrencySelected = { selectedCurrency = it },
                            packPriceText = packPriceText,
                            onPackPriceChange = { packPriceText = it },
                            priceValid = priceValid,
                            isCustomPackSize = isCustomPackSize,
                            selectedPackSize = selectedPackSize,
                            customPackSizeText = customPackSizeText,
                            sizeValid = sizeValid,
                            onSelectStandardPackSize = { size ->
                                isCustomPackSize = false
                                selectedPackSize = size
                            },
                            onSelectCustomPackSize = { isCustomPackSize = true },
                            onCustomPackSizeChange = { customPackSizeText = it },
                            estimatedDailyCigs = estimatedDailyCigs,
                            isSmokeFreeGoal = selectedGoal == OnboardingGoal.ALREADY_SMOKE_FREE,
                            showBaselineSection = selectedGoal == OnboardingGoal.TRACK_ONLY,
                            includeBaseline = trackIncludeBaseline,
                            onIncludeBaselineChange = { trackIncludeBaseline = it },
                            baselineAvg = trackBaselineAvg,
                            onBaselineAvgChange = {
                                trackBaselineAvg = it
                                trackBaselineAvgEdited = true
                            },
                            baselineYears = trackBaselineYears,
                            onBaselineYearsChange = { trackBaselineYears = it },
                        )
                    }
                    OnboardingStep.NOTIFICATIONS -> NotificationPermissionPage(
                        hasPermission = hasNotifPermission,
                        onRequestPermission = {
                            handleNotificationPermissionRequest(
                                context = context,
                                permissionRequestedOnce = permissionRequestedOnce,
                                onMarkPermissionRequested = { permissionRequestedOnce = true },
                                launchRuntimeRequest = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                            )
                        },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                val buttonHeight = ButtonDefaults.MediumContainerHeight
                Button(
                    onClick = {
                        if (pagerState.isScrollInProgress || isSubmitting) return@Button
                        val settled = pagerState.settledPage.coerceIn(0, steps.lastIndex)
                        if (settled == steps.lastIndex) {
                            submitOnboarding()
                        } else {
                            navigateToPage(settled + 1)
                        }
                    },
                    enabled = isNextEnabled,
                    shapes = ButtonDefaults.shapesFor(buttonHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight, hasEndIcon = true),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = buttonHeight),
                ) {
                    AnimatedContent(
                        targetState = isLastPage,
                        transitionSpec = {
                            fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                        },
                        label = "ctaContent",
                    ) { last ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(
                                    if (last) R.string.onboarding_finish_button else R.string.onboarding_next,
                                ),
                                style = ButtonDefaults.textStyleFor(buttonHeight),
                            )
                            Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(buttonHeight)))
                            Icon(
                                imageVector = if (last) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight)),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isLastPage,
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    TextButton(
                        onClick = { showMedicalDisclaimerSheet = true },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(Spacing.xs))
                        Text(
                            text = stringResource(R.string.onboarding_medical_disclaimer_link),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WelcomePage(
    onOpenRestoreBackup: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val cookie12 = MaterialShapes.Cookie12Sided.toShape()
    val infiniteTransition = rememberInfiniteTransition(label = "welcome_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        // custom: continuous hero emblem pulse
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hero_pulse",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xl, Alignment.CenterVertically),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = cookie12,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(84.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    },
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                )
            }

            Spacer(modifier = Modifier.height(Spacing.xl))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )

            Spacer(modifier = Modifier.height(Spacing.sm))

            Text(
                text = stringResource(R.string.registration_subtitle_v2),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            features.forEachIndexed { index, feature ->
                OnboardingFeatureItem(
                    icon = feature.icon,
                    title = stringResource(feature.title),
                    desc = stringResource(feature.desc),
                    index = index,
                    count = features.size,
                )
            }
        }

        if (onOpenRestoreBackup != null) {
            TextButton(
                onClick = onOpenRestoreBackup,
            ) {
                Icon(
                    imageVector = Icons.Filled.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(text = stringResource(R.string.restore_dialog_title))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GoalSelectionPage(
    selectedGoal: OnboardingGoal,
    onSelectGoal: (OnboardingGoal) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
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
                text = stringResource(R.string.onboarding_goal_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.onboarding_goal_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val options = listOf(
            Triple(
                OnboardingGoal.TRACK_ONLY,
                Icons.Filled.SmokingRooms,
                R.string.onboarding_goal_track_title to R.string.onboarding_goal_track_desc,
            ),
            Triple(
                OnboardingGoal.REDUCE_AND_QUIT,
                Icons.AutoMirrored.Filled.TrendingDown,
                R.string.onboarding_goal_reduce_title to R.string.onboarding_goal_reduce_desc,
            ),
            Triple(
                OnboardingGoal.ALREADY_SMOKE_FREE,
                Icons.Filled.Shield,
                R.string.onboarding_goal_smokefree_title to R.string.onboarding_goal_smokefree_desc,
            ),
        )

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            options.forEach { (goal, icon, strings) ->
                val selected = selectedGoal == goal
                val containerColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    animationSpec = motion.defaultEffectsSpec(),
                    label = "goalContainerColor",
                )
                val contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                val iconMorphProgress = animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = motion.fastSpatialSpec(),
                    label = "goalIconMorph",
                )
                val iconBackdropShape = rememberPolygonMorphShape(
                    from = MaterialShapes.Circle,
                    to = MaterialShapes.Cookie9Sided,
                    progress = iconMorphProgress,
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                        .clickable(role = Role.RadioButton) {
                            if (!selected) {
                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                            }
                            onSelectGoal(goal)
                        },
                    shape = MaterialTheme.shapes.extraLarge,
                    color = containerColor,
                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                ) {
                    Row(
                        modifier = Modifier.padding(Spacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        Surface(
                            shape = iconBackdropShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                        ) {
                            Text(
                                text = stringResource(strings.first),
                                style = MaterialTheme.typography.titleMedium,
                                color = contentColor,
                            )
                            Text(
                                text = stringResource(strings.second),
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor.copy(alpha = 0.8f),
                            )
                        }
                        AnimatedVisibility(
                            visible = selected,
                            enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                            exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReduceSetupPage(
    limitValue: Int,
    onLimitChanged: (Int) -> Unit,
    taperingEnabled: Boolean,
    onTaperingEnabledChange: (Boolean) -> Unit,
    taperingInterval: Int,
    onIntervalChanged: (Int) -> Unit,
    includeBaseline: Boolean,
    onIncludeBaselineChange: (Boolean) -> Unit,
    baselineAvg: Int,
    onBaselineAvgChange: (Int) -> Unit,
    baselineYears: Int,
    onBaselineYearsChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Text(
            text = stringResource(R.string.onboarding_reduce_setup_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )

        DailyLimitCounterCard(
            limitValue = limitValue,
            onLimitChanged = onLimitChanged,
            vibrationEnabled = vibrationEnabled,
            haptic = haptic,
        )

        SettingsSwitchRow(
            title = stringResource(R.string.onboarding_reduce_auto_switch),
            checked = taperingEnabled,
            onCheckedChange = onTaperingEnabledChange,
            index = 0,
            count = 1,
        )

        AnimatedVisibility(
            visible = taperingEnabled,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                TaperingIntervalSelector(
                    taperingInterval = taperingInterval,
                    onIntervalChanged = onIntervalChanged,
                    vibrationEnabled = vibrationEnabled,
                    haptic = haptic,
                )
                val daysToZero = TaperingCalculator.calculateTotalDaysToZero(limitValue, taperingInterval)
                val targetDateStr = TaperingCalculator.formatTargetDate(
                    TaperingCalculator.calculateTargetDate(daysToZero),
                    locale,
                )
                SheetHint(text = stringResource(R.string.tapering_plan_forecast_desc, daysToZero, targetDateStr))
            }
        }

        SettingsSwitchRow(
            title = stringResource(R.string.onboarding_track_baseline_toggle),
            supporting = stringResource(R.string.settings_baseline_title),
            checked = includeBaseline,
            onCheckedChange = onIncludeBaselineChange,
            index = 0,
            count = 1,
        )

        AnimatedVisibility(
            visible = includeBaseline,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            PastHabitBaselineControls(
                dailyAvg = baselineAvg,
                onDailyAvgChange = onBaselineAvgChange,
                yearsSmoked = baselineYears,
                onYearsSmokedChange = onBaselineYearsChange,
            )
        }
    }
}

@Composable
private fun SmokeFreeSetupPage(
    quitDatePreset: QuitDatePreset?,
    customQuitDateMillis: Long,
    onSelectQuitPreset: (QuitDatePreset) -> Unit,
    onPickCustomQuitDate: () -> Unit,
    includeBaseline: Boolean,
    onIncludeBaselineChange: (Boolean) -> Unit,
    pastAvg: Int,
    onPastAvgChange: (Int) -> Unit,
    baselineYears: Int,
    onBaselineYearsChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val dateFormat = remember(locale) { SimpleDateFormat("d MMM yyyy", locale) }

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
            selected = quitDatePreset,
            onSelect = onSelectQuitPreset,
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
            val dateText = if (quitDatePreset == null) {
                dateFormat.format(Date(customQuitDateMillis))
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
            checked = includeBaseline,
            onCheckedChange = onIncludeBaselineChange,
            index = 0,
            count = 1,
        )

        AnimatedVisibility(
            visible = includeBaseline,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            PastHabitBaselineControls(
                dailyAvg = pastAvg,
                onDailyAvgChange = onPastAvgChange,
                yearsSmoked = baselineYears,
                onYearsSmokedChange = onBaselineYearsChange,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PastHabitBaselineControls(
    dailyAvg: Int,
    onDailyAvgChange: (Int) -> Unit,
    yearsSmoked: Int,
    onYearsSmokedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = MaterialTheme.shapes.largeIncreased,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.baseline_daily_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            if (dailyAvg > MIN_BASELINE_AVG) {
                                onDailyAvgChange(dailyAvg - 1)
                            }
                        },
                        enabled = dailyAvg > MIN_BASELINE_AVG,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = stringResource(R.string.btn_decrease),
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = Spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.history_daily_avg_unit, dailyAvg),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            if (dailyAvg < MAX_BASELINE_AVG) {
                                onDailyAvgChange(dailyAvg + 1)
                            }
                        },
                        enabled = dailyAvg < MAX_BASELINE_AVG,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.btn_increase),
                        )
                    }
                }

                SegmentedSelector(
                    options = BASELINE_AVG_PRESETS,
                    selected = dailyAvg,
                    onSelect = onDailyAvgChange,
                    label = { it.toString() },
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = MaterialTheme.shapes.largeIncreased,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_baseline_years_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.baseline_years_format, yearsSmoked),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                        )
                    }
                }

                Slider(
                    value = yearsSmoked.toFloat().coerceIn(MIN_BASELINE_YEARS.toFloat(), MAX_BASELINE_YEARS.toFloat()),
                    onValueChange = { value ->
                        val next = value.roundToInt().coerceIn(MIN_BASELINE_YEARS, MAX_BASELINE_YEARS)
                        if (next != yearsSmoked) {
                            onYearsSmokedChange(next)
                            HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                        }
                    },
                    valueRange = MIN_BASELINE_YEARS.toFloat()..MAX_BASELINE_YEARS.toFloat(),
                )

                SegmentedSelector(
                    options = BASELINE_YEARS_PRESETS,
                    selected = yearsSmoked,
                    onSelect = onYearsSmokedChange,
                    label = { it.toString() },
                )
            }
        }

        val packYears = (dailyAvg / 20f) * yearsSmoked
        Surface(
            shape = MaterialTheme.shapes.largeIncreased,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.baseline_pack_years_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = stringResource(R.string.baseline_pack_years_value, packYears),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PackAndCurrencyPage(
    defaultCurrency: String,
    selectedCurrency: String,
    onCurrencySelected: (String) -> Unit,
    packPriceText: String,
    onPackPriceChange: (String) -> Unit,
    priceValid: Boolean,
    isCustomPackSize: Boolean,
    selectedPackSize: Int,
    customPackSizeText: String,
    sizeValid: Boolean,
    onSelectStandardPackSize: (Int) -> Unit,
    onSelectCustomPackSize: () -> Unit,
    onCustomPackSizeChange: (String) -> Unit,
    estimatedDailyCigs: Int?,
    isSmokeFreeGoal: Boolean,
    showBaselineSection: Boolean,
    includeBaseline: Boolean,
    onIncludeBaselineChange: (Boolean) -> Unit,
    baselineAvg: Int,
    onBaselineAvgChange: (Int) -> Unit,
    baselineYears: Int,
    onBaselineYearsChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val focusManager = LocalFocusManager.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val sym = currencySymbol(selectedCurrency)
    val customSizeLabel = stringResource(R.string.pack_size_custom)
    val packSizeOptions = remember { STANDARD_PACK_SIZES.map<Int, Int?> { it } + null }
    val orderedCurrencies = remember(defaultCurrency) {
        (listOf(defaultCurrency).filter { it in AVAILABLE_CURRENCIES } + AVAILABLE_CURRENCIES).distinct()
    }
    val currencyListState = rememberLazyListState()
    val cleanPrice = packPriceText.toFloatOrNull()
        ?.takeIf { it > 0f && it.isFinite() && it <= MAX_PACK_PRICE_INPUT }
    val effectivePackSize = if (isCustomPackSize) {
        customPackSizeText.toIntOrNull()?.takeIf { it in 1..MAX_CUSTOM_PACK_SIZE }
    } else {
        selectedPackSize
    }
    val showPricePreview = cleanPrice != null && effectivePackSize != null && priceValid && sizeValid
    var lastValidPrice by remember { mutableStateOf<Float?>(null) }
    var lastValidSize by remember { mutableIntStateOf(UserPreferences.DEFAULT_PACK_SIZE) }
    if (priceValid && sizeValid && cleanPrice != null && effectivePackSize != null) {
        SideEffect {
            lastValidPrice = cleanPrice
            lastValidSize = effectivePackSize
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.onboarding_pack_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.pack_settings_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(R.string.settings_currency),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.xl),
            )

            LazyRow(
                state = currencyListState,
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                contentPadding = PaddingValues(horizontal = Spacing.xl),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(orderedCurrencies, key = { _, code -> code }) { index, code ->
                    val isSelected = code == selectedCurrency
                    val symbol = currencySymbol(code)
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = {
                            if (!isSelected) {
                                HapticFeedbackHelper.performTick(vibrationEnabled, haptic)
                                onCurrencySelected(code)
                            }
                        },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            orderedCurrencies.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ),
                        modifier = Modifier.semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = "$symbol $code",
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = packPriceText,
            onValueChange = { raw ->
                onPackPriceChange(sanitizePriceInput(raw))
            },
            label = { Text(stringResource(R.string.settings_pack_price)) },
            placeholder = { Text(stringResource(R.string.onboarding_pack_price_placeholder)) },
            leadingIcon = {
                Text(
                    text = sym,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = Spacing.md, end = Spacing.xs),
                )
            },
            trailingIcon = {
                if (packPriceText.isNotEmpty()) {
                    IconButton(onClick = { onPackPriceChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = stringResource(R.string.btn_clear),
                        )
                    }
                }
            },
            shape = MaterialTheme.shapes.large,
            singleLine = true,
            isError = !priceValid,
            supportingText = if (!priceValid) {
                { Text(stringResource(R.string.error_invalid_price)) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = if (isCustomPackSize) ImeAction.Next else ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl),
        )

        Column(
            modifier = Modifier.padding(horizontal = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.settings_pack_size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SegmentedSelector(
                options = packSizeOptions,
                selected = if (isCustomPackSize) null else selectedPackSize,
                onSelect = { size ->
                    if (size == null) {
                        onSelectCustomPackSize()
                    } else {
                        onSelectStandardPackSize(size)
                    }
                },
                label = { it?.toString() ?: customSizeLabel },
                itemWeight = { if (it == null) 1.4f else 1f },
            )

            AnimatedVisibility(
                visible = isCustomPackSize,
                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                OutlinedTextField(
                    value = customPackSizeText,
                    onValueChange = { raw ->
                        onCustomPackSizeChange(raw.filter { it.isDigit() }.take(4))
                    },
                    label = { Text(stringResource(R.string.settings_pack_size)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Numbers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    shape = MaterialTheme.shapes.large,
                    singleLine = true,
                    isError = !sizeValid,
                    supportingText = if (!sizeValid) {
                        { Text(stringResource(R.string.error_invalid_pack_size)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.xs),
                )
            }
        }

        AnimatedVisibility(
            visible = showPricePreview,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier.padding(horizontal = Spacing.xl),
        ) {
            val price = cleanPrice ?: lastValidPrice ?: 0f
            val size = (effectivePackSize ?: lastValidSize).coerceAtLeast(1)
            val perCig = price / size
            val perCigText = formatMoneyCompact(perCig, sym, locale, allowDecimals = true)
            val monthlyText = estimatedDailyCigs?.let { daily ->
                formatMoneyCompact(perCig * daily * 30f, sym, locale, allowDecimals = false)
            }

            Surface(
                shape = MaterialTheme.shapes.largeIncreased,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_pack_preview_per_cig, perCigText),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (monthlyText != null) {
                        Text(
                            text = stringResource(
                                if (isSmokeFreeGoal) {
                                    R.string.onboarding_pack_preview_saved_monthly
                                } else {
                                    R.string.onboarding_pack_preview_monthly
                                },
                                monthlyText,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        if (showBaselineSection) {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                SettingsSwitchRow(
                    title = stringResource(R.string.onboarding_track_baseline_toggle),
                    supporting = stringResource(R.string.onboarding_track_setup_subtitle),
                    checked = includeBaseline,
                    onCheckedChange = onIncludeBaselineChange,
                    index = 0,
                    count = 1,
                )

                AnimatedVisibility(
                    visible = includeBaseline,
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    PastHabitBaselineControls(
                        dailyAvg = baselineAvg,
                        onDailyAvgChange = onBaselineAvgChange,
                        yearsSmoked = baselineYears,
                        onYearsSmokedChange = onBaselineYearsChange,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NotificationPermissionPage(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xl, Alignment.CenterVertically),
    ) {
        Surface(
            shape = MaterialShapes.Sunny.toShape(),
            color = if (hasPermission) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (hasPermission) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(88.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (hasPermission) Icons.Filled.CheckCircle else Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(38.dp),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.onboarding_notif_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.onboarding_notif_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        FilledTonalButton(
            onClick = onRequestPermission,
            enabled = !hasPermission,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = if (hasPermission) Icons.Filled.CheckCircle else Icons.Filled.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                text = stringResource(
                    if (hasPermission) R.string.onboarding_notif_granted else R.string.onboarding_notif_allow,
                ),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun areAppNotificationsGranted(context: Context): Boolean {
    val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun handleNotificationPermissionRequest(
    context: Context,
    permissionRequestedOnce: Boolean,
    onMarkPermissionRequested: () -> Unit,
    launchRuntimeRequest: () -> Unit,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val runtimeGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!runtimeGranted) {
            val activity = context.findActivity()
            val canShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
            if (!permissionRequestedOnce || canShowRationale) {
                onMarkPermissionRequested()
                launchRuntimeRequest()
                return
            }
        }
    }
    openAppNotificationSettings(context)
}

private fun openAppNotificationSettings(context: Context) {
    val notifIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val detailsIntent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(notifIntent)
    } catch (_: Exception) {
        try {
            context.startActivity(detailsIntent)
        } catch (_: Exception) {
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun detectDefaultCurrency(locale: Locale): String {
    return when (locale.country.uppercase(Locale.US)) {
        "RU" -> "RUB"
        "KZ" -> "KZT"
        "TR" -> "TRY"
        "UA" -> "UAH"
        "BY" -> "BYN"
        "GB", "UK" -> "GBP"
        "DE", "ES", "FR", "IT", "PT", "NL", "BE", "AT", "FI", "IE", "GR" -> "EUR"
        else -> when (locale.language.lowercase(Locale.US)) {
            "ru" -> "RUB"
            "uk" -> "UAH"
            "tr" -> "TRY"
            "de", "es", "fr", "it", "pt" -> "EUR"
            else -> "USD"
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingFeatureItem(
    icon: ImageVector,
    title: String,
    desc: String,
    index: Int,
    count: Int,
) {
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            ContainerIcon(
                icon = icon,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                backdropColor = MaterialTheme.colorScheme.primaryContainer,
            )
        },
        supportingContent = { Text(desc) },
    ) { Text(title) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnboardingMedicalDisclaimerSheet(
    onDismissRequest: () -> Unit,
) {
    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.medical_disclaimer_title),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Surface(
                shape = MaterialTheme.shapes.largeIncreased,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.medical_disclaimer_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(Spacing.lg),
                )
            }

            FilledTonalButton(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.dialog_ok))
            }
        }
    }
}

private fun formatMoneyCompact(
    amount: Float,
    symbol: String,
    locale: Locale,
    allowDecimals: Boolean,
): String {
    val number = if (allowDecimals && abs(amount - amount.roundToInt()) >= 0.005f) {
        String.format(locale, "%,.2f", amount)
    } else {
        String.format(locale, "%,.0f", amount)
    }
    return "$number $symbol".trim()
}

@Preview(name = "Welcome - Light", showBackground = true)
@Preview(name = "Welcome - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun RegistrationScreenPreview() {
    AppTheme {
        RegistrationScreenContent(
            onRegister = { },
            onRestoreBackup = { _, _, _ -> },
        )
    }
}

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
