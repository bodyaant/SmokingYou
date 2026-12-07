package com.smokingtracker.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.ui.designsystem.AppSheetContent
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.theme.AppTheme
import com.smokingtracker.ui.theme.ContainerIcon
import com.smokingtracker.ui.theme.HapticFeedbackHelper
import com.smokingtracker.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class SupportTier(
    val titleRes: Int,
    val descRes: Int,
    val drawableRes: Int,
)

private data class CryptoWallet(
    val network: String,
    val address: String,
    val iconRes: Int,
)

private val supportTiers = listOf(
    SupportTier(
        titleRes = R.string.support_tier_energy,
        descRes = R.string.support_tier_energy_desc,
        drawableRes = R.drawable.banner_energy_drink,
    ),
    SupportTier(
        titleRes = R.string.support_tier_lunch,
        descRes = R.string.support_tier_lunch_desc,
        drawableRes = R.drawable.banner_delicious_lunch,
    ),
    SupportTier(
        titleRes = R.string.support_tier_fullhouse,
        descRes = R.string.support_tier_fullhouse_desc,
        drawableRes = R.drawable.banner_full_house,
    ),
)

private val cryptoWallets = listOf(
    CryptoWallet("USDT (TRC20)", "TLvG5GqGTjQDWuDwzbQjRZdrwhbhGeCGKF", R.drawable.ic_tron),
    CryptoWallet("USDT (TON)", "UQAi59fjZuZpGbSL8O7oSOTSkJItSWnjQT0YbBLSFf1jym8Y", R.drawable.ic_ton),
    CryptoWallet("USDT (ERC20)", "0xc3b756aaf4c51acc51421ac08bb82779ba20f33a", R.drawable.ic_ethereum),
)

private const val BOOSTY_URL = "https://boosty.to/bodyaant"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportBottomSheet(
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean = true,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.address_copied)

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.support_dev_title),
    ) {
        SupportSheetBody(
            vibrationEnabled = vibrationEnabled,
            onOpenBoosty = { openSafeUri(uriHandler, context, BOOSTY_URL) },
            onCopyWallet = { wallet ->
                copyToClipboard(context, wallet.network, wallet.address, copiedMessage)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SupportSheetBody(
    vibrationEnabled: Boolean,
    onOpenBoosty: () -> Unit,
    onCopyWallet: (CryptoWallet) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

    val carouselState = rememberCarouselState { supportTiers.size }
    var copiedNetwork by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedNetwork) {
        if (copiedNetwork != null) {
            delay(1800L)
            copiedNetwork = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Text(
            text = stringResource(R.string.support_dev_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Material 3 Expressive hero carousel keeps all 3 banners visible with natural edge morphing.
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            HorizontalCenteredHeroCarousel(
                state = carouselState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                preferredItemWidth = 236.dp,
                itemSpacing = Spacing.sm,
                minSmallItemWidth = 36.dp,
                maxSmallItemWidth = 52.dp,
                contentPadding = PaddingValues(0.dp),
            ) { index ->
                val tier = supportTiers[index]
                val title = stringResource(tier.titleRes)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .maskClip(MaterialTheme.shapes.extraLarge)
                        .clickable(
                            role = Role.Image,
                            onClickLabel = title,
                        ) {
                            HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                            scope.launch {
                                carouselState.animateScrollToItem(index, motion.defaultSpatialSpec())
                            }
                        },
                ) {
                    // Scale slightly so the baked-in pale frame of the raster artwork trims cleanly at the mask edge.
                    Image(
                        painter = painterResource(tier.drawableRes),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.07f
                                scaleY = 1.07f
                            },
                    )
                }
            }

            val currentIndex = carouselState.currentItem.coerceIn(0, supportTiers.lastIndex)
            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                },
                label = "supportTierCaption",
            ) { tierIndex ->
                val tier = supportTiers[tierIndex]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(tier.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(tier.descRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                supportTiers.indices.forEach { index ->
                    val isCurrent = index == currentIndex
                    val dotWidth by animateDpAsState(
                        targetValue = if (isCurrent) 20.dp else 6.dp,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "tierIndicatorWidth",
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(
                                if (isCurrent) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                    )
                }
            }
        }

        Card(
            onClick = {
                HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                onOpenBoosty()
            },
            shape = MaterialTheme.shapes.largeIncreased,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ContainerIcon(
                    icon = Icons.Filled.Favorite,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    backdropColor = MaterialTheme.colorScheme.primary,
                    size = 44.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = "Boosty",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.support_payment_boosty_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(R.string.crypto_wallets),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(horizontal = Spacing.xs)
                    .semantics { heading() },
            )

            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                cryptoWallets.forEachIndexed { index, wallet ->
                    val isCopied = copiedNetwork == wallet.network
                    CryptoWalletItem(
                        network = wallet.network,
                        address = wallet.address,
                        iconRes = wallet.iconRes,
                        index = index,
                        count = cryptoWallets.size,
                        copied = isCopied,
                        onCopy = {
                            HapticFeedbackHelper.performClick(vibrationEnabled, haptic, context)
                            copiedNetwork = wallet.network
                            onCopyWallet(wallet)
                        },
                    )
                }
            }
        }
    }
}

/** Wallet row: tap the row or the copy button to copy [address]. Rows of one group share [count]. */
@Composable
fun CryptoWalletItem(
    network: String,
    address: String,
    iconRes: Int,
    index: Int,
    count: Int,
    copied: Boolean = false,
    onCopy: () -> Unit,
) {
    val shortenedAddress = if (address.length > 16) {
        "${address.take(10)}...${address.takeLast(10)}"
    } else {
        address
    }
    SettingsRow(
        title = network,
        supporting = if (copied) stringResource(R.string.copied_short) else shortenedAddress,
        icon = ImageVector.vectorResource(iconRes),
        index = index,
        count = count,
        onClick = onCopy,
        trailing = {
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = stringResource(if (copied) R.string.copied_short else R.string.copy_address),
                    tint = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

@Composable
fun MoneySavedSupportBanner(
    moneySavedFormatted: String,
    onTreatClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ContainerIcon(
                    icon = Icons.Filled.Favorite,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    backdropColor = MaterialTheme.colorScheme.primary,
                    size = 38.dp,
                )
                Text(
                    text = stringResource(R.string.support_saved_money_title, moneySavedFormatted),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = stringResource(R.string.support_saved_money_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.height(Spacing.lg))
            Button(
                onClick = onTreatClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(text = stringResource(R.string.support_treat_button))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SupportBottomSheetPreview() {
    AppTheme {
        Surface(
            shape = BottomSheetDefaults.ExpandedShape,
            color = BottomSheetDefaults.ContainerColor,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BottomSheetDefaults.DragHandle()
                AppSheetContent(title = stringResource(R.string.support_dev_title)) {
                    SupportSheetBody(
                        vibrationEnabled = false,
                        onOpenBoosty = {},
                        onCopyWallet = {},
                    )
                }
            }
        }
    }
}

@Preview(name = "Banner Light")
@Preview(name = "Banner Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MoneySavedSupportBannerPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            MoneySavedSupportBanner(
                moneySavedFormatted = "$142.50",
                onTreatClick = {},
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}
