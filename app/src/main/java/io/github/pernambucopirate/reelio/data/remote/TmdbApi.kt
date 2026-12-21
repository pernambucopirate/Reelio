// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/**
 * API v3 do TMDB. A chave e o idioma padrão são adicionados por [TmdbAuthInterceptor].
 */
interface TmdbApi {

    @GET("trending/movie/{window}")
    suspend fun trending(
        @Path("window") window: String,
        @Query("page") page: Int = 1,
    ): PagedResponse<MovieSummaryDto>

    @GET("movie/popular")
    suspend fun popular(
        @Query("page") page: Int = 1,
        @Query("region") region: String? = null,
    ): PagedResponse<MovieSummaryDto>

    @GET("movie/top_rated")
    suspend fun topRated(
        @Query("page") page: Int = 1,
        @Query("region") region: String? = null,
    ): PagedResponse<MovieSummaryDto>

    @GET("movie/now_playing")
    suspend fun nowPlaying(
        @Query("page") page: Int = 1,
        @Query("region") region: String? = null,
    ): PagedResponse<MovieSummaryDto>

    @GET("movie/upcoming")
    suspend fun upcoming(
        @Query("page") page: Int = 1,
        @Query("region") region: String? = null,
    ): PagedResponse<MovieSummaryDto>

    @GET("discover/movie")
    suspend fun discover(@QueryMap params: Map<String, String>): PagedResponse<MovieSummaryDto>

    @GET("movie/{id}/recommendations")
    suspend fun recommendations(
        @Path("id") id: Int,
        @Query("page") page: Int = 1,
    ): PagedResponse<MovieSummaryDto>

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("primary_release_year") year: Int? = null,
        @Query("include_adult") includeAdult: Boolean = false,
    ): PagedResponse<MovieSummaryDto>

    @GET("search/person")
    suspend fun searchPeople(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false,
    ): PagedResponse<PersonSearchDto>

    @GET("movie/{id}")
    suspend fun movieDetails(
        @Path("id") id: Int,
        @Query("append_to_response") append: String? = null,
        @Query("language") language: String? = null,
        @Query("include_video_language") videoLanguages: String? = null,
    ): MovieDetailsDto

    @GET("person/{id}")
    suspend fun person(
        @Path("id") id: Int,
        @Query("append_to_response") append: String? = null,
        @Query("language") language: String? = null,
    ): PersonDetailsDto

    @GET("collection/{id}")
    suspend fun collection(
        @Path("id") id: Int,
        @Query("language") language: String? = null,
    ): CollectionDto

    @GET("genre/movie/list")
    suspend fun genres(@Query("language") language: String? = null): GenreListDto
}
