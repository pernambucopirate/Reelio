// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.pernambucopirate.reelio.ui.screens.settings

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import io.github.pernambucopirate.reelio.i18n.L
import io.github.pernambucopirate.reelio.i18n.LocaleHelper
import io.github.pernambucopirate.reelio.ui.Links
import io.github.pernambucopirate.reelio.ui.copyText
import io.github.pernambucopirate.reelio.ui.findActivity
import io.github.pernambucopirate.reelio.ui.openUrl
import java.util.Locale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import io.github.pernambucopirate.reelio.data.remote.NextcloudClient
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.BuildConfig
import io.github.pernambucopirate.reelio.data.backup.OperationProgress
import io.github.pernambucopirate.reelio.data.settings.AppSettings
import io.github.pernambucopirate.reelio.data.settings.ThemeMode
import io.github.pernambucopirate.reelio.di.AppContainer
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.safeOpen
import io.github.pernambucopirate.reelio.util.Fmt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings?> =
        c.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val progress: StateFlow<OperationProgress?> = c.backup.progress
    val message: StateFlow<String?> = c.backup.message

    fun consumeMessage() = c.backup.clearMessage()

    suspend fun saveTmdbKey(key: String): String? {
        val error = c.movies.validateKey(key)
        if (error == null) c.saveTmdbKey(key)
        return error
    }

    suspend fun saveOmdbKey(key: String): String? {
        if (key.isBlank()) {
            c.saveOmdbKey("")
            return null
        }
        return if (c.omdb.validate(key)) {
            c.saveOmdbKey(key)
            // Já baixa as notas do IMDb/Metacritic da biblioteca.
            c.backup.fetchExternalRatings()
            null
        } else {
            str(R.string.invalid_omdb_key_no_connection)
        }
    }

    fun setLanguage(v: String) {
        viewModelScope.launch { c.saveLanguage(v) }
    }

    fun setRegion(v: String) {
        viewModelScope.launch { c.saveRegion(v) }
    }

    fun setTheme(v: ThemeMode) {
        viewModelScope.launch { c.settings.setTheme(v) }
    }

    fun setDynamic(v: Boolean) {
        viewModelScope.launch { c.settings.setDynamicColor(v) }
    }

    fun setAmoled(v: Boolean) {
        viewModelScope.launch { c.settings.setAmoled(v) }
    }

    fun setMaxRefresh(v: Boolean) {
        c.config.maxRefreshRate = v
        viewModelScope.launch { c.settings.setMaxRefreshRate(v) }
    }

    fun setNotifications(v: Boolean) {
        viewModelScope.launch { c.settings.setNotifications(v) }
    }

    suspend fun saveNextcloud(url: String, user: String, password: String): String? {
        val error = c.nextcloud.test(NextcloudClient.Account(url, user, password))
        if (error == null) c.settings.setNextcloud(url, user, password)
        return error
    }

    fun disconnectNextcloud() {
        viewModelScope.launch {
            c.settings.setNextcloud("", "", "")
            c.settings.setNextcloudAuto(false)
        }
    }

    fun setNextcloudAuto(v: Boolean) {
        viewModelScope.launch { c.settings.setNextcloudAuto(v) }
    }

    fun cloudBackup() = c.backup.cloudBackup()
    fun cloudRestore() = c.backup.cloudRestore()

    fun export(uri: Uri) = c.backup.export(uri)
    fun import(uri: Uri) = c.backup.import(uri)
    fun importLetterboxd(uri: Uri) = c.backup.importLetterboxd(uri)
    fun importShowly(uri: Uri) = c.backup.importShowly(uri)
    fun fetchRatings() = c.backup.fetchExternalRatings()
    fun refreshMetadata() = c.backup.refreshMetadata()
    fun clearAll() = c.backup.clearAll()
}

private enum class SettingsDialog { APP_LANGUAGE, TMDB, OMDB, LANGUAGE, REGION, THEME, CLEAR, LETTERBOXD, SHOWLY, NEXTCLOUD, CLOUD_RESTORE }

