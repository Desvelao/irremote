package app.ir_remote.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.ir_remote.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** App preferences. The language is not stored here: the platform keeps it (docs/APP_STANDARDS.md). */
@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {
    val themeMode: Flow<ThemeMode> = context.settingsStore.data.map { it.themeMode() }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsStore.edit { it[THEME_KEY] = mode.name }
    }

    /** Id of the chosen transmitter (see `TransmitterEntry`); null until the user picks one. */
    val transmitterId: Flow<String?> = context.settingsStore.data.map { it[TRANSMITTER_KEY] }

    suspend fun setTransmitterId(id: String) {
        context.settingsStore.edit { it[TRANSMITTER_KEY] = id }
    }

    /** Developer Mode (Settings → Developer Mode). Off by default. */
    val developerMode: Flow<Boolean> = context.settingsStore.data.map { it[DEVELOPER_KEY] ?: false }

    suspend fun setDeveloperMode(on: Boolean) {
        context.settingsStore.edit { it[DEVELOPER_KEY] = on }
    }

    private fun Preferences.themeMode(): ThemeMode = ThemeMode.fromName(this[THEME_KEY])

    private companion object {
        val THEME_KEY = stringPreferencesKey("theme_mode")
        val TRANSMITTER_KEY = stringPreferencesKey("transmitter_id")
        val DEVELOPER_KEY = booleanPreferencesKey("developer_mode")
    }
}
