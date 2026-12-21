// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
data class NamedRef(val id: Int = 0, val name: String = "")

@Serializable
data class NamedCode(val code: String = "", val name: String = "")

@Serializable
data class PersonRef(
    val id: Int = 0,
    val name: String = "",
    val profilePath: String? = null,
    /** Personagem (elenco) ou função (equipe). */
    val role: String = "",
)

/**
 * Metadados do filme em cache + estado do usuário (lista, favorito, nota, anotação).
 * As exibições ficam em [WatchEntity] para permitir reassistidos com datas diferentes.
 */
@Serializable
@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey val id: Int,
    val title: String = "",
    val originalTitle: String = "",
    val overview: String = "",
    val tagline: String = "",
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val releaseDate: String? = null,
    val localReleaseDate: String? = null,
    val runtime: Int = 0,
    val status: String = "",
    val voteAverage: Double = 0.0,
    val voteCount: Int = 0,
    val popularity: Double = 0.0,
    val originalLanguage: String = "",
    val budget: Long = 0,
    val revenue: Long = 0,
    val imdbId: String? = null,
    val certification: String? = null,
    val genres: List<NamedRef> = emptyList(),
    val countries: List<NamedCode> = emptyList(),
    val companies: List<NamedRef> = emptyList(),
    val cast: List<PersonRef> = emptyList(),
    val directors: List<PersonRef> = emptyList(),
    val writers: List<PersonRef> = emptyList(),
    @ColumnInfo(defaultValue = "[]") val producers: List<PersonRef> = emptyList(),
    val collectionId: Int? = null,
    val collectionName: String? = null,
    val detailsFetched: Boolean = false,
    val updatedAt: Long = 0,
    // Estado do usuário
    val inWatchlist: Boolean = false,
    val watchlistAddedAt: Long? = null,
    val favorite: Boolean = false,
    val userRating: Int? = null,
    val ratedAt: Long? = null,
    val notes: String? = null,
)

@Serializable
@Entity(tableName = "watches", indices = [Index("movieId")])
data class WatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val movieId: Int,
    /** Epoch em ms. Quando [dateUnknown] é true vale 0 e a exibição não entra nos gráficos por data. */
    val watchedAt: Long,
    @ColumnInfo(defaultValue = "0") val dateUnknown: Boolean = false,
)

@Serializable
@Entity(tableName = "user_lists")
data class UserListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = 0,
)

@Serializable
@Entity(tableName = "list_items", primaryKeys = ["listId", "movieId"], indices = [Index("movieId")])
data class ListItemEntity(
    val listId: Long,
    val movieId: Int,
    val addedAt: Long = 0,
)

/** Cache das notas do IMDb / Metacritic / Rotten Tomatoes (via OMDb), para qualquer filme já consultado. */
@Serializable
@Entity(tableName = "external_ratings")
data class ExternalRatingEntity(
    @PrimaryKey val movieId: Int,
    val imdbRating: Double? = null,
    val imdbVotes: Int? = null,
    val metascore: Int? = null,
    val rottenTomatoes: Int? = null,
    val awards: String? = null,
    val fetchedAt: Long = 0,
)
