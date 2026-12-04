package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ThemePreference
import com.example.domain.model.UnitSystem
import com.example.domain.model.UserPreferences
import com.example.ui.components.CC_BY_4_URL
import com.example.ui.components.OPEN_METEO_URL
import com.example.ui.components.TextLink
import com.example.ui.components.buildLinkedText
import com.example.ui.components.inlineLinkStyles
import com.example.ui.components.openUriSafely

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    preferences: UserPreferences,
    onDismiss: () -> Unit,
    onSelectUnit: (UnitSystem) -> Unit,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showLicenses by rememberSaveable { mutableStateOf(false) }

    if (showLicenses) {
        LicensesDialog(onDismiss = { showLicenses = false })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("settings_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Scrollable so every row (e.g. licenses) stays reachable in landscape or
                // with large font sizes. ModalBottomSheet hands nested scroll to this column.
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Unit System Switcher (Metric / Imperial)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_unit_system),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val unitOptions = listOf(
                    UnitSystem.METRIC to "Metric (°C, km/h)",
                    UnitSystem.IMPERIAL to "Imperial (°F, mph)"
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unit_system_selector")
                ) {
                    unitOptions.forEachIndexed { index, (unit, label) ->
                        SegmentedButton(
                            selected = preferences.unitSystem == unit,
                            onClick = { onSelectUnit(unit) },
                            shape = SegmentedButtonDefaults.itemShape(index, unitOptions.size),
                            modifier = Modifier.testTag("unit_option_${unit.name.lowercase()}")
                        ) {
                            Text(text = label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Text(
                    text = if (preferences.unitSystem == UnitSystem.METRIC) {
                        stringResource(R.string.settings_unit_metric)
                    } else {
                        stringResource(R.string.settings_unit_imperial)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Appearance Theme Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme_mode),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val themeOptions = listOf(
                    ThemePreference.SYSTEM to stringResource(R.string.settings_theme_system),
                    ThemePreference.LIGHT to stringResource(R.string.settings_theme_light),
                    ThemePreference.DARK to stringResource(R.string.settings_theme_dark)
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_selector")
                ) {
                    themeOptions.forEachIndexed { index, (theme, label) ->
                        SegmentedButton(
                            selected = preferences.themePreference == theme,
                            onClick = { onSelectTheme(theme) },
                            shape = SegmentedButtonDefaults.itemShape(index, themeOptions.size),
                            modifier = Modifier.testTag("theme_option_${theme.name.lowercase()}")
                        ) {
                            Text(text = label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Auto-refresh on app open
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_auto_refresh),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_auto_refresh_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = preferences.autoRefreshOnOpen,
                    onCheckedChange = onToggleAutoRefresh,
                    modifier = Modifier.testTag("auto_refresh_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Open-source licenses (libraries, fonts, data attribution)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLicenses = true }
                    .padding(vertical = 6.dp)
                    .testTag("settings_licenses_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_licenses),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_licenses_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            val uriHandler = LocalUriHandler.current
            val linkStyles = inlineLinkStyles()
            val dataSourceTemplate = stringResource(R.string.settings_data_source)
            val openMeteoLink = stringResource(R.string.link_text_open_meteo)
            val ccByLink = stringResource(R.string.link_text_cc_by_4)
            val dataSource = remember(
                dataSourceTemplate, openMeteoLink, ccByLink, linkStyles, uriHandler
            ) {
                buildLinkedText(
                    template = dataSourceTemplate,
                    links = listOf(
                        TextLink(openMeteoLink, OPEN_METEO_URL),
                        TextLink(ccByLink, CC_BY_4_URL)
                    ),
                    linkStyles = linkStyles,
                    onOpen = uriHandler::openUriSafely
                )
            }
            Text(
                text = dataSource,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("settings_data_source")
            )
        }
    }
}
