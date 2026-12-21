// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import io.github.pernambucopirate.reelio.data.remote.CollectionDto
import io.github.pernambucopirate.reelio.data.remote.GenreDto
import io.github.pernambucopirate.reelio.data.remote.MovieDetailsDto
import io.github.pernambucopirate.reelio.data.remote.MovieSummaryDto
import io.github.pernambucopirate.reelio.data.remote.PagedResponse
import io.github.pernambucopirate.reelio.data.remote.PersonDetailsDto
import io.github.pernambucopirate.reelio.data.remote.PersonSearchDto
import io.github.pernambucopirate.reelio.data.remote.TmdbApi
import io.github.pernambucopirate.reelio.di.RuntimeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.LocalDate

enum class DiscoverSort(val apiValue: String, val label: String) {
    POPULARITY("popularity.desc", str(R.string.popularity)),
    RATING("vote_average.desc", str(R.string.highest_rated)),
    VOTES("vote_count.desc", str(R.string.most_voted)),
    NEWEST("primary_release_date.desc", str(R.string.newest_releases)),
    OLDEST("primary_release_date.asc", str(R.string.oldest)),
    REVENUE("revenue.desc", str(R.string.highest_grossing)),
}

data class DiscoverFilter(
    val genres: Set<Int> = emptySet(),
    val keywords: Set<Int> = emptySet(),
    val sort: DiscoverSort = DiscoverSort.POPULARITY,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val minRating: Float = 0f,
    val minVotes: Int = 50,
    val originalLanguage: String? = null,
) {
    val activeCount: Int
        get() = listOf(
            genres.isNotEmpty(), keywords.isNotEmpty(), sort != DiscoverSort.POPULARITY,
            yearFrom != null || yearTo != null, minRating > 0f, minVotes != 50, originalLanguage != null,
        ).count { it }

    fun toQuery(region: String, page: Int): Map<String, String> = buildMap {
        put("page", page.toString())
        put("sort_by", sort.apiValue)
        put("include_adult", "false")
        put("region", region)
        if (genres.isNotEmpty()) put("with_genres", genres.joinToString(","))
        if (keywords.isNotEmpty()) put("with_keywords", keywords.joinToString("|"))
        yearFrom?.let { put("primary_release_date.gte", "$it-01-01") }
        when {
            yearTo != null -> put("primary_release_date.lte", "$yearTo-12-31")
            sort == DiscoverSort.NEWEST -> put("primary_release_date.lte", LocalDate.now().toString())
        }
        if (minRating > 0f) put("vote_average.gte", minRating.toString())
        val votes = if (sort == DiscoverSort.RATING) maxOf(minVotes, 300) else minVotes
        if (votes > 0) put("vote_count.gte", votes.toString())
        originalLanguage?.let { put("with_original_language", it) }
    }
}