/** Idiomas de títulos e sinopses aceitos pelo TMDB (o nome aparece no idioma do app). */
private val CONTENT_LANGUAGES = listOf(
    "pt-BR", "pt-PT", "en-US", "en-GB", "es-ES", "es-MX", "fr-FR", "fr-CA", "it-IT", "de-DE",
    "zh-CN", "zh-TW", "ja-JP", "ko-KR", "hi-IN", "ar-SA", "bn-BD", "ru-RU", "ur-PK",
    "tr-TR", "pl-PL", "nl-NL", "id-ID", "uk-UA", "fa-IR", "th-TH", "vi-VN",
)

private val REGIONS = listOf(
    "BR", "PT", "US", "GB", "CA", "AU", "IE", "NZ", "MX", "AR", "CL", "CO", "PE", "ES", "FR", "BE", "CH",
    "DE", "AT", "IT", "NL", "SE", "NO", "DK", "FI", "PL", "TR", "RU", "UA", "IN", "PK", "BD", "CN", "TW",
    "HK", "JP", "KR", "ID", "PH", "TH", "VN", "MY", "SG", "SA", "AE", "EG", "MA", "DZ", "NG", "ZA",
)

private fun languageName(tag: String): String =
    Locale.forLanguageTag(tag).getDisplayName(L.locale).replaceFirstChar { it.titlecase(L.locale) }

