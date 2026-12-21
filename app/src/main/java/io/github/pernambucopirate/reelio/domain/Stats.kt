// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.domain

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import io.github.pernambucopirate.reelio.data.effectiveReleaseDate
import io.github.pernambucopirate.reelio.data.local.ExternalRatingEntity
import io.github.pernambucopirate.reelio.data.local.MovieEntity
import io.github.pernambucopirate.reelio.data.local.PersonRef
import io.github.pernambucopirate.reelio.data.local.WatchEntity
import io.github.pernambucopirate.reelio.util.Fmt
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

sealed interface StatsPeriod {
    val label: String

    data object All : StatsPeriod {
        override val label: String get() = str(R.string.all_time)
    }

    data object Last12Months : StatsPeriod {
        override val label: String get() = str(R.string.last_12_months)
    }

    data class Year(val year: Int) : StatsPeriod {
        override val label: String get() = year.toString()
    }
}

/** Uma barra/linha de ranking. [minutes] permite alternar entre contagem e horas. */
data class CountEntry(
    val label: String,
    val count: Int,
    val minutes: Long = 0,
    val id: Int? = null,
    val imagePath: String? = null,
)

data class RecordEntry(val title: String, val movie: MovieEntity, val detail: String)

/** Sua nota comparada à do IMDb (ou do TMDB quando não há IMDb). */
data class Divergence(val movie: MovieEntity, val userRating: Int, val reference: Double, val source: String, val diff: Double)

data class StatsResult(
    val totalWatches: Int,
    val uniqueMovies: Int,
    val rewatches: Int,
    val totalMinutes: Long,
    val avgRuntime: Int,
    val avgUserRating: Double?,
    val ratedCount: Int,
    val avgTmdbRating: Double?,
    val avgImdbRating: Double?,
    val avgMetascore: Double?,
    val imdbCoverage: Int,
    val firstWatch: LocalDate?,
    val lastWatch: LocalDate?,
    val avgPerMonth: Double,
    val byYear: List<CountEntry>,
    val byMonth: List<CountEntry>,
    val byMonthTitle: String,
    val byWeekday: List<CountEntry>,
    val byDecade: List<CountEntry>,
    val genres: List<CountEntry>,
    val ratings: List<CountEntry>,
    val actors: List<CountEntry>,
    val directors: List<CountEntry>,
    val writers: List<CountEntry>,
    val producers: List<CountEntry>,
    val countries: List<CountEntry>,
    val languages: List<CountEntry>,
    val companies: List<CountEntry>,
    val collections: List<CountEntry>,
    val records: List<RecordEntry>,
    val lovedMore: List<Divergence>,
    val lovedLess: List<Divergence>,
    val topRated: List<MovieEntity>,
    val longestStreak: Int,
    val currentStreak: Int,
    val busiestDay: Pair<LocalDate, Int>?,
    val busiestMonth: Pair<YearMonth, Int>?,
    val dayCounts: Map<LocalDate, Int>,
    val heatmapEnd: LocalDate,
    val totalBudget: Long,
    val totalRevenue: Long,
    val distinctCountries: Int,
    val distinctLanguages: Int,
    val distinctActors: Int,
    val watchlistCount: Int,
    val watchlistMinutes: Long,
    val watchlistUpcoming: Int,
    val watchlistAvgTmdb: Double?,
    val favoritesCount: Int,
)

object StatsCalculator {

    private data class DatedWatch(val watch: WatchEntity, val movie: MovieEntity, val date: LocalDate)

