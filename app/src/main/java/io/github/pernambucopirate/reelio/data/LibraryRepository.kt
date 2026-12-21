// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data

import androidx.room.withTransaction
import io.github.pernambucopirate.reelio.data.local.AppDatabase
import io.github.pernambucopirate.reelio.data.local.ExternalRatingEntity
import io.github.pernambucopirate.reelio.data.local.ListItemEntity
import io.github.pernambucopirate.reelio.data.local.MovieDao
import io.github.pernambucopirate.reelio.data.local.MovieEntity
import io.github.pernambucopirate.reelio.data.local.UserListEntity
import io.github.pernambucopirate.reelio.data.local.WatchEntity
import io.github.pernambucopirate.reelio.data.remote.MovieDetailsDto
import io.github.pernambucopirate.reelio.di.RuntimeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext

data class MovieStatus(
    val watchCount: Int,
    val inWatchlist: Boolean,
    val favorite: Boolean,
    val rating: Int?,
    val imdb: Double? = null,
    val metascore: Int? = null,
) {
    val watched: Boolean get() = watchCount > 0
}

data class LibraryMovie(
    val movie: MovieEntity,
    val watchCount: Int,
    val firstWatchedAt: Long?,
    val lastWatchedAt: Long?,
    val external: ExternalRatingEntity? = null,
) {
    val watched: Boolean get() = watchCount > 0
    val imdb: Double? get() = external?.imdbRating
    val metascore: Int? get() = external?.metascore
    fun status() = MovieStatus(watchCount, movie.inWatchlist, movie.favorite, movie.userRating, imdb, metascore)
}

data class ListSummary(val list: UserListEntity, val movieIds: List<Int>)

/** Tudo que é do usuário: assistidos, lista, favoritos, notas, listas personalizadas. */
class LibraryRepository(
    private val db: AppDatabase,
    private val dao: MovieDao,
    private val remote: MovieRepository,
    private val config: RuntimeConfig,
    scope: CoroutineScope,
) {
    val movies: Flow<List<MovieEntity>> = dao.observeAll()
    val watches: Flow<List<WatchEntity>> = dao.observeWatches()
    val externalRatings: Flow<Map<Int, ExternalRatingEntity>> =
        dao.observeRatings().map { list -> list.associateBy { it.movieId } }
            .shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    val library: Flow<List<LibraryMovie>> = combine(movies, watches, externalRatings) { all, ws, ext ->
        val byMovie = ws.groupBy { it.movieId }
        all.map { m ->
            val w = byMovie[m.id]
            val datedW = w?.filter { !it.dateUnknown }
            LibraryMovie(m, w?.size ?: 0, datedW?.minOfOrNull { it.watchedAt }, datedW?.maxOfOrNull { it.watchedAt }, ext[m.id])
        }
    }.flowOn(Dispatchers.Default).shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** Estado de cada filme para os selos dos pôsteres, incluindo a nota do IMDb já conhecida. */
    val statusMap: Flow<Map<Int, MovieStatus>> = combine(library, externalRatings) { list, ext ->
        val map = HashMap<Int, MovieStatus>()
        ext.values.forEach { r ->
            if (r.imdbRating != null || r.metascore != null) {
                map[r.movieId] = MovieStatus(0, false, false, null, r.imdbRating, r.metascore)
            }
        }
        list.filter { it.watched || it.movie.inWatchlist || it.movie.favorite || it.movie.userRating != null }
            .forEach { map[it.movie.id] = it.status() }
        map as Map<Int, MovieStatus>
    }.flowOn(Dispatchers.Default).shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    val lists: Flow<List<ListSummary>> = combine(dao.observeLists(), dao.observeListItems()) { ls, items ->
        val byList = items.groupBy { it.listId }
        ls.map { l -> ListSummary(l, byList[l.id].orEmpty().sortedByDescending { it.addedAt }.map { it.movieId }) }
    }.shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    fun observeMovie(id: Int): Flow<MovieEntity?> = dao.observeMovie(id)
    fun observeWatches(id: Int): Flow<List<WatchEntity>> = dao.observeWatchesFor(id)
    fun observeList(id: Long): Flow<UserListEntity?> = dao.observeList(id)

    suspend fun getMovie(id: Int): MovieEntity? = dao.getMovie(id)

    suspend fun saveDetails(dto: MovieDetailsDto) {
        db.withTransaction {
            val existing = dao.getMovie(dto.id)
            dao.upsert(dto.toEntity(config.region).withUserStateFrom(existing))
        }
    }

    /** Garante que o filme está salvo com detalhes completos (busca no TMDB se preciso). */
    suspend fun ensureStored(id: Int, forceRefresh: Boolean = false): MovieEntity? {
        val existing = dao.getMovie(id)
        if (existing != null && existing.detailsFetched && !forceRefresh) return existing
        saveDetails(remote.details(id))
        return dao.getMovie(id)
    }

    /** Registra [count] exibições. Com [dateUnknown] = true elas ficam "sem data". */
    suspend fun addWatch(id: Int, at: Long, count: Int = 1, dateUnknown: Boolean = false) {
        ensureStored(id)
        db.withTransaction {
            val n = count.coerceIn(1, 100)
            dao.insertWatches(List(n) { WatchEntity(movieId = id, watchedAt = if (dateUnknown) 0L else at, dateUnknown = dateUnknown) })
            // Igual ao Showly: assistiu, sai da lista "Para assistir".
            if (dao.getMovie(id)?.inWatchlist == true) dao.setWatchlist(id, false, null)
        }
    }

    suspend fun removeWatch(watchId: Long) = dao.deleteWatch(watchId)

    suspend fun clearWatches(movieId: Int) = dao.deleteWatchesFor(movieId)

    suspend fun setWatchlist(id: Int, value: Boolean) {
        if (value) ensureStored(id)
        dao.setWatchlist(id, value, if (value) System.currentTimeMillis() else null)
    }

    suspend fun setFavorite(id: Int, value: Boolean) {
        ensureStored(id)
        dao.setFavorite(id, value)
    }

    suspend fun setRating(id: Int, rating: Int?) {
        ensureStored(id)
        dao.setRating(id, rating?.coerceIn(1, 10), rating?.let { System.currentTimeMillis() })
    }

    suspend fun setNotes(id: Int, notes: String?) {
        ensureStored(id)
        dao.setNotes(id, notes?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun createList(name: String, description: String): Long =
        dao.insertList(UserListEntity(name = name.trim(), description = description.trim(), createdAt = System.currentTimeMillis()))

    suspend fun updateList(id: Long, name: String, description: String) =
        dao.updateList(id, name.trim(), description.trim())

    suspend fun deleteList(id: Long) {
        db.withTransaction {
            dao.deleteListItems(id)
            dao.deleteList(id)
        }
    }

    suspend fun setInList(listId: Long, movieId: Int, inList: Boolean) {
        if (inList) {
            ensureStored(movieId)
            dao.upsertListItem(ListItemEntity(listId, movieId, System.currentTimeMillis()))
        } else {
            dao.removeListItem(listId, movieId)
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) { db.clearAllTables() }
}