/** Acesso remoto ao TMDB. */
class MovieRepository(
    private val api: TmdbApi,
    private val config: RuntimeConfig,
    private val plainClient: OkHttpClient,
) {
    @Volatile private var genreCache: List<GenreDto>? = null
    private val _genreNames = MutableStateFlow<Map<Int, String>>(emptyMap())
    val genreNames: StateFlow<Map<Int, String>> = _genreNames.asStateFlow()
    private val _collectionNames = MutableStateFlow<Map<Int, String>>(emptyMap())
    val collectionNames: StateFlow<Map<Int, String>> = _collectionNames.asStateFlow()

    fun clearCaches() {
        genreCache = null
        _genreNames.value = emptyMap()
        _collectionNames.value = emptyMap()
    }

    suspend fun genres(): List<GenreDto> {
        genreCache?.let { return it }
        val lang = config.language
        val list = api.genres(language = lang).genres.sortedBy { it.name }
        if (config.language == lang) {
            genreCache = list
            _genreNames.value = list.associate { it.id to it.name }
        }
        return list
    }

    suspend fun ensureGenresLoaded() {
        if (genreCache == null) runCatching { genres() }
    }

    suspend fun trending(window: String, page: Int = 1): PagedResponse<MovieSummaryDto> = api.trending(window, page)
    suspend fun popular(page: Int = 1) = api.popular(page, config.region)
    suspend fun topRated(page: Int = 1) = api.topRated(page, config.region)
    suspend fun nowPlaying(page: Int = 1) = api.nowPlaying(page, config.region)
    suspend fun upcoming(page: Int = 1) = api.upcoming(page, config.region)
    suspend fun discover(filter: DiscoverFilter, page: Int = 1) = api.discover(filter.toQuery(config.region, page))
    suspend fun recommendations(id: Int, page: Int = 1) = api.recommendations(id, page)

    suspend fun searchMovies(query: String, page: Int = 1, year: Int? = null): PagedResponse<MovieSummaryDto> =
        api.searchMovies(query, page, year)

    suspend fun searchPeople(query: String, page: Int = 1): PagedResponse<PersonSearchDto> =
        api.searchPeople(query, page)

    suspend fun details(id: Int): MovieDetailsDto {
        val lang = config.language
        val short = lang.substringBefore('-')
        val d = api.movieDetails(
            id = id,
            append = DETAILS_APPEND,
            language = lang,
            videoLanguages = "$short,en,null",
        )
        if (d.overview.isNotBlank() || short == "en") return d
        // Sem sinopse traduzida: usa a sinopse em inglês.
        val en = runCatching { api.movieDetails(id = id, language = "en-US") }.getOrNull() ?: return d
        return d.copy(overview = en.overview, tagline = d.tagline.ifBlank { en.tagline })
    }

    suspend fun person(id: Int): PersonDetailsDto {
        val lang = config.language
        val p = api.person(id, append = "movie_credits", language = lang)
        if (p.biography.isNotBlank() || lang.startsWith("en")) return p
        val en = runCatching { api.person(id, append = null, language = "en-US") }.getOrNull() ?: return p
        return p.copy(biography = en.biography)
    }

    suspend fun collection(id: Int): CollectionDto {
        val lang = config.language
        val c = api.collection(id, language = lang)
        if (config.language == lang && c.name.isNotBlank()) {
            _collectionNames.update { it + (id to c.name) }
        }
        return c
    }

    suspend fun ensureCollectionNames(ids: Collection<Int>) {
        val missing = ids.distinct().filter { it !in _collectionNames.value }
        if (missing.isEmpty()) return
        val lang = config.language
        val fetched = buildMap {
            for (id in missing) {
                if (config.language != lang) return
                runCatching { api.collection(id, language = lang) }.getOrNull()
                    ?.takeIf { it.name.isNotBlank() }
                    ?.let { put(id, it.name) }
            }
        }
        if (fetched.isNotEmpty() && config.language == lang) {
            _collectionNames.update { it + fetched }
        }
    }

    /** Retorna null se a chave funciona, ou a mensagem de erro. */
    suspend fun validateKey(key: String): String? = withContext(Dispatchers.IO) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return@withContext str(R.string.paste_api_key)
        val urlBuilder = "https://api.themoviedb.org/3/configuration".toHttpUrl().newBuilder()
        val request = Request.Builder()
        if (trimmed.startsWith("eyJ")) {
            request.header("Authorization", "Bearer $trimmed")
        } else {
            urlBuilder.addQueryParameter("api_key", trimmed)
        }
        try {
            plainClient.newCall(request.url(urlBuilder.build()).build()).execute().use { resp ->
                when {
                    resp.isSuccessful -> null
                    resp.code == 401 -> str(R.string.tmdb_rejected_key_make_sure)
                    else -> str(R.string.tmdb_responded_error, resp.code)
                }
            }
        } catch (e: IOException) {
            str(R.string.err_no_connection_detail, e.message ?: str(R.string.err_check_internet))
        }
    }

    companion object {
        const val DETAILS_APPEND =
            "credits,videos,release_dates,watch/providers,recommendations,similar,keywords,external_ids"
    }
}
