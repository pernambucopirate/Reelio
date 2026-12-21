// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data

import io.github.pernambucopirate.reelio.i18n.L

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import io.github.pernambucopirate.reelio.data.local.MovieEntity
import io.github.pernambucopirate.reelio.data.local.NamedCode
import io.github.pernambucopirate.reelio.data.local.NamedRef
import io.github.pernambucopirate.reelio.data.local.PersonRef
import io.github.pernambucopirate.reelio.data.remote.CrewDto
import io.github.pernambucopirate.reelio.data.remote.MovieDetailsDto
import io.github.pernambucopirate.reelio.data.remote.MovieSummaryDto
import io.github.pernambucopirate.reelio.data.remote.PersonDetailsDto
import io.github.pernambucopirate.reelio.data.remote.PersonSearchDto
import io.github.pernambucopirate.reelio.data.remote.ProviderDto
import io.github.pernambucopirate.reelio.data.remote.VideoDto
import io.github.pernambucopirate.reelio.util.Fmt
import java.time.LocalDate

/** Representação leve de um filme para pôsteres e listas. */
data class MovieCard(
    val id: Int,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String?,
    val voteAverage: Double,
    val overview: String = "",
    val genreIds: List<Int> = emptyList(),
) {
    val year: String? get() = Fmt.year(releaseDate)
}

fun MovieSummaryDto.toCard() = MovieCard(
    id = id,
    title = title.ifBlank { originalTitle },
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate?.takeIf { it.isNotBlank() },
    voteAverage = voteAverage,
    overview = overview,
    genreIds = genreIds,
)

fun MovieEntity.toCard() = MovieCard(
    id = id,
    title = title.ifBlank { originalTitle },
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    overview = overview,
    genreIds = genres.map { it.id },
)

/** Data de estreia na região configurada (se houver), senão a data mundial. */
fun MovieEntity.effectiveReleaseDate(): LocalDate? = Fmt.parseDate(localReleaseDate) ?: Fmt.parseDate(releaseDate)

fun MovieEntity.withUserStateFrom(old: MovieEntity?): MovieEntity =
    if (old == null) this else copy(
        inWatchlist = old.inWatchlist,
        watchlistAddedAt = old.watchlistAddedAt,
        favorite = old.favorite,
        userRating = old.userRating,
        ratedAt = old.ratedAt,
        notes = old.notes,
    )

data class RegionalRelease(val date: String?, val certification: String?)

fun MovieDetailsDto.regionalRelease(region: String): RegionalRelease {
    val country = releaseDates?.results?.firstOrNull { it.country == region } ?: return RegionalRelease(null, null)
    val sorted = country.releaseDates.filter { it.releaseDate.length >= 10 }.sortedBy { it.releaseDate }
    val chosen = sorted.firstOrNull { it.type == 3 }
        ?: sorted.firstOrNull { it.type == 2 }
        ?: sorted.firstOrNull { it.type == 4 }
        ?: sorted.firstOrNull()
    val cert = country.releaseDates.map { it.certification.trim() }.firstOrNull { it.isNotBlank() }
    return RegionalRelease(chosen?.releaseDate?.substring(0, 10), cert)
}

