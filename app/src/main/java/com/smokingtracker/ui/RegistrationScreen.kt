package com.smokingtracker.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.Spacing

@Composable
fun RegistrationScreen(onRegister: () -> Unit) {
    RegistrationScreenContent(
        onRegister = onRegister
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
    OnboardingFeature(Icons.Filled.Spa, R.string.onboarding_feat_mindful_title, R.string.onboarding_feat_mindful_desc),
)

// No top app bar: onboarding has no back/actions and the hero already shows the app name.
// Outer Scaffold in Navigation.kt applies only horizontal insets, so system bars are padded here.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RegistrationScreenContent(onRegister: () -> Unit) {
    val cookie12 = MaterialShapes.Cookie12Sided.toShape()

    // custom: infinite background animation, no system pattern
    val infiniteTransition = rememberInfiniteTransition(label = "background_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .offset(x = (-80).dp, y = (-120).dp)
                .size(280.dp)
                .graphicsLayer { rotationZ = rotation }
                .clip(cookie12)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 90.dp, y = 140.dp)
                .size(320.dp)
                .graphicsLayer { rotationZ = -rotation * 1.3f }
                .clip(cookie12)
                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = Spacing.lg)
            ) {
                Surface(
                    shape = cookie12,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer {
                            scaleX = pulseScale
                            scaleY = pulseScale
                        },
                    shadowElevation = 4.dp
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.xl))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Black
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )

                Spacer(modifier = Modifier.height(Spacing.sm))

                Text(
                    text = stringResource(R.string.registration_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                features.forEachIndexed { index, feature ->
                    OnboardingFeatureItem(
                        icon = feature.icon,
                        title = stringResource(feature.title),
                        desc = stringResource(feature.desc),
                        index = index,
                        count = features.size
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                val buttonHeight = ButtonDefaults.MediumContainerHeight
                Button(
                    onClick = onRegister,
                    shapes = ButtonDefaults.shapesFor(buttonHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight, hasEndIcon = true),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = buttonHeight)
                ) {
                    Text(
                        text = stringResource(R.string.registration_button),
                        style = ButtonDefaults.textStyleFor(buttonHeight)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.iconSpacingFor(buttonHeight)))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight))
                    )
                }

                Text(
                    text = stringResource(R.string.registration_history_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = Spacing.md)
                )
            }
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
    count: Int
) {
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            ContainerIcon(
                icon = icon,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                backdropColor = MaterialTheme.colorScheme.primaryContainer
            )
        },
        supportingContent = { Text(desc) }
    ) { Text(title) }
}

@Preview(showBackground = true)
@Composable
fun RegistrationScreenPreview() {
    MaterialTheme {
        RegistrationScreenContent(onRegister = { })
    }
}
