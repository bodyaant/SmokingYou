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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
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
import com.smokingtracker.R
import com.smokingtracker.data.AppMode
import com.smokingtracker.data.preferences.UserPreferences
import com.smokingtracker.domain.statistics.TaperingCalculator
import com.smokingtracker.resolveQuitTimestampFromPickerMillis
import com.smokingtracker.startOfDayMillis
import com.smokingtracker.subtractYearsMillis
import com.smokingtracker.ui.components.statistics.currencySymbol
import com.smokingtracker.ui.designsystem.AppDatePickerDialog
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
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

private enum class QuitDatePreset {
    TODAY,
    WEEK_AGO,
    MONTH_AGO,
}

private val BASELINE_AVG_PRESETS = listOf(5, 10, 15, 20, 30)
private val BASELINE_YEARS_PRESETS = listOf(1, 3, 5, 10, 20)
private const val MIN_BASELINE_AVG = 1
private const val MAX_BASELINE_AVG = 50
private const val MIN_BASELINE_YEARS = 1
private const val MAX_BASELINE_YEARS = 30
private const val ONBOARDING_PAGE_COUNT = 5

@Composable
fun RegistrationScreen(onRegister: (OnboardingConfig) -> Unit) {
    RegistrationScreenContent(onRegister = onRegister)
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
    initialPage: Int = 0,
    initialGoal: OnboardingGoal = OnboardingGoal.TRACK_ONLY,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val isInspectionMode = LocalInspectionMode.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, ONBOARDING_PAGE_COUNT - 1),
        pageCount = { ONBOARDING_PAGE_COUNT },
    )

    var selectedGoal by rememberSaveable { mutableStateOf(initialGoal) }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }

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

    val activePage = pagerState.targetPage

    fun navigateToPage(targetPage: Int) {
        if (pagerState.isScrollInProgress || isSubmitting) return
        val clamped = targetPage.coerceIn(0, ONBOARDING_PAGE_COUNT - 1)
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
    val isNextEnabled = !isSubmitting && (activePage != 3 || (priceValid && sizeValid))

    val cookie12 = MaterialShapes.Cookie12Sided.toShape()

    // custom: infinite background rotation
    val infiniteTransition = rememberInfiniteTransition(label = "background_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rotation",
    )

    val buildConfig: () -> OnboardingConfig = {
        val now = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val cleanPrice = parsedPrice?.takeIf { it > 0f && it.isFinite() && it <= MAX_PACK_PRICE_INPUT }
        val effectivePackSize = if (isCustomPackSize && customSizeVal in 1..MAX_CUSTOM_PACK_SIZE) {
            customSizeVal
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
                OnboardingConfig(
                    appMode = AppMode.TRACKING,
                    dailyLimit = limitValue,
                    taperingPlanEnabled = taperingEnabled,
                    taperingIntervalDays = taperingInterval,
                    packPrice = cleanPrice,
                    packSize = effectivePackSize,
                    currency = selectedCurrency,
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
                .clip(cookie12)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 90.dp, y = 140.dp)
                .size(320.dp)
                .graphicsLayer { rotationZ = -rotation * 1.3f }
                .clip(cookie12)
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
                                    HapticFeedbackHelper.performClick(true, haptic, context)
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
                    repeat(ONBOARDING_PAGE_COUNT) { index ->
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
                    val showSkip = (activePage == 2 && selectedGoal == OnboardingGoal.TRACK_ONLY) ||
                        activePage == 3
                    if (showSkip) {
                        TextButton(
                            onClick = {
                                if (!pagerState.isScrollInProgress && !isSubmitting) {
                                    HapticFeedbackHelper.performClick(true, haptic, context)
                                    val settled = pagerState.settledPage
                                    if (settled == 2 && selectedGoal == OnboardingGoal.TRACK_ONLY) {
                                        trackIncludeBaseline = false
                                    } else if (settled == 3) {
                                        packPriceText = ""
                                        isCustomPackSize = false
                                        selectedPackSize = UserPreferences.DEFAULT_PACK_SIZE
                                        customPackSizeText = ""
                                    }
                                    navigateToPage(settled + 1)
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
                when (page) {
                    0 -> WelcomePage()
                    1 -> GoalSelectionPage(
                        selectedGoal = selectedGoal,
                        onSelectGoal = { selectedGoal = it },
                    )
                    2 -> AdaptiveCalibrationPage(
                        selectedGoal = selectedGoal,
                        limitValue = limitValue,
                        onLimitChanged = { limitValue = it },
                        taperingEnabled = taperingEnabled,
                        onTaperingEnabledChange = { taperingEnabled = it },
                        taperingInterval = taperingInterval,
                        onIntervalChanged = { taperingInterval = it },
                        quitDatePreset = quitDatePreset,
                        customQuitDateMillis = customQuitDateMillis,
                        onSelectQuitPreset = { quitDatePreset = it },
                        onPickCustomQuitDate = { showQuitDatePicker = true },
                        smokeFreeIncludeBaseline = smokeFreeIncludeBaseline,
                        onSmokeFreeIncludeBaselineChange = { smokeFreeIncludeBaseline = it },
                        smokeFreePastAvg = smokeFreePastAvg,
                        onSmokeFreePastAvgChange = { smokeFreePastAvg = it },
                        smokeFreeBaselineYears = smokeFreeBaselineYears,
                        onSmokeFreeBaselineYearsChange = { smokeFreeBaselineYears = it },
                        trackIncludeBaseline = trackIncludeBaseline,
                        onTrackIncludeBaselineChange = { trackIncludeBaseline = it },
                        trackBaselineAvg = trackBaselineAvg,
                        onTrackBaselineAvgChange = { trackBaselineAvg = it },
                        trackBaselineYears = trackBaselineYears,
                        onTrackBaselineYearsChange = { trackBaselineYears = it },
                    )
                    3 -> PackAndCurrencyPage(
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
                    )
                    else -> NotificationPermissionPage(
                        hasPermission = hasNotifPermission,
                        onRequestPermission = {
                            HapticFeedbackHelper.performClick(true, haptic, context)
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
            ) {
                val buttonHeight = ButtonDefaults.MediumContainerHeight
                val isLastPage = activePage == ONBOARDING_PAGE_COUNT - 1
                Button(
                    onClick = {
                        if (pagerState.isScrollInProgress || isSubmitting) return@Button
                        val settled = pagerState.settledPage
                        if (settled == ONBOARDING_PAGE_COUNT - 1) {
                            isSubmitting = true
                            focusManager.clearFocus()
                            HapticFeedbackHelper.performSuccess(true, haptic, context)
                            onRegister(buildConfig())
                        } else {
                            HapticFeedbackHelper.performClick(true, haptic, context)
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
                    Text(
                        text = stringResource(
                            if (isLastPage) R.string.onboarding_finish_button else R.string.onboarding_next,
                        ),
                        style = ButtonDefaults.textStyleFor(buttonHeight),
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(buttonHeight)))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight)),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WelcomePage() {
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
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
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

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                        .clickable(role = Role.RadioButton) {
                            HapticFeedbackHelper.performClick(true, haptic, context)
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
                        ContainerIcon(
                            icon = icon,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                            backdropColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                            size = 44.dp,
                        )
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
                    }
                }
            }
        }
    }
}

@Composable
private fun AdaptiveCalibrationPage(
    selectedGoal: OnboardingGoal,
    limitValue: Int,
    onLimitChanged: (Int) -> Unit,
    taperingEnabled: Boolean,
    onTaperingEnabledChange: (Boolean) -> Unit,
    taperingInterval: Int,
    onIntervalChanged: (Int) -> Unit,
    quitDatePreset: QuitDatePreset?,
    customQuitDateMillis: Long,
    onSelectQuitPreset: (QuitDatePreset) -> Unit,
    onPickCustomQuitDate: () -> Unit,
    smokeFreeIncludeBaseline: Boolean,
    onSmokeFreeIncludeBaselineChange: (Boolean) -> Unit,
    smokeFreePastAvg: Int,
    onSmokeFreePastAvgChange: (Int) -> Unit,
    smokeFreeBaselineYears: Int,
    onSmokeFreeBaselineYearsChange: (Int) -> Unit,
    trackIncludeBaseline: Boolean,
    onTrackIncludeBaselineChange: (Boolean) -> Unit,
    trackBaselineAvg: Int,
    onTrackBaselineAvgChange: (Int) -> Unit,
    trackBaselineYears: Int,
    onTrackBaselineYearsChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale
    val motion = MaterialTheme.motionScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        when (selectedGoal) {
            OnboardingGoal.ALREADY_SMOKE_FREE -> {
                val dateFormat = remember(locale) { SimpleDateFormat("d MMM yyyy", locale) }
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
                    onClick = {
                        HapticFeedbackHelper.performClick(true, haptic, context)
                        onPickCustomQuitDate()
                    },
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
                    Text(text = stringResource(R.string.onboarding_quit_custom_date, dateText))
                }

                SettingsSwitchRow(
                    title = stringResource(R.string.onboarding_track_baseline_toggle),
                    supporting = stringResource(R.string.onboarding_past_daily_label),
                    checked = smokeFreeIncludeBaseline,
                    onCheckedChange = onSmokeFreeIncludeBaselineChange,
                    index = 0,
                    count = 1,
                )

                AnimatedVisibility(
                    visible = smokeFreeIncludeBaseline,
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    PastHabitBaselineControls(
                        dailyAvg = smokeFreePastAvg,
                        onDailyAvgChange = onSmokeFreePastAvgChange,
                        yearsSmoked = smokeFreeBaselineYears,
                        onYearsSmokedChange = onSmokeFreeBaselineYearsChange,
                    )
                }
            }

            OnboardingGoal.REDUCE_AND_QUIT -> {
                Text(
                    text = stringResource(R.string.onboarding_reduce_setup_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )

                DailyLimitCounterCard(
                    limitValue = limitValue,
                    onLimitChanged = onLimitChanged,
                    vibrationEnabled = true,
                    haptic = haptic,
                    context = context,
                )

                DailyLimitPresetsRow(
                    currentLimit = limitValue,
                    onPresetSelected = onLimitChanged,
                    vibrationEnabled = true,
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
                            vibrationEnabled = true,
                            haptic = haptic,
                            context = context,
                        )
                        val daysToZero = TaperingCalculator.calculateTotalDaysToZero(limitValue, taperingInterval)
                        val targetDateStr = TaperingCalculator.formatTargetDate(
                            TaperingCalculator.calculateTargetDate(daysToZero),
                            locale,
                        )
                        SheetHint(text = stringResource(R.string.tapering_plan_forecast_desc, daysToZero, targetDateStr))
                    }
                }
            }

            OnboardingGoal.TRACK_ONLY -> {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        text = stringResource(R.string.onboarding_track_setup_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.onboarding_track_setup_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                SettingsSwitchRow(
                    title = stringResource(R.string.onboarding_track_baseline_toggle),
                    supporting = stringResource(R.string.settings_baseline_title),
                    checked = trackIncludeBaseline,
                    onCheckedChange = onTrackIncludeBaselineChange,
                    index = 0,
                    count = 1,
                )

                AnimatedVisibility(
                    visible = trackIncludeBaseline,
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    PastHabitBaselineControls(
                        dailyAvg = trackBaselineAvg,
                        onDailyAvgChange = onTrackBaselineAvgChange,
                        yearsSmoked = trackBaselineYears,
                        onYearsSmokedChange = onTrackBaselineYearsChange,
                    )
                }
            }
        }
    }
}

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
                                HapticFeedbackHelper.performClick(true, haptic, context)
                                onDailyAvgChange(dailyAvg - 1)
                            }
                        },
                        enabled = dailyAvg > MIN_BASELINE_AVG,
                        shape = CircleShape,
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
                    ) {
                        Text(
                            text = stringResource(R.string.history_daily_avg_unit, dailyAvg),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            if (dailyAvg < MAX_BASELINE_AVG) {
                                HapticFeedbackHelper.performClick(true, haptic, context)
                                onDailyAvgChange(dailyAvg + 1)
                            }
                        },
                        enabled = dailyAvg < MAX_BASELINE_AVG,
                        shape = CircleShape,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.btn_increase),
                        )
                    }
                }

                Slider(
                    value = dailyAvg.toFloat().coerceIn(MIN_BASELINE_AVG.toFloat(), MAX_BASELINE_AVG.toFloat()),
                    onValueChange = { value ->
                        val next = value.roundToInt().coerceIn(MIN_BASELINE_AVG, MAX_BASELINE_AVG)
                        if (next != dailyAvg) {
                            onDailyAvgChange(next)
                            HapticFeedbackHelper.performTick(true, haptic, context)
                        }
                    },
                    valueRange = MIN_BASELINE_AVG.toFloat()..MAX_BASELINE_AVG.toFloat(),
                    steps = MAX_BASELINE_AVG - MIN_BASELINE_AVG - 1,
                )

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
                            HapticFeedbackHelper.performTick(true, haptic, context)
                        }
                    },
                    valueRange = MIN_BASELINE_YEARS.toFloat()..MAX_BASELINE_YEARS.toFloat(),
                    steps = MAX_BASELINE_YEARS - MIN_BASELINE_YEARS - 1,
                )

                SegmentedSelector(
                    options = BASELINE_YEARS_PRESETS,
                    selected = yearsSmoked,
                    onSelect = onYearsSmokedChange,
                    label = { it.toString() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PackAndCurrencyPage(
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
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val motion = MaterialTheme.motionScheme
    val sym = currencySymbol(selectedCurrency)
    val customSizeLabel = stringResource(R.string.pack_size_custom)
    val packSizeOptions = remember { STANDARD_PACK_SIZES.map<Int, Int?> { it } + null }
    val currencyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = AVAILABLE_CURRENCIES.indexOf(selectedCurrency).coerceAtLeast(0),
    )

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
                itemsIndexed(AVAILABLE_CURRENCIES, key = { _, code -> code }) { index, code ->
                    val isSelected = code == selectedCurrency
                    val symbol = currencySymbol(code)
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = {
                            if (!isSelected) {
                                HapticFeedbackHelper.performClick(true, haptic, context)
                                onCurrencySelected(code)
                            }
                        },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            AVAILABLE_CURRENCIES.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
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
    runCatching { context.startActivity(notifIntent) }
        .onFailure { runCatching { context.startActivity(detailsIntent) } }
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

@Preview(name = "Welcome - Light", showBackground = true)
@Preview(name = "Welcome - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun RegistrationScreenPreview() {
    AppTheme {
        RegistrationScreenContent(onRegister = { })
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
        RegistrationScreenContent(onRegister = { }, initialPage = 3)
    }
}

@Preview(name = "Notifications - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun RegistrationNotificationsPreview() {
    AppTheme {
        RegistrationScreenContent(onRegister = { }, initialPage = 4)
    }
}
