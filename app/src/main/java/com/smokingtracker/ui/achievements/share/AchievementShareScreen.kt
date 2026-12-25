package com.smokingtracker.ui.achievements.share

import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AmpStories
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smokingtracker.AchievementCategory
import com.smokingtracker.AchievementData
import com.smokingtracker.AchievementsViewModel
import com.smokingtracker.R
import com.smokingtracker.data.ColorPreset
import com.smokingtracker.ui.designsystem.AppTopAppBar
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.designsystem.ScreenBottomActionBar
import com.smokingtracker.ui.designsystem.SegmentedSelector
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.designsystem.SettingsSwitchRow
import com.smokingtracker.ui.designsystem.SheetHint
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.LocalVibrationEnabled
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.util.exportShareBitmapToCache
import com.smokingtracker.util.launchAchievementImageShare
import com.smokingtracker.util.saveShareBitmapToGallery
import com.smokingtracker.util.writeShareBitmapToUri
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

private val ExportDensity = Density(density = 3f, fontScale = 1f)
private val MaxPreviewHeight = 400.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AchievementShareScreen(
    achievementId: String,
    viewModel: AchievementsViewModel,
    colorPreset: ColorPreset,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val item = remember(achievementId, uiState.items) {
        uiState.items.find { it.achievement.id == achievementId }
    }

    if (item == null || !item.isUnlocked) {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopAppBar(
                    title = stringResource(R.string.ach_share_screen_title),
                    onBack = onBack,
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .padding(Spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                SheetHint(text = stringResource(R.string.ach_share_not_found))
            }
        }
        return
    }

    val cardData = remember(item, uiState.smokeFreeStreakDays, uiState.unlockedCount, uiState.totalCount) {
        AchievementShareCardData(
            achievement = item.achievement,
            unlockTimestamp = item.unlockDateMillis,
            smokeFreeStreakDays = uiState.smokeFreeStreakDays,
            unlockedCount = uiState.unlockedCount,
            totalCount = uiState.totalCount,
        )
    }

    AchievementShareScreenContent(
        cardData = cardData,
        colorPreset = colorPreset,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AchievementShareScreenContent(
    cardData: AchievementShareCardData,
    colorPreset: ColorPreset,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val graphicsLayer = rememberGraphicsLayer()

    var selectedFormatName by rememberSaveable { mutableStateOf(ShareCardFormat.POST_4_5.name) }
    var selectedStyleName by rememberSaveable { mutableStateOf(ShareCardStyle.TONAL.name) }
    val selectedFormat = remember(selectedFormatName) {
        ShareCardFormat.entries.firstOrNull { it.name == selectedFormatName } ?: ShareCardFormat.POST_4_5
    }
    val selectedStyle = remember(selectedStyleName) {
        ShareCardStyle.entries.firstOrNull { it.name == selectedStyleName } ?: ShareCardStyle.TONAL
    }

    var showStreak by rememberSaveable(cardData.achievement.id) {
        mutableStateOf(
            cardData.achievement.category == AchievementCategory.NO_SMOKE &&
                cardData.smokeFreeStreakDays > 0,
        )
    }
    var isExporting by remember { mutableStateOf(false) }

    val titleText = stringResource(cardData.achievement.titleResId)
    val descText = stringResource(cardData.achievement.descResId)
    val shareCaption = stringResource(R.string.ach_share_text, titleText, descText)
    val savedMessage = stringResource(R.string.ach_share_saved_to_gallery)
    val errorMessage = stringResource(R.string.ach_share_export_error)

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { targetUri ->
        if (targetUri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isExporting = true
            try {
                withFrameNanos { }
                val imageBitmap = graphicsLayer.toImageBitmap()
                val result = writeShareBitmapToUri(context, targetUri, imageBitmap)
                if (result.isSuccess) {
                    HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
                    snackbarHostState.showSnackbar(savedMessage)
                } else {
                    HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                    snackbarHostState.showSnackbar(errorMessage)
                }
            } catch (_: Exception) {
                HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                snackbarHostState.showSnackbar(errorMessage)
            } finally {
                isExporting = false
            }
        }
    }

    fun onShareClick() {
        if (isExporting) return
        coroutineScope.launch {
            isExporting = true
            try {
                withFrameNanos { }
                val imageBitmap = graphicsLayer.toImageBitmap()
                val result = exportShareBitmapToCache(context, imageBitmap, cardData.achievement.id)
                result.onSuccess { uri ->
                    launchAchievementImageShare(
                        context = context,
                        imageUri = uri,
                        achievementTitle = titleText,
                        shareCaption = shareCaption,
                    )
                }.onFailure {
                    HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                    snackbarHostState.showSnackbar(errorMessage)
                }
            } catch (_: Exception) {
                HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                snackbarHostState.showSnackbar(errorMessage)
            } finally {
                isExporting = false
            }
        }
    }

    fun onSaveClick() {
        if (isExporting) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            coroutineScope.launch {
                isExporting = true
                try {
                    withFrameNanos { }
                    val imageBitmap = graphicsLayer.toImageBitmap()
                    val result = saveShareBitmapToGallery(context, imageBitmap, cardData.achievement.id)
                    if (result.isSuccess) {
                        HapticFeedbackHelper.performSuccess(vibrationEnabled, haptic)
                        snackbarHostState.showSnackbar(savedMessage)
                    } else {
                        HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                        snackbarHostState.showSnackbar(errorMessage)
                    }
                } catch (_: Exception) {
                    HapticFeedbackHelper.performError(vibrationEnabled, haptic)
                    snackbarHostState.showSnackbar(errorMessage)
                } finally {
                    isExporting = false
                }
            }
        } else {
            createDocumentLauncher.launch("SmokingYou_${cardData.achievement.id}.png")
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopAppBar(
                title = stringResource(R.string.ach_share_screen_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
                actions = {
                    AppTopBarIconButton(
                        onClick = ::onSaveClick,
                        enabled = !isExporting,
                        icon = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.ach_share_save_gallery),
                    )
                },
            )
        },
        bottomBar = {
            ScreenBottomActionBar(
                buttonText = stringResource(R.string.ach_share),
                icon = Icons.Rounded.Share,
                enabled = !isExporting,
                onClick = ::onShareClick,
            )
        },
    ) { paddingValues ->
        // Use verticalScroll instead of LazyColumn so the recorded graphicsLayer is never disposed on scroll.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            CapturableShareCardPreview(
                cardData = cardData,
                format = selectedFormat,
                style = selectedStyle,
                showStreak = showStreak,
                colorPreset = colorPreset,
                graphicsLayer = graphicsLayer,
                modifier = Modifier.fillMaxWidth(),
            )

            Column {
                SettingsSectionHeader(
                    text = stringResource(R.string.ach_share_format_section),
                    first = true,
                )
                SegmentedSelector(
                    options = ShareCardFormat.entries,
                    selected = selectedFormat,
                    onSelect = { selectedFormatName = it.name },
                    label = { stringResource(it.labelRes) },
                    icon = { format ->
                        when (format) {
                            ShareCardFormat.POST_4_5 -> Icons.Rounded.CropPortrait
                            ShareCardFormat.STORY_9_16 -> Icons.Rounded.AmpStories
                        }
                    },
                )

                SettingsSectionHeader(
                    text = stringResource(R.string.ach_share_style_section),
                )
                SegmentedSelector(
                    options = ShareCardStyle.entries,
                    selected = selectedStyle,
                    onSelect = { selectedStyleName = it.name },
                    label = { stringResource(it.labelRes) },
                )
            }

            if (cardData.smokeFreeStreakDays > 0) {
                SettingsSwitchRow(
                    title = stringResource(R.string.ach_share_show_streak),
                    supporting = stringResource(R.string.ach_share_show_streak_desc),
                    icon = Icons.Rounded.LocalFireDepartment,
                    checked = showStreak,
                    onCheckedChange = { showStreak = it },
                    index = 0,
                    count = 1,
                )
            }
        }
    }
}

