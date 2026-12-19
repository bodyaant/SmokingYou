package com.smokingtracker.ui.settings.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.smokingtracker.R
import com.smokingtracker.ui.designsystem.AppBottomSheet
import com.smokingtracker.util.LocaleHelper

// Endonyms grouped alphabetically by script: Latin -> Cyrillic -> CJK.
private val SUPPORTED_LANGUAGES = listOf(
    "de" to "Deutsch",
    "en" to "English",
    "es" to "Español",
    "fr" to "Français",
    "it" to "Italiano",
    "pt" to "Português",
    "tr" to "Türkçe",
    "ru" to "Русский",
    "uk" to "Українська",
    "zh" to "中文",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LanguageBottomSheet(
    onDismissRequest: () -> Unit,
    onRecordLanguageChange: (String) -> Unit
) {
    val context = LocalContext.current
    val selectedLanguageTag = LocaleHelper.getSelectedLanguageTag(context)

    val languages = listOf("" to stringResource(R.string.language_system)) + SUPPORTED_LANGUAGES

    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.language_dialog_title)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            languages.forEachIndexed { index, (langCode, langName) ->
                val isSelected = if (langCode.isEmpty()) {
                    selectedLanguageTag == null
                } else {
                    selectedLanguageTag.equals(langCode, ignoreCase = true)
                }
                SegmentedListItem(
                    onClick = {
                        LocaleHelper.changeLanguage(context, langCode)
                        onRecordLanguageChange(langCode)
                        onDismissRequest()
                    },
                    shapes = ListItemDefaults.segmentedShapes(index, languages.size),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics {
                        role = Role.RadioButton
                        selected = isSelected
                    },
                    trailingContent = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    }
                ) {
                    Text(text = langName)
                }
            }
        }
    }
}
