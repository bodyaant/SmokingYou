package com.smokingtracker.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.smokingtracker.AchievementData
import com.smokingtracker.R
import com.smokingtracker.ui.components.BadgeMedallion
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AchievementUnlockDialog(
    achievement: AchievementData,
    vibrationEnabled: Boolean,
    onDismiss: () -> Unit,
    onNavigateToAchievements: () -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(achievement.id) {
        HapticFeedbackHelper.performAchievementUnlock(vibrationEnabled, context)
    }

    val animatedScale = remember(achievement.id) { Animatable(0.3f) }
    val motion = MaterialTheme.motionScheme

    LaunchedEffect(achievement.id) {
        animatedScale.snapTo(0.3f)
        animatedScale.animateTo(
            targetValue = 1.0f,
            animationSpec = motion.defaultSpatialSpec()
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg)
                .graphicsLayer {
                    scaleX = animatedScale.value
                    scaleY = animatedScale.value
                },
            shape = AlertDialogDefaults.shape,
            colors = CardDefaults.cardColors(
                containerColor = AlertDialogDefaults.containerColor
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                BadgeMedallion(
                    id = achievement.id,
                    category = achievement.category,
                    isUnlocked = true,
                    isSecret = achievement.isSecret,
                    size = 76.dp
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = stringResource(R.string.achievement_unlocked_dialog_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(achievement.titleResId),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(achievement.descResId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.xs))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_awesome),
                            maxLines = 1
                        )
                    }

                    TextButton(
                        onClick = {
                            onDismiss()
                            onNavigateToAchievements()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.achievement_view_all),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