fun MovieDetailsDto.toEntity(region: String, now: Long = System.currentTimeMillis()): MovieEntity {
    val regional = regionalRelease(region)
    val crew = credits?.crew.orEmpty()
    return MovieEntity(
        id = id,
        title = title.ifBlank { originalTitle },
        originalTitle = originalTitle,
        overview = overview,
        tagline = tagline,
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = releaseDate?.takeIf { it.isNotBlank() },
        localReleaseDate = regional.date,
        runtime = runtime,
        status = status,
        voteAverage = voteAverage,
        voteCount = voteCount,
        popularity = popularity,
        originalLanguage = originalLanguage,
        budget = budget,
        revenue = revenue,
        imdbId = imdbId?.takeIf { it.isNotBlank() } ?: externalIds?.imdbId?.takeIf { it.isNotBlank() },
        certification = regional.certification,
        genres = genres.map { NamedRef(it.id, it.name) },
        countries = productionCountries.map { NamedCode(it.code, it.name) },
        companies = productionCompanies.take(12).map { NamedRef(it.id, it.name) },
        cast = credits?.cast.orEmpty().sortedBy { it.order }.distinctBy { it.id }.take(25)
            .map { PersonRef(it.id, it.name, it.profilePath, it.character) },
        directors = crew.filter { it.job == "Director" }.distinctBy { it.id }
            .map { PersonRef(it.id, it.name, it.profilePath, it.job) },
        writers = crew.filter { it.department == "Writing" }.distinctBy { it.id }.take(8)
            .map { PersonRef(it.id, it.name, it.profilePath, it.job) },
        producers = crew.filter { it.job == "Producer" }.distinctBy { it.id }.take(12)
            .map { PersonRef(it.id, it.name, it.profilePath, it.job) },
        collectionId = collection?.id,
        collectionName = collection?.name,
        detailsFetched = credits != null,
        updatedAt = now,
    )
}

// ---------- Detalhes para a tela ----------

data class VideoUi(val key: String, val name: String, val type: String)
data class ProviderUi(val id: Int, val name: String, val logoPath: String?)

data class ProvidersUi(
    val link: String?,
    val streaming: List<ProviderUi>,
    val rent: List<ProviderUi>,
    val buy: List<ProviderUi>,
    val free: List<ProviderUi>,
) {
    val hasAny: Boolean get() = streaming.isNotEmpty() || rent.isNotEmpty() || buy.isNotEmpty() || free.isNotEmpty()
}

data class CrewGroup(val label: String, val people: List<PersonRef>)

data class MovieDetailsUi(
    val id: Int,
    val title: String,
    val originalTitle: String,
    val tagline: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: LocalDate?,
    val localReleaseDate: LocalDate?,
    val runtime: Int,
    val status: String,
    val voteAverage: Double,
    val voteCount: Int,
    val budget: Long,
    val revenue: Long,
    val homepage: String?,
    val imdbId: String?,
    val originalLanguage: String,
    val spokenLanguages: List<String>,
    val certification: String?,
    val genres: List<NamedRef>,
    val countries: List<NamedCode>,
    val companies: List<NamedRef>,
    val collection: NamedRef?,
    val collectionBackdrop: String?,
    val cast: List<PersonRef>,
    val crew: List<CrewGroup>,
    val videos: List<VideoUi>,
    val providers: ProvidersUi?,
    val recommendations: List<MovieCard>,
    val similar: List<MovieCard>,
    val keywords: List<NamedRef>,
    val offline: Boolean = false,
)

