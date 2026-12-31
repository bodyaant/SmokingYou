package com.smokingtracker.ui.registration.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.AppTopBarIconButton
import com.smokingtracker.ui.registration.OnboardingStep
import com.smokingtracker.ui.theme.Spacing
import com.smokingtracker.ui.theme.rememberStepMorphShape

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BoxScope.RegistrationBackgroundBlobs(activeStep: OnboardingStep) {
    val motion = MaterialTheme.motionScheme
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RegistrationTopChrome(
    activePage: Int,
    stepsCount: Int,
    showSkip: Boolean,
    onBack: () -> Unit,
    onSkip: () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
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
                    onClick = onBack,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back),
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(stepsCount) { index ->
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
            if (showSkip) {
                TextButton(onClick = onSkip) {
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RegistrationFooterCta(
    isLastPage: Boolean,
    isNextEnabled: Boolean,
    onPrimaryClick: () -> Unit,
    onOpenDisclaimer: () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val buttonHeight = ButtonDefaults.MediumContainerHeight
        Button(
            onClick = onPrimaryClick,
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
            TextButton(onClick = onOpenDisclaimer) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OnboardingMedicalDisclaimerSheet(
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
