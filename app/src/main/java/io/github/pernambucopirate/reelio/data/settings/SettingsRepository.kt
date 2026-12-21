// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.settings

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.pernambucopirate.reelio.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode(val label: String) {
    SYSTEM(str(R.string.system_default)),
    LIGHT(str(R.string.light)),
    DARK(str(R.string.dark)),
}

data class AppSettings(
    val tmdbKey: String = "",
    val omdbKey: String = "",
    /** "" = segue o idioma do app. */
    val language: String = "",
    /** "" = país do aparelho. */
    val region: String = "",
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val amoled: Boolean = false,
    val notifications: Boolean = true,
    val libraryGrid: Boolean = true,
    val maxRefreshRate: Boolean = true,
    val nextcloudUrl: String = "",
    val nextcloudUser: String = "",
    val nextcloudPassword: String = "",
    val nextcloudAuto: Boolean = false,
    val nextcloudLastBackup: Long = 0,
    val notifiedReleases: Set<String> = emptySet(),
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val TMDB = stringPreferencesKey("tmdb_key")
        val OMDB = stringPreferencesKey("omdb_key")
        val LANGUAGE = stringPreferencesKey("language")
        val REGION = stringPreferencesKey("region")
        val THEME = stringPreferencesKey("theme")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val AMOLED = booleanPreferencesKey("amoled")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val LIBRARY_GRID = booleanPreferencesKey("library_grid")
        val MAX_REFRESH = booleanPreferencesKey("max_refresh_rate")
        val NC_URL = stringPreferencesKey("nextcloud_url")
        val NC_USER = stringPreferencesKey("nextcloud_user")
        val NC_PASS = stringPreferencesKey("nextcloud_password")
        val NC_AUTO = booleanPreferencesKey("nextcloud_auto")
        val NC_LAST = longPreferencesKey("nextcloud_last_backup")
        val NOTIFIED = stringSetPreferencesKey("notified_releases")
    }

    val settings: Flow<AppSettings> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            AppSettings(
                tmdbKey = p[Keys.TMDB] ?: BuildConfig.TMDB_API_KEY,
                omdbKey = p[Keys.OMDB] ?: "",
                language = p[Keys.LANGUAGE] ?: "",
                region = p[Keys.REGION] ?: "",
                theme = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
                dynamicColor = p[Keys.DYNAMIC] ?: false,
                amoled = p[Keys.AMOLED] ?: false,
                notifications = p[Keys.NOTIFICATIONS] ?: true,
                libraryGrid = p[Keys.LIBRARY_GRID] ?: true,
                maxRefreshRate = p[Keys.MAX_REFRESH] ?: true,
                nextcloudUrl = p[Keys.NC_URL] ?: "",
                nextcloudUser = p[Keys.NC_USER] ?: "",
                nextcloudPassword = p[Keys.NC_PASS] ?: "",
                nextcloudAuto = p[Keys.NC_AUTO] ?: false,
                nextcloudLastBackup = p[Keys.NC_LAST] ?: 0L,
                notifiedReleases = p[Keys.NOTIFIED] ?: emptySet(),
            )
        }

    suspend fun setTmdbKey(value: String) { context.dataStore.edit { it[Keys.TMDB] = value } }
    suspend fun setOmdbKey(value: String) { context.dataStore.edit { it[Keys.OMDB] = value } }
    suspend fun setLanguage(value: String) { context.dataStore.edit { it[Keys.LANGUAGE] = value } }
    suspend fun setRegion(value: String) { context.dataStore.edit { it[Keys.REGION] = value } }
    suspend fun setTheme(value: ThemeMode) { context.dataStore.edit { it[Keys.THEME] = value.name } }
    suspend fun setDynamicColor(value: Boolean) { context.dataStore.edit { it[Keys.DYNAMIC] = value } }
    suspend fun setAmoled(value: Boolean) { context.dataStore.edit { it[Keys.AMOLED] = value } }
    suspend fun setNotifications(value: Boolean) { context.dataStore.edit { it[Keys.NOTIFICATIONS] = value } }
    suspend fun setLibraryGrid(value: Boolean) { context.dataStore.edit { it[Keys.LIBRARY_GRID] = value } }
    suspend fun setNextcloud(url: String, user: String, password: String) {
        context.dataStore.edit {
            it[Keys.NC_URL] = url.trim()
            it[Keys.NC_USER] = user.trim()
            it[Keys.NC_PASS] = password.trim()
        }
    }
    suspend fun setNextcloudAuto(value: Boolean) { context.dataStore.edit { it[Keys.NC_AUTO] = value } }
    suspend fun setNextcloudLastBackup(value: Long) { context.dataStore.edit { it[Keys.NC_LAST] = value } }
    suspend fun setMaxRefreshRate(value: Boolean) { context.dataStore.edit { it[Keys.MAX_REFRESH] = value } }

    suspend fun addNotified(values: Collection<String>) {
        context.dataStore.edit { p ->
            val merged = (p[Keys.NOTIFIED] ?: emptySet()) + values
            // Mantém o conjunto pequeno.
            p[Keys.NOTIFIED] = if (merged.size > 400) merged.toList().takeLast(300).toSet() else merged
        }
    }
}