fun MovieDetailsDto.toUi(region: String): MovieDetailsUi {
    val regional = regionalRelease(region)
    val crewList = credits?.crew.orEmpty()

    fun group(label: String, predicate: (CrewDto) -> Boolean): CrewGroup =
        CrewGroup(label, crewList.filter(predicate).distinctBy { it.id }.map { PersonRef(it.id, it.name, it.profilePath, it.job) })

    val crewGroups = listOf(
        group(str(R.string.directing)) { it.job == "Director" },
        group(str(R.string.writing)) { it.department == "Writing" },
        group(str(R.string.production)) { it.job == "Producer" },
        group(str(R.string.music)) { it.job == "Original Music Composer" || it.job == "Music" },
        group(str(R.string.cinematography)) { it.job == "Director of Photography" },
        group(str(R.string.editing)) { it.job == "Editor" },
    ).filter { it.people.isNotEmpty() }

    val vids = videos?.results.orEmpty()
        .filter { it.site == "YouTube" && it.key.isNotBlank() }
        .distinctBy { it.key }
        .sortedWith(
            compareBy<VideoDto> { if (it.type == "Trailer") 0 else if (it.type == "Teaser") 1 else 2 }
                .thenByDescending { it.official }
                .thenBy { if (it.language == L.locale.language) 0 else 1 },
        )
        .map { VideoUi(it.key, it.name, it.type) }

    fun List<ProviderDto>.ui(): List<ProviderUi> =
        distinctBy { it.id }.sortedBy { it.priority }.map { ProviderUi(it.id, it.name, it.logoPath) }

    val providersUi = watchProviders?.results?.get(region)?.let { p ->
        ProvidersUi(p.link, p.flatrate.ui(), p.rent.ui(), p.buy.ui(), (p.free + p.ads).ui())
    }

    return MovieDetailsUi(
        id = id,
        title = title.ifBlank { originalTitle },
        originalTitle = originalTitle,
        tagline = tagline,
        overview = overview,
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = Fmt.parseDate(releaseDate),
        localReleaseDate = Fmt.parseDate(regional.date),
        runtime = runtime,
        status = status,
        voteAverage = voteAverage,
        voteCount = voteCount,
        budget = budget,
        revenue = revenue,
        homepage = homepage?.takeIf { it.isNotBlank() },
        imdbId = imdbId?.takeIf { it.isNotBlank() } ?: externalIds?.imdbId?.takeIf { it.isNotBlank() },
        originalLanguage = originalLanguage,
        spokenLanguages = spokenLanguages.map { Fmt.language(it.code) }.distinct(),
        certification = regional.certification,
        genres = genres.map { NamedRef(it.id, it.name) },
        countries = productionCountries.map { NamedCode(it.code, it.name) },
        companies = productionCompanies.map { NamedRef(it.id, it.name) },
        collection = collection?.let { NamedRef(it.id, it.name) },
        collectionBackdrop = collection?.backdropPath ?: collection?.posterPath,
        cast = credits?.cast.orEmpty().sortedBy { it.order }.distinctBy { it.id }
            .map { PersonRef(it.id, it.name, it.profilePath, it.character) },
        crew = crewGroups,
        videos = vids,
        providers = providersUi,
        recommendations = recommendations?.results.orEmpty().map { it.toCard() }.distinctBy { it.id },
        similar = similar?.results.orEmpty().map { it.toCard() }.distinctBy { it.id },
        keywords = keywords?.keywords.orEmpty().map { NamedRef(it.id, it.name) }.distinctBy { it.id },
    )
}

/** Versão reduzida para quando não há internet mas o filme está salvo. */
fun MovieEntity.toDetailsUi(): MovieDetailsUi = MovieDetailsUi(
    id = id,
    title = title,
    originalTitle = originalTitle,
    tagline = tagline,
    overview = overview,
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = Fmt.parseDate(releaseDate),
    localReleaseDate = Fmt.parseDate(localReleaseDate),
    runtime = runtime,
    status = status,
    voteAverage = voteAverage,
    voteCount = voteCount,
    budget = budget,
    revenue = revenue,
    homepage = null,
    imdbId = imdbId,
    originalLanguage = originalLanguage,
    spokenLanguages = emptyList(),
    certification = certification,
    genres = genres,
    countries = countries,
    companies = companies,
    collection = collectionId?.let { NamedRef(it, collectionName.orEmpty()) },
    collectionBackdrop = null,
    cast = cast,
    crew = listOf(CrewGroup(str(R.string.directing), directors), CrewGroup(str(R.string.writing), writers), CrewGroup(str(R.string.production), producers)).filter { it.people.isNotEmpty() },
    videos = emptyList(),
    providers = null,
    recommendations = emptyList(),
    similar = emptyList(),
    keywords = emptyList(),
    offline = true,
)

// ---------- Pessoas ----------

data class PersonCard(
    val id: Int,
    val name: String,
    val profilePath: String?,
    val department: String,
    val knownFor: String,
)

fun PersonSearchDto.toCard() = PersonCard(
    id = id,
    name = name,
    profilePath = profilePath,
    department = knownForDepartment,
    knownFor = knownFor.mapNotNull { it.title ?: it.name }.take(3).joinToString(", "),
)

data class PersonCredit(
    val movie: MovieCard,
    val role: String,
    val voteCount: Int,
    val popularity: Double,
)

