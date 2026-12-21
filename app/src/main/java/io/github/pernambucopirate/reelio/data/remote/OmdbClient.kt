// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.remote

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class OmdbRating(
    @SerialName("Source") val source: String = "",
    @SerialName("Value") val value: String = "",
)

@Serializable
data class OmdbResponse(
    @SerialName("Response") val response: String = "False",
    @SerialName("Error") val error: String = "",
    @SerialName("imdbRating") val imdbRating: String = "N/A",
    @SerialName("imdbVotes") val imdbVotes: String = "N/A",
    @SerialName("Metascore") val metascore: String = "N/A",
    @SerialName("Awards") val awards: String = "N/A",
    @SerialName("Ratings") val ratings: List<OmdbRating> = emptyList(),
)

/** Notas de fora do TMDB, já convertidas em números. */
data class ExternalRatings(
    val imdb: Double?,
    val imdbVotes: Int?,
    val metascore: Int?,
    val rottenTomatoes: Int?,
    val awards: String?,
)

sealed interface OmdbResult {
    data class Found(val ratings: ExternalRatings) : OmdbResult
    data object NotFound : OmdbResult
    /** Chave inválida ou limite diário (1.000 consultas no plano grátis) atingido. */
    data class Blocked(val reason: String) : OmdbResult
    data object NetworkError : OmdbResult
}

class OmdbClient(private val client: OkHttpClient, private val json: Json) {

    /** Valida a chave buscando "Um Sonho de Liberdade". */
    suspend fun validate(apiKey: String): Boolean = fetch("tt0111161", apiKey) is OmdbResult.Found

    suspend fun fetch(imdbId: String, apiKey: String): OmdbResult = withContext(Dispatchers.IO) {
        val url = "https://www.omdbapi.com/".toHttpUrl().newBuilder()
            .addQueryParameter("i", imdbId)
            .addQueryParameter("apikey", apiKey.trim())
            .build()
        val request = Request.Builder().url(url).build()
        val maxRetries = 2
        for (attempt in 0..maxRetries) {
            var retryWaitMs: Long? = null
            try {
                client.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val parsed = runCatching { json.decodeFromString(OmdbResponse.serializer(), body) }.getOrNull()
                    when {
                        resp.code == 401 -> {
                            val err = parsed?.error.orEmpty()
                            val msg = when {
                                err.contains("limit", ignoreCase = true) -> str(R.string.omdb_daily_limit_reached)
                                err.isNotBlank() -> err
                                else -> str(R.string.invalid_omdb_key)
                            }
                            return@withContext OmdbResult.Blocked(msg)
                        }
                        resp.code == 429 || resp.code in 500..599 -> {
                            if (attempt < maxRetries) {
                                retryWaitMs = resp.header("Retry-After")?.toLongOrNull()?.times(1000L)
                                    ?.coerceIn(500L, 5_000L) ?: (800L * (attempt + 1))
                            } else {
                                return@withContext OmdbResult.NetworkError
                            }
                        }
                        !resp.isSuccessful -> return@withContext OmdbResult.NetworkError
                        parsed == null -> {
                            if (attempt < maxRetries) {
                                retryWaitMs = 800L * (attempt + 1)
                            } else {
                                return@withContext OmdbResult.NetworkError
                            }
                        }
                        parsed.response != "True" && parsed.error.contains("limit", ignoreCase = true) ->
                            return@withContext OmdbResult.Blocked(str(R.string.omdb_daily_limit_reached))
                        parsed.response != "True" && parsed.error.contains("key", ignoreCase = true) ->
                            return@withContext OmdbResult.Blocked(str(R.string.invalid_omdb_key))
                        parsed.response != "True" -> return@withContext OmdbResult.NotFound
                        else -> return@withContext OmdbResult.Found(
                            ExternalRatings(
                                imdb = parsed.imdbRating.na()?.replace(',', '.')?.toDoubleOrNull(),
                                imdbVotes = parsed.imdbVotes.na()?.filter { it.isDigit() }?.toIntOrNull(),
                                metascore = parsed.metascore.na()?.toIntOrNull(),
                                rottenTomatoes = parsed.ratings.firstOrNull { it.source == "Rotten Tomatoes" }
                                    ?.value?.filter { it.isDigit() }?.toIntOrNull(),
                                awards = parsed.awards.na(),
                            ),
                        )
                    }
                }
            } catch (_: java.io.IOException) {
                if (attempt < maxRetries) {
                    retryWaitMs = 800L * (attempt + 1)
                } else {
                    return@withContext OmdbResult.NetworkError
                }
            }
            retryWaitMs?.let { delay(it) }
        }
        OmdbResult.NetworkError
    }

    private fun String.na(): String? = takeIf { it.isNotBlank() && it != "N/A" }
}
