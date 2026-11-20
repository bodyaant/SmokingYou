package com.smokingtracker.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smokingtracker.BuildConfig
import com.smokingtracker.R
import com.smokingtracker.ui.components.SupportBottomSheet
import com.smokingtracker.ui.designsystem.SettingsRow
import com.smokingtracker.ui.designsystem.SettingsSectionHeader
import com.smokingtracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    var showSupportSheet by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

    val usdtTrc20 = "TLvG5GqGTjQDWuDwzbQjRZdrwhbhGeCGKF"
    val usdtErc20 = "0xc3b756aaf4c51acc51421ac08bb82779ba20f33a"
    val usdtTon = "UQAi59fjZuZpGbSL8O7oSOTSkJItSWnjQT0YbBLSFf1jym8Y"
    val copiedMessage = stringResource(R.string.address_copied)

    val copyToClipboard: (String) -> Unit = { address ->
        clipboardManager.setText(AnnotatedString(address))
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    val openSafeUri: (String) -> Unit = { url ->
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
            Toast.makeText(context, url, Toast.LENGTH_SHORT).show()
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        // Outer Scaffold in Navigation.kt already applies system insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.about_app)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 120.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(96.dp),
                    shape = MaterialShapes.Cookie12Sided.toShape(),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shadowElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.size(72.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.xl))

                // App typography is custom (font presets), so M3 *Emphasized defaults would drop the user's font.
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(Spacing.sm))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.app_version, version),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs)
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.lg))

                Text(
                    text = stringResource(R.string.made_with_love),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(Spacing.xl))

                AboutButton(
                    text = stringResource(R.string.link_github),
                    icon = painterResource(R.drawable.ic_github),
                ) { openSafeUri("https://github.com/bodyaant/SmokingYou") }
                Spacer(modifier = Modifier.height(Spacing.sm))
                AboutButton(
                    text = stringResource(R.string.link_telegram),
                    icon = painterResource(R.drawable.ic_telegram),
                ) { openSafeUri("https://t.me/SmokingYouApp") }
            }

            SettingsSectionHeader(stringResource(R.string.support_development))
            AboutButton(
                text = stringResource(R.string.support_dev_title),
                icon = rememberVectorPainter(Icons.Filled.Favorite),
                filled = true,
            ) { showSupportSheet = true }
            Spacer(modifier = Modifier.height(Spacing.sm))
            AboutButton(
                text = stringResource(R.string.support_boosty),
                icon = rememberVectorPainter(Icons.Filled.Favorite),
            ) { openSafeUri("https://boosty.to/bodyaant") }

            SettingsSectionHeader(stringResource(R.string.crypto_wallets))
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                CryptoWalletItem("USDT (TRC20)", usdtTrc20, R.drawable.ic_tron, 0, 3) { copyToClipboard(usdtTrc20) }
                CryptoWalletItem("USDT (ERC20)", usdtErc20, R.drawable.ic_ethereum, 1, 3) { copyToClipboard(usdtErc20) }
                CryptoWalletItem("USDT (TON)", usdtTon, R.drawable.ic_ton, 2, 3) { copyToClipboard(usdtTon) }
            }
        }
    }

    if (showSupportSheet) {
        SupportBottomSheet(
            onDismissRequest = { showSupportSheet = false }
        )
    }
}

/** Full-width medium button; [filled] marks the primary action, the rest are tonal. */
@Composable
private fun AboutButton(
    text: String,
    icon: Painter,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val height = ButtonDefaults.MediumContainerHeight
    val modifier = Modifier.fillMaxWidth().heightIn(min = height)
    val padding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
    val content: @Composable () -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        Text(text, style = ButtonDefaults.textStyleFor(height))
    }
    if (filled) {
        Button(onClick = onClick, modifier = modifier, contentPadding = padding) { content() }
    } else {
        FilledTonalButton(onClick = onClick, modifier = modifier, contentPadding = padding) { content() }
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
    onCopy: () -> Unit
) {
    val shortenedAddress = if (address.length > 16) {
        "${address.take(10)}...${address.takeLast(10)}"
    } else {
        address
    }
    SettingsRow(
        title = network,
        supporting = shortenedAddress,
        icon = ImageVector.vectorResource(iconRes),
        index = index,
        count = count,
        onClick = onCopy,
        trailing = {
            IconButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy_address))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
fun AboutScreenPreview() {
    MaterialTheme {
        AboutScreen(onBack = {})
    }
}
