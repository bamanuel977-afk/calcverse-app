package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AngleUnit
import com.example.model.AppSettings
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "calcverse_settings"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ANGLE_UNIT = stringPreferencesKey("angle_unit")
        val DECIMAL_PRECISION = intPreferencesKey("decimal_precision")
        val THOUSAND_SEPARATORS = booleanPreferencesKey("thousand_separators")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val FAVORITES_SEEDED = booleanPreferencesKey("favorites_seeded")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
        } ?: ThemeMode.SYSTEM

        val angle = prefs[Keys.ANGLE_UNIT]?.let {
            runCatching { AngleUnit.valueOf(it) }.getOrDefault(AngleUnit.DEG)
        } ?: AngleUnit.DEG

        AppSettings(
            themeMode = theme,
            angleUnit = angle,
            decimalPrecision = (prefs[Keys.DECIMAL_PRECISION] ?: 6).coerceIn(2, 10),
            useThousandSeparators = prefs[Keys.THOUSAND_SEPARATORS] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true
        )
    }

    val favoritesSeededFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.FAVORITES_SEEDED] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAngleUnit(unit: AngleUnit) {
        context.settingsDataStore.edit { it[Keys.ANGLE_UNIT] = unit.name }
    }

    suspend fun setDecimalPrecision(precision: Int) {
        context.settingsDataStore.edit {
            it[Keys.DECIMAL_PRECISION] = precision.coerceIn(2, 10)
        }
    }

    suspend fun setThousandSeparators(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.THOUSAND_SEPARATORS] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun markFavoritesSeeded() {
        context.settingsDataStore.edit { it[Keys.FAVORITES_SEEDED] = true }
    }
}
