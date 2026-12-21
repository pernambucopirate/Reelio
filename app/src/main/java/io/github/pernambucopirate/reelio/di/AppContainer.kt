// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.di

import android.content.Context
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.RatingsRepository
import io.github.pernambucopirate.reelio.data.backup.BackupManager
import io.github.pernambucopirate.reelio.data.local.AppDatabase
import io.github.pernambucopirate.reelio.data.local.MovieDao
import io.github.pernambucopirate.reelio.data.remote.NextcloudClient
import io.github.pernambucopirate.reelio.data.remote.OmdbClient
import io.github.pernambucopirate.reelio.data.remote.RetryOn429Interceptor
import io.github.pernambucopirate.reelio.data.remote.TmdbApi
import io.github.pernambucopirate.reelio.data.remote.TmdbAuthInterceptor
import io.github.pernambucopirate.reelio.data.settings.AppSettings
import io.github.pernambucopirate.reelio.data.settings.SettingsRepository
import io.github.pernambucopirate.reelio.i18n.L
import io.github.pernambucopirate.reelio.i18n.LocaleHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Configuração lida em tempo real pelos interceptors (sem esperar o DataStore). */
class RuntimeConfig {
    @Volatile var tmdbKey: String = ""
    @Volatile var omdbKey: String = ""
    // Valores efetivos (já resolvidos a partir de "seguir o app" / "país do aparelho").
    @Volatile var language: String = LocaleHelper.tmdbLanguage(L.locale)
    @Volatile var region: String = LocaleHelper.deviceRegion()
    @Volatile var maxRefreshRate: Boolean = true
}

/** Injeção de dependências manual: um único container por processo. */
class AppContainer(val context: Context) {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        isLenient = true
        encodeDefaults = true
    }

    val config = RuntimeConfig()
    val settings = SettingsRepository(context)

    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val tmdbClient: OkHttpClient = baseClient.newBuilder()
        .addInterceptor(TmdbAuthInterceptor(config))
        .addInterceptor(RetryOn429Interceptor())
        .build()

    val tmdbApi: TmdbApi = Retrofit.Builder()
        .baseUrl("https://api.themoviedb.org/3/")
        .client(tmdbClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TmdbApi::class.java)

    val omdb = OmdbClient(baseClient, json)
    val database: AppDatabase = AppDatabase.build(context)
    val dao: MovieDao = database.movieDao()
    val movies = MovieRepository(tmdbApi, config, baseClient)
    val library = LibraryRepository(database, dao, movies, config, appScope)
    val ratings = RatingsRepository(dao, omdb, config)
    val nextcloud = NextcloudClient(baseClient)
    val backup = BackupManager(context, database, dao, library, movies, ratings, settings, nextcloud, json, appScope)

    fun start() {
        val initial = runBlocking { settings.settings.first() }
        applySettings(initial)
        appScope.launch { settings.settings.collect { applySettings(it) } }
    }

    private fun applySettings(s: AppSettings) {
        config.tmdbKey = s.tmdbKey
        config.omdbKey = s.omdbKey
        config.region = s.region.ifBlank { LocaleHelper.deviceRegion() }
        config.maxRefreshRate = s.maxRefreshRate
        val language = s.language.ifBlank { LocaleHelper.tmdbLanguage(L.locale) }
        if (config.language != language) {
            config.language = language.ifBlank { LocaleHelper.tmdbLanguage(L.locale) }
            movies.clearCaches()
        }
    }

    // Atualizam a configuração em memória antes de gravar, para as próximas requisições já usarem.
    suspend fun saveTmdbKey(key: String) {
        config.tmdbKey = key.trim()
        settings.setTmdbKey(key.trim())
    }

    suspend fun saveOmdbKey(key: String) {
        config.omdbKey = key.trim()
        settings.setOmdbKey(key.trim())
    }

    suspend fun saveLanguage(language: String) {
        config.language = language.ifBlank { LocaleHelper.tmdbLanguage(L.locale) }
        movies.clearCaches()
        settings.setLanguage(language)
    }

    suspend fun saveRegion(region: String) {
        config.region = region.ifBlank { LocaleHelper.deviceRegion() }
        settings.setRegion(region)
    }
}
