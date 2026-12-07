package com.smokingtracker.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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

private data class OpenSourceLibrary(
    val name: String,
    val license: String,
    val url: String,
)

private val openSourceLibraries = listOf(
    OpenSourceLibrary("AndroidX & Jetpack Compose", "Apache License 2.0", "https://developer.android.com/jetpack"),
    OpenSourceLibrary("Kotlin & Coroutines", "Apache License 2.0", "https://kotlinlang.org"),
    OpenSourceLibrary("Koin", "Apache License 2.0", "https://insert-koin.io"),
    OpenSourceLibrary("Coil", "Apache License 2.0", "https://coil-kt.github.io/coil/"),
    OpenSourceLibrary("Gson", "Apache License 2.0", "https://github.com/google/gson"),
)

private const val GPL_LICENSE_URL = "https://github.com/bodyaant/SmokingYou/blob/master/LICENSE"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesBottomSheet(
    onDismissRequest: () -> Unit,
    vibrationEnabled: Boolean = true,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.about_licenses),
    ) {
        LicensesSheetBody(
            vibrationEnabled = vibrationEnabled,
            onOpenUrl = { url -> openSafeUri(uriHandler, context, url) },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LicensesSheetBody(
    vibrationEnabled: Boolean,
    onOpenUrl: (String) -> Unit,
) {
    val context = LocalContext.current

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
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    ContainerIcon(
                        icon = Icons.Filled.Gavel,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        backdropColor = MaterialTheme.colorScheme.primaryContainer,
                        size = 40.dp,
                    )
                    Text(
                        text = stringResource(R.string.about_license_app_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = stringResource(R.string.about_license_app_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FilledTonalButton(
                    onClick = {
                        HapticFeedbackHelper.performClick(vibrationEnabled, null, context)
                        onOpenUrl(GPL_LICENSE_URL)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.about_license_view_full))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(R.string.about_libraries_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(horizontal = Spacing.xs)
                    .semantics { heading() },
            )

            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                openSourceLibraries.forEachIndexed { index, library ->
                    SettingsRow(
                        title = library.name,
                        supporting = library.license,
                        icon = Icons.Filled.Code,
                        index = index,
                        count = openSourceLibraries.size,
                        onClick = {
                            HapticFeedbackHelper.performClick(vibrationEnabled, null, context)
                            onOpenUrl(library.url)
                        },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LicensesBottomSheetPreview() {
    AppTheme {
        Surface(
            shape = BottomSheetDefaults.ExpandedShape,
            color = BottomSheetDefaults.ContainerColor,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BottomSheetDefaults.DragHandle()
                AppSheetContent(title = stringResource(R.string.about_licenses)) {
                    LicensesSheetBody(
                        vibrationEnabled = false,
                        onOpenUrl = {},
                    )
                }
            }
        }
    }
}