    fun compute(
        movies: List<MovieEntity>,
        allWatches: List<WatchEntity>,
        period: StatsPeriod,
        externalRatings: Map<Int, ExternalRatingEntity> = emptyMap(),
        genreNames: Map<Int, String> = emptyMap(),
        collectionNames: Map<Int, String> = emptyMap(),
        today: LocalDate = LocalDate.now(),
    ): StatsResult {
        val byId = movies.associateBy { it.id }
        // Exibições "sem data" contam nos totais de "Tudo", mas ficam fora dos gráficos por data.
        val undatedMovies = allWatches.filter { it.dateUnknown }.mapNotNull { byId[it.movieId] }
        val dated = allWatches.filter { !it.dateUnknown }.mapNotNull { w ->
            byId[w.movieId]?.let { m -> DatedWatch(w, m, Fmt.toLocalDate(w.watchedAt)) }
        }
        val filtered = when (period) {
            StatsPeriod.All -> dated
            StatsPeriod.Last12Months -> {
                val from = today.minusMonths(12)
                dated.filter { it.date.isAfter(from) }
            }
            is StatsPeriod.Year -> dated.filter { it.date.year == period.year }
        }

        val countedMovies = filtered.map { it.movie } + (if (period == StatsPeriod.All) undatedMovies else emptyList())
        val unique = countedMovies.distinctBy { it.id }
        val totalMinutes = countedMovies.sumOf { it.runtime.toLong() }
        val withRuntime = unique.filter { it.runtime > 0 }
        val rated = unique.filter { it.userRating != null }
        val withTmdb = unique.filter { it.voteCount > 0 }
        val imdbValues = unique.mapNotNull { externalRatings[it.id]?.imdbRating }
        val metaValues = unique.mapNotNull { externalRatings[it.id]?.metascore }

        val dates = filtered.map { it.date }
        val firstWatch = dates.minOrNull()
        val lastWatch = dates.maxOrNull()
        val monthsSpan = if (firstWatch != null && lastWatch != null) {
            ChronoUnit.MONTHS.between(YearMonth.from(firstWatch), YearMonth.from(lastWatch)) + 1
        } else 1L

        // --- Tempo ---
        val byYear = if (period == StatsPeriod.All && firstWatch != null && lastWatch != null) {
            val groups = filtered.groupBy { it.date.year }
            (firstWatch.year..lastWatch.year).map { y ->
                val g = groups[y].orEmpty()
                CountEntry(y.toString(), g.size, g.sumOf { it.movie.runtime.toLong() })
            }
        } else emptyList()

        val months: List<YearMonth> = when (period) {
            is StatsPeriod.Year -> (1..12).map { YearMonth.of(period.year, it) }
            else -> (11 downTo 0).map { YearMonth.from(today).minusMonths(it.toLong()) }
        }
        val monthGroups = filtered.groupBy { YearMonth.from(it.date) }
        val byMonth = months.map { ym ->
            val g = monthGroups[ym].orEmpty()
            CountEntry(Fmt.monthShort(ym.monthValue), g.size, g.sumOf { it.movie.runtime.toLong() })
        }
        val byMonthTitle = if (period is StatsPeriod.Year) str(R.string.by_month, period.year) else str(R.string.last_12_months)

        val weekdayGroups = filtered.groupBy { it.date.dayOfWeek }
        val byWeekday = DayOfWeek.values().map { dow ->
            val g = weekdayGroups[dow].orEmpty()
            CountEntry(Fmt.weekdayShort(LocalDate.of(2024, 1, 1).plusDays((dow.value - 1).toLong())), g.size, g.sumOf { it.movie.runtime.toLong() })
        }

        val byDecade = unique.mapNotNull { m -> Fmt.year(m.releaseDate)?.toIntOrNull()?.let { (it / 10) * 10 to m } }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
            .map { (decade, list) -> CountEntry(str(R.string.fmt_decade, decade.toString()), list.size, list.sumOf { it.runtime.toLong() }) }

        // --- Gêneros e notas ---
        val genres = unique.flatMap { m -> m.genres.distinctBy { it.id }.map { it to m } }
            .groupBy({ it.first.id }, { it })
            .map { (id, pairs) ->
                CountEntry(genreNames[id] ?: pairs.first().first.name, pairs.size, pairs.sumOf { it.second.runtime.toLong() }, id = id)
            }
            .sortedWith(compareByDescending<CountEntry> { it.count }.thenBy { it.label })

        val ratings = (1..10).map { r -> CountEntry(r.toString(), unique.count { it.userRating == r }) }

        // --- Pessoas ---
        fun topPeople(selector: (MovieEntity) -> List<PersonRef>, limit: Int): List<CountEntry> =
            unique.flatMap { m -> selector(m).distinctBy { it.id }.map { it to m } }
                .groupBy({ it.first.id }, { it })
                .map { (id, pairs) ->
                    val p = pairs.first().first
                    CountEntry(p.name, pairs.size, pairs.sumOf { it.second.runtime.toLong() }, id = id, imagePath = p.profilePath)
                }
                .filter { it.count > 0 }
                .sortedWith(compareByDescending<CountEntry> { it.count }.thenBy { it.label })
                .take(limit)

        val actors = topPeople({ it.cast }, 20)
        val directors = topPeople({ it.directors }, 15)
        val writers = topPeople({ it.writers }, 12)
        val producers = topPeople({ it.producers }, 12)

        val countries = unique.flatMap { m -> m.countries.map { it.code }.distinct().map { it to m } }
            .groupBy({ it.first }, { it.second })
            .map { (code, list) -> CountEntry(Fmt.country(code), list.size, list.sumOf { it.runtime.toLong() }) }
            .sortedByDescending { it.count }

        val languages = unique.filter { it.originalLanguage.isNotBlank() }
            .groupBy { it.originalLanguage }
            .map { (code, list) -> CountEntry(Fmt.language(code), list.size, list.sumOf { it.runtime.toLong() }) }
            .sortedByDescending { it.count }

        val companies = unique.flatMap { m -> m.companies.distinctBy { it.id }.map { it to m } }
            .groupBy({ it.first.id }, { it })
            .map { (id, pairs) -> CountEntry(pairs.first().first.name, pairs.size, pairs.sumOf { it.second.runtime.toLong() }, id = id) }
            .sortedWith(compareByDescending<CountEntry> { it.count }.thenBy { it.label })
            .take(12)

        val collections = unique.filter { it.collectionId != null }
            .groupBy { it.collectionId!! }
            .map { (id, list) ->
                CountEntry(collectionNames[id] ?: list.first().collectionName.orEmpty(), list.size, list.sumOf { it.runtime.toLong() }, id = id)
            }
            .filter { it.count >= 2 }
            .sortedByDescending { it.count }
            .take(10)

        // --- Recordes ---
        val watchCountByMovie = countedMovies.groupingBy { it.id }.eachCount()
        val records = buildList {
            withRuntime.maxByOrNull { it.runtime }?.let { add(RecordEntry(str(R.string.longest), it, Fmt.runtime(it.runtime))) }
            if (withRuntime.size > 1) withRuntime.minByOrNull { it.runtime }?.let { add(RecordEntry(str(R.string.shortest), it, Fmt.runtime(it.runtime))) }
            val withDate = unique.filter { Fmt.parseDate(it.releaseDate) != null }
            withDate.minByOrNull { it.releaseDate!! }?.let { add(RecordEntry(str(R.string.oldest_2), it, Fmt.year(it.releaseDate).orEmpty())) }
            withDate.maxByOrNull { it.releaseDate!! }?.let { add(RecordEntry(str(R.string.newest), it, Fmt.year(it.releaseDate).orEmpty())) }
            watchCountByMovie.maxByOrNull { it.value }?.takeIf { it.value > 1 }?.let { e ->
                byId[e.key]?.let { add(RecordEntry(str(R.string.most_rewatched), it, pl(R.plurals.times, e.value))) }
            }
            val withImdb = unique.filter { externalRatings[it.id]?.imdbRating != null }
            if (withImdb.isNotEmpty()) {
                withImdb.maxByOrNull { externalRatings[it.id]?.imdbRating ?: 0.0 }?.let {
                    add(RecordEntry(str(R.string.highest_imdb_rating), it, "IMDb ${Fmt.score(externalRatings[it.id]?.imdbRating ?: 0.0)}"))
                }
                if (withImdb.size > 1) withImdb.minByOrNull { externalRatings[it.id]?.imdbRating ?: 10.0 }?.let {
                    add(RecordEntry(str(R.string.lowest_imdb_rating), it, "IMDb ${Fmt.score(externalRatings[it.id]?.imdbRating ?: 0.0)}"))
                }
            } else {
                unique.filter { it.voteCount >= 200 }.maxByOrNull { it.voteAverage }?.let {
                    add(RecordEntry(str(R.string.most_acclaimed), it, "TMDB ${Fmt.score(it.voteAverage)}"))
                }
                unique.filter { it.voteCount >= 200 }.minByOrNull { it.voteAverage }?.let {
                    add(RecordEntry(str(R.string.worst_rated), it, "TMDB ${Fmt.score(it.voteAverage)}"))
                }
            }
            unique.filter { externalRatings[it.id]?.metascore != null }.maxByOrNull { externalRatings[it.id]?.metascore ?: 0 }?.let {
                add(RecordEntry(str(R.string.highest_metascore), it, "Metacritic ${externalRatings[it.id]?.metascore}"))
            }
            unique.filter { it.revenue > 0 }.maxByOrNull { it.revenue }?.let { add(RecordEntry(str(R.string.highest_grossing), it, Fmt.money(it.revenue))) }
            unique.filter { it.budget > 0 }.maxByOrNull { it.budget }?.let { add(RecordEntry(str(R.string.biggest_budget), it, Fmt.money(it.budget))) }
            filtered.minByOrNull { it.watch.watchedAt }?.let { add(RecordEntry(str(R.string.first_period), it.movie, Fmt.shortDate(it.date))) }
            filtered.maxByOrNull { it.watch.watchedAt }?.let { add(RecordEntry(str(R.string.last_watched), it.movie, Fmt.shortDate(it.date))) }
        }

        val divergences = unique.mapNotNull { m ->
            val user = m.userRating ?: return@mapNotNull null
            val imdb = externalRatings[m.id]?.imdbRating
            when {
                imdb != null -> Divergence(m, user, imdb, "IMDb", user - imdb)
                m.voteCount >= 30 -> Divergence(m, user, m.voteAverage, "TMDB", user - m.voteAverage)
                else -> null
            }
        }
        val lovedMore = divergences.filter { it.diff >= 1.0 }.sortedByDescending { it.diff }.take(5)
        val lovedLess = divergences.filter { it.diff <= -1.0 }.sortedBy { it.diff }.take(5)
        val topRated = rated.sortedWith(compareByDescending<MovieEntity> { it.userRating ?: 0 }.thenByDescending { it.voteAverage }).take(10)

        // --- Atividade ---
        val dayCounts = filtered.groupingBy { it.date }.eachCount()
        val sortedDays = dayCounts.keys.sorted()
        var longest = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in sortedDays) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > longest) longest = run
            prev = d
        }
        val allDays = dated.map { it.date }.toHashSet()
        var current = 0
        var cursor = if (today in allDays) today else today.minusDays(1)
        while (cursor in allDays) {
            current++
            cursor = cursor.minusDays(1)
        }
        val busiestDay = dayCounts.maxByOrNull { it.value }?.let { it.key to it.value }
        val busiestMonth = monthGroups.maxByOrNull { it.value.size }?.let { it.key to it.value.size }
        val heatmapEnd = if (period is StatsPeriod.Year) {
            val end = LocalDate.of(period.year, 12, 31)
            if (end.isAfter(today)) today else end
        } else today

        // --- Lista Para assistir ---
        val watchlist = movies.filter { it.inWatchlist }
        val watchlistUpcoming = watchlist.count { m -> m.effectiveReleaseDate()?.isAfter(today) ?: true }

        return StatsResult(
            totalWatches = countedMovies.size,
            uniqueMovies = unique.size,
            rewatches = countedMovies.size - unique.size,
            totalMinutes = totalMinutes,
            avgRuntime = if (withRuntime.isEmpty()) 0 else withRuntime.map { it.runtime }.average().toInt(),
            avgUserRating = rated.mapNotNull { it.userRating }.takeIf { it.isNotEmpty() }?.average(),
            ratedCount = rated.size,
            avgTmdbRating = withTmdb.takeIf { it.isNotEmpty() }?.map { it.voteAverage }?.average(),
            avgImdbRating = imdbValues.takeIf { it.isNotEmpty() }?.average(),
            avgMetascore = metaValues.takeIf { it.isNotEmpty() }?.average(),
            imdbCoverage = imdbValues.size,
            firstWatch = firstWatch,
            lastWatch = lastWatch,
            avgPerMonth = if (filtered.isEmpty()) 0.0 else filtered.size.toDouble() / monthsSpan,
            byYear = byYear,
            byMonth = byMonth,
            byMonthTitle = byMonthTitle,
            byWeekday = byWeekday,
            byDecade = byDecade,
            genres = genres,
            ratings = ratings,
            actors = actors,
            directors = directors,
            writers = writers,
            producers = producers,
            countries = countries,
            languages = languages,
            companies = companies,
            collections = collections,
            records = records,
            lovedMore = lovedMore,
            lovedLess = lovedLess,
            topRated = topRated,
            longestStreak = longest,
            currentStreak = current,
            busiestDay = busiestDay,
            busiestMonth = busiestMonth,
            dayCounts = dayCounts,
            heatmapEnd = heatmapEnd,
            totalBudget = unique.sumOf { it.budget },
            totalRevenue = unique.sumOf { it.revenue },
            distinctCountries = countries.size,
            distinctLanguages = languages.size,
            distinctActors = unique.flatMap { m -> m.cast.map { it.id } }.toSet().size,
            watchlistCount = watchlist.size,
            watchlistMinutes = watchlist.sumOf { it.runtime.toLong() },
            watchlistUpcoming = watchlistUpcoming,
            watchlistAvgTmdb = watchlist.filter { it.voteCount > 0 }.takeIf { it.isNotEmpty() }?.map { it.voteAverage }?.average(),
            favoritesCount = movies.count { it.favorite },
        )
    }
}
