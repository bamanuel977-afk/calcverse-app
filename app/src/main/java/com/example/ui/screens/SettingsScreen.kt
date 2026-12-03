package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.AngleUnit
import com.example.model.AppSettings
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.LabeledCheckbox
import com.example.ui.theme.LocalCalcverseColors
import com.example.ui.theme.ThemeMode
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAngleUnit: (AngleUnit) -> Unit,
    onSetPrecision: (Int) -> Unit,
    onSetThousandSeparators: (Boolean) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onResetFavorites: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showResetFavDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Appearance Card
        item {
            SettingsSectionCard(title = stringResource(R.string.settings_appearance)) {
                Text(
                    text = "Color Theme",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                val themeOptions = listOf(
                    ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                    ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                    ThemeMode.LIGHT to stringResource(R.string.settings_theme_light)
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    themeOptions.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = themeOptions.size),
                            modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Calculation Preferences Card
        item {
            SettingsSectionCard(title = stringResource(R.string.settings_calculation)) {
                Text(
                    text = stringResource(R.string.settings_angle_unit),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                val angleOptions = listOf(AngleUnit.DEG to "Degrees (DEG)", AngleUnit.RAD to "Radians (RAD)")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    angleOptions.forEachIndexed { index, (unit, label) ->
                        SegmentedButton(
                            selected = settings.angleUnit == unit,
                            onClick = { onSetAngleUnit(unit) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = angleOptions.size),
                            modifier = Modifier.testTag("settings_angle_${unit.name.lowercase()}")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_precision),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${settings.decimalPrecision} decimals",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.decimalPrecision.toFloat(),
                    onValueChange = { onSetPrecision(it.roundToInt()) },
                    valueRange = 2f..10f,
                    steps = 7,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("settings_precision_slider")
                )

                HorizontalDivider(color = LocalCalcverseColors.current.cardBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(6.dp))

                LabeledCheckbox(
                    checked = settings.useThousandSeparators,
                    onCheckedChange = onSetThousandSeparators,
                    label = stringResource(R.string.settings_thousands_label),
                    subtitle = "Display 1,250,000 instead of 1250000",
                    testTagName = "settings_thousands_checkbox"
                )

                LabeledCheckbox(
                    checked = settings.hapticFeedback,
                    onCheckedChange = onSetHapticFeedback,
                    label = stringResource(R.string.settings_haptics_label),
                    subtitle = "Subtle vibration when tapping calculator keys",
                    testTagName = "settings_haptics_checkbox"
                )
            }
        }

        // Data & Storage Card
        item {
            SettingsSectionCard(title = stringResource(R.string.settings_data)) {
                OutlinedButton(
                    onClick = { showClearHistoryDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_clear_history_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_clear_history_btn))
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showResetFavDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_reset_favorites_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_reset_favorites_btn))
                }
            }
        }

        // About Card (Minimal: App name and version only)
        item {
            SettingsSectionCard(title = stringResource(R.string.settings_about)) {
                Text(
                    text = "CALCVERSE",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showClearHistoryDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.calc_clear_history),
            message = stringResource(R.string.calc_clear_history_msg),
            confirmLabel = stringResource(R.string.action_clear),
            isDestructive = true,
            onConfirm = {
                onClearHistory()
                showClearHistoryDialog = false
                onShowMessage("Calculation history cleared")
            },
            onDismiss = { showClearHistoryDialog = false }
        )
    }

    if (showResetFavDialog) {
        ConfirmationDialog(
            title = "Reset Favorite Tools?",
            message = "Restore the default set of favorite tools on your Home dashboard?",
            confirmLabel = stringResource(R.string.action_reset),
            onConfirm = {
                onResetFavorites()
                showResetFavDialog = false
                onShowMessage("Favorites restored to defaults")
            },
            onDismiss = { showResetFavDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalCalcverseColors.current.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
