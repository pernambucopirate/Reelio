// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {

    // ---- Filmes ----
    @Query("SELECT * FROM movies WHERE id = :id")
    suspend fun getMovie(id: Int): MovieEntity?

    @Query("SELECT * FROM movies WHERE id = :id")
    fun observeMovie(id: Int): Flow<MovieEntity?>

    @Query("SELECT * FROM movies")
    fun observeAll(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies")
    suspend fun getAll(): List<MovieEntity>

    @Upsert
    suspend fun upsert(movie: MovieEntity)

    @Query("UPDATE movies SET inWatchlist = :inWatchlist, watchlistAddedAt = :addedAt WHERE id = :id")
    suspend fun setWatchlist(id: Int, inWatchlist: Boolean, addedAt: Long?)

    @Query("UPDATE movies SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Int, favorite: Boolean)

    @Query("UPDATE movies SET userRating = :rating, ratedAt = :ratedAt WHERE id = :id")
    suspend fun setRating(id: Int, rating: Int?, ratedAt: Long?)

    @Query("UPDATE movies SET notes = :notes WHERE id = :id")
    suspend fun setNotes(id: Int, notes: String?)

    // ---- Exibições ----
    @Insert
    suspend fun insertWatch(watch: WatchEntity): Long

    @Insert
    suspend fun insertWatches(watches: List<WatchEntity>)

    @Query("DELETE FROM watches WHERE id = :watchId")
    suspend fun deleteWatch(watchId: Long)

    @Query("DELETE FROM watches WHERE movieId = :movieId")
    suspend fun deleteWatchesFor(movieId: Int)

    @Query("SELECT * FROM watches ORDER BY watchedAt DESC")
    fun observeWatches(): Flow<List<WatchEntity>>

    @Query("SELECT * FROM watches WHERE movieId = :movieId ORDER BY watchedAt DESC")
    fun observeWatchesFor(movieId: Int): Flow<List<WatchEntity>>

    @Query("SELECT * FROM watches")
    suspend fun getAllWatches(): List<WatchEntity>

    // ---- Listas ----
    @Insert
    suspend fun insertList(list: UserListEntity): Long

    @Query("UPDATE user_lists SET name = :name, description = :description WHERE id = :id")
    suspend fun updateList(id: Long, name: String, description: String)

    @Query("DELETE FROM user_lists WHERE id = :id")
    suspend fun deleteList(id: Long)

    @Query("DELETE FROM list_items WHERE listId = :listId")
    suspend fun deleteListItems(listId: Long)

    @Query("SELECT * FROM user_lists ORDER BY name COLLATE NOCASE")
    fun observeLists(): Flow<List<UserListEntity>>

    @Query("SELECT * FROM user_lists WHERE id = :id")
    fun observeList(id: Long): Flow<UserListEntity?>

    @Query("SELECT * FROM list_items")
    fun observeListItems(): Flow<List<ListItemEntity>>

    @Upsert
    suspend fun upsertListItem(item: ListItemEntity)

    @Query("DELETE FROM list_items WHERE listId = :listId AND movieId = :movieId")
    suspend fun removeListItem(listId: Long, movieId: Int)

    @Query("SELECT * FROM user_lists")
    suspend fun getAllLists(): List<UserListEntity>

    @Query("SELECT * FROM list_items")
    suspend fun getAllListItems(): List<ListItemEntity>

    // ---- Notas externas (IMDb / Metacritic) ----
    @Upsert
    suspend fun upsertRating(rating: ExternalRatingEntity)

    @Upsert
    suspend fun upsertRatings(ratings: List<ExternalRatingEntity>)

    @Query("SELECT * FROM external_ratings WHERE movieId = :movieId")
    suspend fun getRating(movieId: Int): ExternalRatingEntity?

    @Query("SELECT * FROM external_ratings WHERE movieId = :movieId")
    fun observeRating(movieId: Int): Flow<ExternalRatingEntity?>

    @Query("SELECT * FROM external_ratings")
    fun observeRatings(): Flow<List<ExternalRatingEntity>>

    @Query("SELECT * FROM external_ratings")
    suspend fun getAllRatings(): List<ExternalRatingEntity>
}