@Composable
fun SettingsScreen() {
    val vm = appViewModel { SettingsViewModel(it) }
    val settingsState by vm.settings.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }

    LaunchedEffect(message) {
        val m = message
        if (m != null) {
            snackbar.showSnackbar(m, withDismissAction = true, duration = SnackbarDuration.Long)
            vm.consumeMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.export(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.import(uri)
    }
    val letterboxdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importLetterboxd(uri)
    }
    val showlyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importShowly(uri)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setNotifications(granted)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(str(R.string.settings), fontWeight = FontWeight.Bold) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val s = settingsState
        if (s == null) {
            Spacer(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            progress?.let { p -> item(key = "progress") { ProgressCard(p) } }

            item { SectionLabel(str(R.string.accounts_apis)) }
            item {
                SettingItem(
                    Icons.Filled.Key,
                    str(R.string.tmdb_key),
                    if (s.tmdbKey.isBlank()) str(R.string.not_set) else str(R.string.set, s.tmdbKey.takeLast(4)),
                ) { dialog = SettingsDialog.TMDB }
            }
            item {
                SettingItem(
                    Icons.Filled.Star,
                    str(R.string.imdb_rotten_tomatoes_metacritic_ratings),
                    if (s.omdbKey.isBlank()) str(R.string.recommended_free_omdb_key_use) else str(R.string.enabled_omdb),
                ) { dialog = SettingsDialog.OMDB }
            }
            if (s.omdbKey.isNotBlank()) {
                item {
                    SettingItem(
                        Icons.Filled.Refresh,
                        str(R.string.download_imdb_metacritic_ratings),
                        str(R.string.every_movie_library_up_900),
                    ) { vm.fetchRatings() }
                }
            }

            item { SectionLabel(str(R.string.content)) }
            item {
                SettingItem(
                    Icons.Filled.Language,
                    str(R.string.app_language),
                    LocaleHelper.currentName(context, str(R.string.language_system)),
                ) { dialog = SettingsDialog.APP_LANGUAGE }
            }
            item {
                SettingItem(
                    Icons.Filled.Translate,
                    str(R.string.language_titles_overviews),
                    if (s.language.isBlank()) str(R.string.content_language_follow_app, languageName(LocaleHelper.tmdbLanguage(L.locale)))
                    else languageName(s.language),
                ) { dialog = SettingsDialog.LANGUAGE }
            }
            item {
                SettingItem(
                    Icons.Filled.Public,
                    str(R.string.region),
                    str(R.string.release_dates_age_ratings_where, Fmt.country(s.region.ifBlank { LocaleHelper.deviceRegion() })),
                ) { dialog = SettingsDialog.REGION }
            }

            item { SectionLabel(str(R.string.appearance)) }
            item { SettingItem(Icons.Filled.DarkMode, str(R.string.theme), s.theme.label) { dialog = SettingsDialog.THEME } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    SwitchItem(Icons.Filled.Palette, str(R.string.wallpaper_colors_material_you), null, s.dynamicColor) { vm.setDynamic(it) }
                }
            }
            item { SwitchItem(Icons.Filled.InvertColors, str(R.string.pure_black_amoled), str(R.string.dark_theme), s.amoled) { vm.setAmoled(it) } }
            item {
                SwitchItem(
                    Icons.Filled.Speed,
                    str(R.string.maximum_refresh_rate),
                    str(R.string.scroll_at_120_hz_supported),
                    s.maxRefreshRate,
                ) { vm.setMaxRefresh(it) }
            }

            item { SectionLabel(str(R.string.notifications)) }
            item {
                SwitchItem(
                    Icons.Filled.Notifications,
                    str(R.string.notify_about_watchlist_releases),
                    str(R.string.checks_twice_day),
                    s.notifications,
                ) { enabled ->
                    val needsPermission = enabled && Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    if (needsPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.setNotifications(enabled)
                }
            }

            item { SectionLabel("Nextcloud") }
            val ncConnected = s.nextcloudUrl.isNotBlank() && s.nextcloudPassword.isNotBlank()
            item {
                SettingItem(
                    Icons.Filled.Cloud,
                    if (ncConnected) str(R.string.nextcloud_account) else str(R.string.connect_nextcloud),
                    if (ncConnected) "${s.nextcloudUser} · ${s.nextcloudUrl.removePrefix("https://").removePrefix("http://")}"
                    else str(R.string.back_up_data_own_cloud),
                ) { dialog = SettingsDialog.NEXTCLOUD }
            }
            if (ncConnected) {
                item {
                    SettingItem(
                        Icons.Filled.CloudUpload,
                        str(R.string.back_up_now),
                        if (s.nextcloudLastBackup > 0) {
                            str(R.string.last_backup_at, Fmt.date(Fmt.toLocalDate(s.nextcloudLastBackup)), Fmt.time(s.nextcloudLastBackup))
                        } else {
                            str(R.string.no_backup_sent_yet)
                        },
                    ) { vm.cloudBackup() }
                }
                item {
                    SwitchItem(
                        Icons.Filled.CloudSync,
                        str(R.string.daily_automatic_backup),
                        str(R.string.sends_one_copy_day_when),
                        s.nextcloudAuto,
                    ) { vm.setNextcloudAuto(it) }
                }
                item {
                    SettingItem(Icons.Filled.CloudDownload, str(R.string.restore_from_nextcloud), str(R.string.merges_cloud_backup_current_data)) {
                        dialog = SettingsDialog.CLOUD_RESTORE
                    }
                }
            }

            item { SectionLabel(str(R.string.data)) }
            item {
                SettingItem(Icons.Filled.Upload, str(R.string.export_backup), str(R.string.saves_everything_json_file)) {
                    exportLauncher.launch("reelio-backup-${LocalDate.now()}.json")
                }
            }
            item {
                SettingItem(Icons.Filled.Download, str(R.string.import_backup), str(R.string.merges_current_data_without_deleting)) {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
                }
            }
            item {
                SettingItem(Icons.Filled.SwapHoriz, str(R.string.import_from_showly), str(R.string.watched_watchlist_ratings_lists)) {
                    dialog = SettingsDialog.SHOWLY
                }
            }
            item {
                SettingItem(Icons.Filled.SwapHoriz, str(R.string.import_from_letterboxd), str(R.string.diary_ratings_watched_watchlist)) {
                    dialog = SettingsDialog.LETTERBOXD
                }
            }
            item {
                SettingItem(Icons.Filled.Refresh, str(R.string.update_metadata), str(R.string.downloads_cast_genres_dates_again)) {
                    vm.refreshMetadata()
                }
            }
            item {
                SettingItem(Icons.Filled.DeleteForever, str(R.string.delete_all_data), str(R.string.removes_history_lists_ratings_from)) {
                    dialog = SettingsDialog.CLEAR
                }
            }

            item { SectionLabel(str(R.string.about)) }
            item {
                SettingItem(
                    Icons.Filled.Info,
                    "Reelio ${BuildConfig.VERSION_NAME}",
                    str(R.string.data_images_provided_by_tmdb),
                ) { uriHandler.safeOpen("https://www.themoviedb.org") }
            }
            item {
                SettingItem(Icons.Filled.Code, str(R.string.github_repo), str(R.string.github_repo_desc)) { openUrl(context, Links.GITHUB) }
            }
            item {
                SettingItem(Icons.Filled.BugReport, str(R.string.report_issue), null) { openUrl(context, Links.ISSUES) }
            }
            item {
                SettingItem(Icons.Filled.PrivacyTip, str(R.string.privacy_title), str(R.string.privacy_desc)) { openUrl(context, Links.PRIVACY) }
            }
            item {
                Text(
                    str(R.string.translations_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            item { SectionLabel(str(R.string.donation_title)) }
            item { DonationCard() }
        }

        when (dialog) {
            SettingsDialog.TMDB -> KeyDialog(
                title = str(R.string.tmdb_key),
                description = str(R.string.paste_api_key_v3_api),
                initial = s.tmdbKey,
                allowEmpty = false,
                onDismiss = { dialog = null },
                onSave = { vm.saveTmdbKey(it) },
            )
            SettingsDialog.OMDB -> KeyDialog(
                title = str(R.string.omdb_key),
                description = str(R.string.free_at_omdbapi_com_apikey),
                initial = s.omdbKey,
                allowEmpty = true,
                onDismiss = { dialog = null },
                onSave = { vm.saveOmdbKey(it) },
                link = "https://www.omdbapi.com/apikey.aspx",
            )
            SettingsDialog.APP_LANGUAGE -> OptionDialog(
                title = str(R.string.app_language),
                options = listOf("" to str(R.string.language_system)) + LocaleHelper.LANGUAGES.map { it.tag to it.nativeName },
                selected = LocaleHelper.savedTag(context),
                onSelect = { tag ->
                    if (tag != LocaleHelper.savedTag(context)) context.findActivity()?.let { LocaleHelper.change(it, tag) }
                },
                onDismiss = { dialog = null },
            )
            SettingsDialog.LANGUAGE -> OptionDialog(
                title = str(R.string.language),
                options = listOf("" to str(R.string.content_language_follow_app, languageName(LocaleHelper.tmdbLanguage(L.locale)))) +
                    CONTENT_LANGUAGES.map { it to languageName(it) },
                selected = s.language,
                onSelect = { vm.setLanguage(it) },
                onDismiss = { dialog = null },
            )
            SettingsDialog.REGION -> OptionDialog(
                title = str(R.string.region),
                options = listOf("" to str(R.string.region_auto, Fmt.country(LocaleHelper.deviceRegion()))) +
                    REGIONS.map { it to "${Fmt.country(it)} ($it)" }.sortedBy { it.second },
                selected = s.region,
                onSelect = { vm.setRegion(it) },
                onDismiss = { dialog = null },
            )
            SettingsDialog.THEME -> OptionDialog(
                title = str(R.string.theme),
                options = ThemeMode.entries.map { it to it.label },
                selected = s.theme,
                onSelect = { vm.setTheme(it) },
                onDismiss = { dialog = null },
            )
            SettingsDialog.CLEAR -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(str(R.string.delete_everything)) },
                text = { Text(str(R.string.permanently_removes_history_ratings_lists)) },
                confirmButton = {
                    TextButton(onClick = {
                        dialog = null
                        vm.clearAll()
                    }) { Text(str(R.string.delete_everything_2), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text(str(R.string.cancel)) } },
            )
            SettingsDialog.LETTERBOXD -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(str(R.string.import_from_letterboxd)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(str(R.string.t_1_letterboxd_website_settings_import))
                        Text(str(R.string.t_2_download_zip_file_phone))
                        Text(str(R.string.t_3_tap_choose_file_select))
                        Text(
                            str(R.string.each_movie_looked_up_tmdb),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        dialog = null
                        letterboxdLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "text/csv", "text/comma-separated-values", "text/plain", "application/octet-stream", "*/*"))
                    }) { Text(str(R.string.choose_file)) }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text(str(R.string.cancel)) } },
            )
            SettingsDialog.SHOWLY -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(str(R.string.import_from_showly)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(str(R.string.t_1_showly_settings_backup_restore))
                        Text(str(R.string.t_2_tap_choose_file_select))
                        Text(
                            str(R.string.movies_are_matched_by_tmdb),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        dialog = null
                        showlyLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
                    }) { Text(str(R.string.choose_file)) }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text(str(R.string.cancel)) } },
            )
            SettingsDialog.NEXTCLOUD -> NextcloudDialog(
                initialUrl = s.nextcloudUrl,
                initialUser = s.nextcloudUser,
                connected = s.nextcloudPassword.isNotBlank(),
                onDismiss = { dialog = null },
                onSave = { url, user, pass -> vm.saveNextcloud(url, user, pass) },
                onDisconnect = {
                    vm.disconnectNextcloud()
                    dialog = null
                },
            )
            SettingsDialog.CLOUD_RESTORE -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(str(R.string.restore_from_nextcloud_2)) },
                text = { Text(str(R.string.backup_reelio_folder_merged_data)) },
                confirmButton = {
                    TextButton(onClick = {
                        dialog = null
                        vm.cloudRestore()
                    }) { Text(str(R.string.restore)) }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text(str(R.string.cancel)) } },
            )
            null -> Unit
        }
    }
}

