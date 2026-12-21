// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data

import io.github.pernambucopirate.reelio.data.local.ExternalRatingEntity
import io.github.pernambucopirate.reelio.data.local.MovieDao
import io.github.pernambucopirate.reelio.data.remote.OmdbClient
import io.github.pernambucopirate.reelio.data.remote.OmdbResult
import io.github.pernambucopirate.reelio.di.RuntimeConfig
import kotlinx.coroutines.flow.Flow

sealed interface RatingSyncStatus {
    data object Skipped : RatingSyncStatus
    data object Cached : RatingSyncStatus
    data object Saved : RatingSyncStatus
    data object NotFound : RatingSyncStatus
    data object NetworkError : RatingSyncStatus
    data class Blocked(val reason: String) : RatingSyncStatus
}

/**
 * Notas do IMDb, Metacritic e Rotten Tomatoes (OMDb), guardadas no banco para não gastar a cota
 * diária do OMDb (1.000 consultas no plano grátis).
 */
class RatingsRepository(
    private val dao: MovieDao,
    private val omdb: OmdbClient,
    private val config: RuntimeConfig,
) {
    val hasKey: Boolean get() = config.omdbKey.isNotBlank()

    fun observe(movieId: Int): Flow<ExternalRatingEntity?> = dao.observeRating(movieId)

    /**
     * Busca no OMDb se não houver cache recente.
     * Retorna o desfecho da sincronização para permitir contagem e parada precisas.
     */
    suspend fun refreshIfNeeded(movieId: Int, imdbId: String?, force: Boolean = false): RatingSyncStatus {
        val key = config.omdbKey
        if (key.isBlank() || imdbId.isNullOrBlank()) return RatingSyncStatus.Skipped
        val cached = dao.getRating(movieId)
        if (!force && cached != null && System.currentTimeMillis() - cached.fetchedAt < MAX_AGE_MS) {
            return RatingSyncStatus.Cached
        }
        return when (val r = omdb.fetch(imdbId, key)) {
            is OmdbResult.Found -> {
                dao.upsertRating(
                    ExternalRatingEntity(
                        movieId = movieId,
                        imdbRating = r.ratings.imdb,
                        imdbVotes = r.ratings.imdbVotes,
                        metascore = r.ratings.metascore,
                        rottenTomatoes = r.ratings.rottenTomatoes,
                        awards = r.ratings.awards,
                        fetchedAt = System.currentTimeMillis(),
                    ),
                )
                RatingSyncStatus.Saved
            }
            is OmdbResult.NotFound -> {
                // Guarda vazio para não consultar de novo toda hora.
                dao.upsertRating(ExternalRatingEntity(movieId = movieId, fetchedAt = System.currentTimeMillis()))
                RatingSyncStatus.NotFound
            }
            is OmdbResult.Blocked -> RatingSyncStatus.Blocked(r.reason)
            is OmdbResult.NetworkError -> RatingSyncStatus.NetworkError
        }
    }

    companion object {
        const val MAX_AGE_MS = 14L * 24 * 60 * 60 * 1000
    }
}
