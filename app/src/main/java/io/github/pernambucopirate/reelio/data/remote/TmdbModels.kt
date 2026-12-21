// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PagedResponse<T>(
    val page: Int = 1,
    val results: List<T> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
    @SerialName("total_results") val totalResults: Int = 0,
)

@Serializable
data class MovieSummaryDto(
    val id: Int = 0,
    val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("original_language") val originalLanguage: String = "",
    val adult: Boolean = false,
)

@Serializable
data class GenreDto(val id: Int = 0, val name: String = "")

@Serializable
data class GenreListDto(val genres: List<GenreDto> = emptyList())

@Serializable
data class CompanyDto(
    val id: Int = 0,
    val name: String = "",
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("origin_country") val originCountry: String = "",
)

@Serializable
data class CountryDto(
    @SerialName("iso_3166_1") val code: String = "",
    val name: String = "",
)

@Serializable
data class SpokenLanguageDto(
    @SerialName("iso_639_1") val code: String = "",
    val name: String = "",
    @SerialName("english_name") val englishName: String = "",
)

@Serializable
data class CollectionRefDto(
    val id: Int = 0,
    val name: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
)

@Serializable
data class CastDto(
    val id: Int = 0,
    val name: String = "",
    val character: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    val order: Int = 999,
)

@Serializable
data class CrewDto(
    val id: Int = 0,
    val name: String = "",
    val job: String = "",
    val department: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
)

@Serializable
data class CreditsDto(
    val cast: List<CastDto> = emptyList(),
    val crew: List<CrewDto> = emptyList(),
)

@Serializable
data class VideoDto(
    val key: String = "",
    val name: String = "",
    val site: String = "",
    val type: String = "",
    val official: Boolean = false,
    @SerialName("iso_639_1") val language: String = "",
    @SerialName("published_at") val publishedAt: String = "",
)

@Serializable
data class VideosDto(val results: List<VideoDto> = emptyList())

@Serializable
data class ReleaseDateDto(
    val certification: String = "",
    @SerialName("release_date") val releaseDate: String = "",
    val type: Int = 0,
    val note: String = "",
)

@Serializable
data class CountryReleaseDatesDto(
    @SerialName("iso_3166_1") val country: String = "",
    @SerialName("release_dates") val releaseDates: List<ReleaseDateDto> = emptyList(),
)

@Serializable
data class ReleaseDatesDto(val results: List<CountryReleaseDatesDto> = emptyList())

@Serializable
data class ProviderDto(
    @SerialName("provider_id") val id: Int = 0,
    @SerialName("provider_name") val name: String = "",
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("display_priority") val priority: Int = 999,
)

@Serializable
data class CountryProvidersDto(
    val link: String? = null,
    val flatrate: List<ProviderDto> = emptyList(),
    val rent: List<ProviderDto> = emptyList(),
    val buy: List<ProviderDto> = emptyList(),
    val free: List<ProviderDto> = emptyList(),
    val ads: List<ProviderDto> = emptyList(),
)

@Serializable
data class WatchProvidersDto(val results: Map<String, CountryProvidersDto> = emptyMap())

@Serializable
data class KeywordDto(val id: Int = 0, val name: String = "")

@Serializable
data class KeywordsDto(val keywords: List<KeywordDto> = emptyList())

@Serializable
data class ExternalIdsDto(
    @SerialName("imdb_id") val imdbId: String? = null,
    @SerialName("wikidata_id") val wikidataId: String? = null,
    @SerialName("instagram_id") val instagramId: String? = null,
    @SerialName("twitter_id") val twitterId: String? = null,
    @SerialName("facebook_id") val facebookId: String? = null,
)

@Serializable
data class MovieDetailsDto(
    val id: Int = 0,
    @SerialName("imdb_id") val imdbId: String? = null,
    val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    val tagline: String = "",
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val runtime: Int = 0,
    val status: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
    val budget: Long = 0,
    val revenue: Long = 0,
    val homepage: String? = null,
    @SerialName("original_language") val originalLanguage: String = "",
    val genres: List<GenreDto> = emptyList(),
    @SerialName("production_companies") val productionCompanies: List<CompanyDto> = emptyList(),
    @SerialName("production_countries") val productionCountries: List<CountryDto> = emptyList(),
    @SerialName("spoken_languages") val spokenLanguages: List<SpokenLanguageDto> = emptyList(),
    @SerialName("belongs_to_collection") val collection: CollectionRefDto? = null,
    val credits: CreditsDto? = null,
    val videos: VideosDto? = null,
    @SerialName("release_dates") val releaseDates: ReleaseDatesDto? = null,
    @SerialName("watch/providers") val watchProviders: WatchProvidersDto? = null,
    val recommendations: PagedResponse<MovieSummaryDto>? = null,
    val similar: PagedResponse<MovieSummaryDto>? = null,
    val keywords: KeywordsDto? = null,
    @SerialName("external_ids") val externalIds: ExternalIdsDto? = null,
)

@Serializable
data class PersonCastCreditDto(
    val id: Int = 0,
    val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    val character: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
)

@Serializable
data class PersonCrewCreditDto(
    val id: Int = 0,
    val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    val job: String = "",
    val department: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
)

@Serializable
data class PersonMovieCreditsDto(
    val cast: List<PersonCastCreditDto> = emptyList(),
    val crew: List<PersonCrewCreditDto> = emptyList(),
)

@Serializable
data class PersonDetailsDto(
    val id: Int = 0,
    val name: String = "",
    val biography: String = "",
    val birthday: String? = null,
    val deathday: String? = null,
    @SerialName("place_of_birth") val placeOfBirth: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("known_for_department") val knownForDepartment: String = "",
    @SerialName("imdb_id") val imdbId: String? = null,
    val homepage: String? = null,
    @SerialName("also_known_as") val alsoKnownAs: List<String> = emptyList(),
    val gender: Int = 0,
    val popularity: Double = 0.0,
    @SerialName("movie_credits") val movieCredits: PersonMovieCreditsDto? = null,
)

@Serializable
data class KnownForDto(
    val id: Int = 0,
    val title: String? = null,
    val name: String? = null,
    @SerialName("media_type") val mediaType: String? = null,
)

@Serializable
data class PersonSearchDto(
    val id: Int = 0,
    val name: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("known_for_department") val knownForDepartment: String = "",
    val popularity: Double = 0.0,
    @SerialName("known_for") val knownFor: List<KnownForDto> = emptyList(),
)

@Serializable
data class CollectionDto(
    val id: Int = 0,
    val name: String = "",
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    val parts: List<MovieSummaryDto> = emptyList(),
)