@Composable
private fun CapturableShareCardPreview(
    cardData: AchievementShareCardData,
    format: ShareCardFormat,
    style: ShareCardStyle,
    showStreak: Boolean,
    colorPreset: ColorPreset,
    graphicsLayer: GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val maxHeightPx = with(density) { MaxPreviewHeight.toPx() }.coerceAtLeast(1f)
        val scale = min(maxWidthPx / format.widthPx.toFloat(), maxHeightPx / format.heightPx.toFloat())
        val previewWidthPx = (format.widthPx * scale).roundToInt().coerceAtLeast(1)
        val previewHeightPx = (format.heightPx * scale).roundToInt().coerceAtLeast(1)

        // Outer Surface rounds and frames the preview on screen (especially on AMOLED) while the recorded graphicsLayer stays full-bleed rectangular.
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            tonalElevation = 2.dp,
            shadowElevation = 4.dp,
        ) {
            Layout(
                content = {
                    CompositionLocalProvider(LocalDensity provides ExportDensity) {
                        Box(
                            modifier = Modifier.drawWithContent {
                                graphicsLayer.record(size = IntSize(format.widthPx, format.heightPx)) {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(graphicsLayer)
                            },
                        ) {
                            AchievementShareCard(
                                data = cardData,
                                format = format,
                                style = style,
                                showStreak = showStreak,
                                colorPreset = colorPreset,
                            )
                        }
                    }
                },
            ) { measurables, _ ->
                val placeable = measurables.first().measure(
                    Constraints.fixed(format.widthPx, format.heightPx),
                )
                val offsetX = ((previewWidthPx - format.widthPx) / 2f).roundToInt()
                val offsetY = ((previewHeightPx - format.heightPx) / 2f).roundToInt()
                layout(previewWidthPx, previewHeightPx) {
                    placeable.placeWithLayer(offsetX, offsetY) {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin.Center
                    }
                }
            }
        }
    }
}

private val PreviewScreenCardData = AchievementShareCardData(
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

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AchievementShareScreenPreview() {
    AppTheme {
        AchievementShareScreenContent(
            cardData = PreviewScreenCardData,
            colorPreset = ColorPreset.SYSTEM,
            onBack = {},
        )
    }
}

@Preview(name = "Compact Large Font", widthDp = 320, fontScale = 1.3f)
@Composable
private fun AchievementShareScreenCompactPreview() {
    AppTheme {
        AchievementShareScreenContent(
            cardData = PreviewScreenCardData,
            colorPreset = ColorPreset.SYSTEM,
            onBack = {},
        )
    }
}
