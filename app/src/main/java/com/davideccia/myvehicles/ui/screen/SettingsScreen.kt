package com.davideccia.myvehicles.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.viewmodel.SettingsViewModel

val PREDEFINED_SEED_COLORS: List<Int> = listOf(
    0xFFE53935.toInt(),
    0xFFFB8C00.toInt(),
    0xFF43A047.toInt(),
    0xFF1E88E5.toInt(),
    0xFF8E24AA.toInt(),
    0xFF00897B.toInt(),
    0xFFD81B60.toInt(),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settingsViewModel: SettingsViewModel = viewModel()) {
    val settings by settingsViewModel.settings.collectAsState()
    var localeMenuExpanded by remember { mutableStateOf(false) }
    var dateFormatMenuExpanded by remember { mutableStateOf(false) }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    var titleTapCount by remember { mutableStateOf(0) }
    var showSeedDialog by remember { mutableStateOf(false) }

    val localeOptions = listOf(
        "" to stringResource(R.string.settings_language_system),
        "it" to "Italiano",
        "en" to "English",
    )
    val selectedLocaleName = localeOptions.firstOrNull { it.first == settings.locale }?.second
        ?: stringResource(R.string.settings_language_system)

    val dateFormatOptions = listOf(
        "d/m/Y" to stringResource(R.string.settings_date_format_dmy),
        "Y-m-d" to stringResource(R.string.settings_date_format_ymd),
    )
    val selectedDateFormatName = dateFormatOptions.firstOrNull { it.first == settings.dateFormat }?.second
        ?: dateFormatOptions.first().second

    val currencyOptions = listOf(
        "EUR" to "€ (EUR)",
        "USD" to "$ (USD)",
    )
    val selectedCurrencyName = currencyOptions.firstOrNull { it.first == settings.currency }?.second
        ?: currencyOptions.first().second

    if (showSeedDialog) {
        AlertDialog(
            onDismissRequest = { showSeedDialog = false },
            title = { Text(stringResource(R.string.dialog_seed_title)) },
            text = { Text(stringResource(R.string.dialog_seed_message)) },
            confirmButton = {
                TextButton(onClick = {
                    settingsViewModel.seedDatabase()
                    showSeedDialog = false
                }) {
                    Text(stringResource(R.string.action_seed_confirm), color = androidx.compose.ui.graphics.Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSeedDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        titleTapCount++
                        if (titleTapCount >= 5) {
                            showSeedDialog = true
                            titleTapCount = 0
                        }
                    }
            )

            Text(
                text = stringResource(R.string.settings_language_section),
                style = MaterialTheme.typography.titleMedium
            )

            ExposedDropdownMenuBox(
                expanded = localeMenuExpanded,
                onExpandedChange = { localeMenuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedLocaleName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = localeMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = localeMenuExpanded,
                    onDismissRequest = { localeMenuExpanded = false }
                ) {
                    localeOptions.forEach { (tag, displayName) ->
                        DropdownMenuItem(
                            text = { Text(displayName) },
                            onClick = {
                                settingsViewModel.setLocale(tag)
                                localeMenuExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.settings_date_format_section),
                style = MaterialTheme.typography.titleMedium
            )

            ExposedDropdownMenuBox(
                expanded = dateFormatMenuExpanded,
                onExpandedChange = { dateFormatMenuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedDateFormatName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dateFormatMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = dateFormatMenuExpanded,
                    onDismissRequest = { dateFormatMenuExpanded = false }
                ) {
                    dateFormatOptions.forEach { (format, displayName) ->
                        DropdownMenuItem(
                            text = { Text(displayName) },
                            onClick = {
                                settingsViewModel.setDateFormat(format)
                                dateFormatMenuExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.settings_currency_section),
                style = MaterialTheme.typography.titleMedium
            )

            ExposedDropdownMenuBox(
                expanded = currencyMenuExpanded,
                onExpandedChange = { currencyMenuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedCurrencyName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = currencyMenuExpanded,
                    onDismissRequest = { currencyMenuExpanded = false }
                ) {
                    currencyOptions.forEach { (code, displayName) ->
                        DropdownMenuItem(
                            text = { Text(displayName) },
                            onClick = {
                                settingsViewModel.setCurrency(code)
                                currencyMenuExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.settings_color_section),
                style = MaterialTheme.typography.titleMedium
            )

            FilterChip(
                selected = settings.colorSeed == null,
                onClick = { settingsViewModel.setColorSeed(null) },
                label = { Text(stringResource(R.string.settings_color_device)) },
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PREDEFINED_SEED_COLORS.chunked(4).forEach { rowSeeds ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowSeeds.forEach { seed ->
                            val isSelected = settings.colorSeed == seed
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(seed))
                                    .then(
                                        if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                    .clickable { settingsViewModel.setColorSeed(seed) }
                            )
                        }
                    }
                }
            }
        }
    }
}