@Composable
private fun DonationCard() {
    val context = LocalContext.current
    Card(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(str(R.string.donation_message), style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
            }
            Button(onClick = { openUrl(context, Links.KOFI) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.LocalCafe, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(str(R.string.donation_kofi))
            }
            Surface(
                onClick = { copyText(context, Links.PIX_KEY) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(str(R.string.donation_pix), style = MaterialTheme.typography.labelLarge)
                        Text(
                            Links.PIX_KEY,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(str(R.string.tap_to_copy), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Icon(Icons.Filled.ContentCopy, contentDescription = str(R.string.tap_to_copy))
                }
            }
            OutlinedButton(onClick = { openUrl(context, Links.GITHUB) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(str(R.string.github_repo))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingItem(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = if (subtitle != null) { { Text(subtitle) } } else null,
        leadingContent = { Icon(icon, contentDescription = null) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun SwitchItem(icon: ImageVector, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = if (subtitle != null) { { Text(subtitle) } } else null,
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        modifier = Modifier.clickable { onChange(!checked) },
    )
}

@Composable
private fun ProgressCard(p: OperationProgress) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(p.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            if (p.total > 0) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = { p.current / p.total.toFloat() }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Text(str(R.string.of, p.current, p.total), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun KeyDialog(
    title: String,
    description: String,
    initial: String,
    allowEmpty: Boolean,
    onDismiss: () -> Unit,
    onSave: suspend (String) -> String?,
    link: String? = null,
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var value by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(description, style = MaterialTheme.typography.bodySmall)
                if (link != null) {
                    TextButton(onClick = { uriHandler.safeOpen(link) }) { Text(str(R.string.open_website)) }
                }
                val err = error
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        value = it.trim()
                        error = null
                    },
                    singleLine = true,
                    isError = err != null,
                    supportingText = if (err != null) { { Text(err) } } else null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && (allowEmpty || value.isNotBlank()),
                onClick = {
                    scope.launch {
                        saving = true
                        val result = onSave(value)
                        saving = false
                        if (result == null) onDismiss() else error = result
                    }
                },
            ) { Text(if (saving) str(R.string.validating) else str(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(str(R.string.cancel)) } },
    )
}

@Composable
private fun <T> OptionDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (value, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSelect(value)
                                onDismiss()
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = {
                            onSelect(value)
                            onDismiss()
                        })
                        Spacer(Modifier.width(8.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(str(R.string.close)) } },
    )
}

@Composable
private fun NextcloudDialog(
    initialUrl: String,
    initialUser: String,
    connected: Boolean,
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String) -> String?,
    onDisconnect: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(initialUrl) }
    var user by remember { mutableStateOf(initialUser) }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nextcloud") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    str(R.string.use_app_password_nextcloud_personal),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it.trim(); error = null },
                    label = { Text(str(R.string.server_address)) },
                    placeholder = { Text("https://cloud.example.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it.trim(); error = null },
                    label = { Text(str(R.string.username)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.trim(); error = null },
                    label = { Text(if (connected) str(R.string.app_password_type_again_change) else str(R.string.app_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                val err = error
                if (err != null) Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                if (connected) {
                    TextButton(onClick = onDisconnect) { Text(str(R.string.disconnect), color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && url.isNotBlank() && user.isNotBlank() && password.isNotBlank(),
                onClick = {
                    scope.launch {
                        saving = true
                        val result = onSave(url, user, password)
                        saving = false
                        if (result == null) onDismiss() else error = result
                    }
                },
            ) { Text(if (saving) str(R.string.testing) else str(R.string.connect)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(str(R.string.cancel)) } },
    )
}