data class PersonUi(
    val id: Int,
    val name: String,
    val biography: String,
    val birthday: LocalDate?,
    val deathday: LocalDate?,
    val placeOfBirth: String?,
    val profilePath: String?,
    val department: String,
    val imdbId: String?,
    val acting: List<PersonCredit>,
    val crew: List<PersonCredit>,
    val knownFor: List<MovieCard>,
)

fun PersonDetailsDto.toUi(): PersonUi {
    val acting = movieCredits?.cast.orEmpty().groupBy { it.id }.map { (_, list) ->
        val f = list.first()
        PersonCredit(
            movie = MovieCard(f.id, f.title.ifBlank { f.originalTitle }, f.posterPath, f.backdropPath, f.releaseDate?.takeIf { it.isNotBlank() }, f.voteAverage),
            role = list.map { it.character.trim() }.filter { it.isNotBlank() }.distinct().joinToString(" / "),
            voteCount = f.voteCount,
            popularity = f.popularity,
        )
    }
    val crew = movieCredits?.crew.orEmpty().groupBy { it.id }.map { (_, list) ->
        val f = list.first()
        PersonCredit(
            movie = MovieCard(f.id, f.title.ifBlank { f.originalTitle }, f.posterPath, f.backdropPath, f.releaseDate?.takeIf { it.isNotBlank() }, f.voteAverage),
            role = list.map { jobPt(it.job) }.distinct().joinToString(", "),
            voteCount = f.voteCount,
            popularity = f.popularity,
        )
    }
    val knownFor = (if (knownForDepartment == "Acting") acting else crew + acting)
        .filter { it.movie.posterPath != null }
        .sortedByDescending { it.voteCount }
        .distinctBy { it.movie.id }
        .take(12)
        .map { it.movie }
    return PersonUi(
        id = id,
        name = name,
        biography = biography,
        birthday = Fmt.parseDate(birthday),
        deathday = Fmt.parseDate(deathday),
        placeOfBirth = placeOfBirth?.takeIf { it.isNotBlank() },
        profilePath = profilePath,
        department = departmentPt(knownForDepartment),
        imdbId = imdbId,
        acting = acting,
        crew = crew,
        knownFor = knownFor,
    )
}

fun departmentPt(dep: String): String = when (dep) {
    "Acting" -> str(R.string.acting)
    "Directing" -> str(R.string.directing)
    "Writing" -> str(R.string.writing)
    "Production" -> str(R.string.production)
    "Sound" -> str(R.string.sound)
    "Camera" -> str(R.string.cinematography)
    "Editing" -> str(R.string.editing)
    "Art" -> str(R.string.art_direction)
    "Visual Effects" -> str(R.string.visual_effects)
    "Costume & Make-Up" -> str(R.string.costume_makeup)
    "Lighting" -> str(R.string.lighting)
    "Crew" -> str(R.string.crew)
    "" -> "—"
    else -> dep
}

fun jobPt(job: String): String = when (job) {
    "Director" -> str(R.string.directing)
    "Screenplay" -> str(R.string.writing)
    "Writer" -> str(R.string.writing)
    "Story" -> str(R.string.story)
    "Novel" -> str(R.string.original_novel)
    "Characters" -> str(R.string.characters)
    "Producer" -> str(R.string.production)
    "Executive Producer" -> str(R.string.executive_producer)
    "Original Music Composer" -> str(R.string.original_score)
    "Music" -> str(R.string.music)
    "Director of Photography" -> str(R.string.cinematography)
    "Editor" -> str(R.string.editing)
    "Casting" -> str(R.string.casting)
    "Production Design" -> str(R.string.production_design)
    else -> job
}

fun statusPt(status: String): String = when (status) {
    "Released" -> str(R.string.released)
    "Post Production" -> str(R.string.post_production)
    "In Production" -> str(R.string.production_2)
    "Planned" -> str(R.string.planned)
    "Rumored" -> str(R.string.rumored)
    "Canceled" -> str(R.string.canceled)
    "" -> "—"
    else -> status
}
