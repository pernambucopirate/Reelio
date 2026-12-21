// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.pernambucopirate.reelio.ui.screens.stats

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.settings.SettingsRepository
import io.github.pernambucopirate.reelio.domain.CountEntry
import io.github.pernambucopirate.reelio.domain.Divergence
import io.github.pernambucopirate.reelio.domain.RecordEntry
import io.github.pernambucopirate.reelio.domain.StatsCalculator
import io.github.pernambucopirate.reelio.domain.StatsPeriod
import io.github.pernambucopirate.reelio.domain.StatsResult
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.ActivityHeatmap
import io.github.pernambucopirate.reelio.ui.components.DonutChart
import io.github.pernambucopirate.reelio.ui.components.EmptyBox
import io.github.pernambucopirate.reelio.ui.components.LegendItem
import io.github.pernambucopirate.reelio.ui.components.LoadingBox
import io.github.pernambucopirate.reelio.ui.components.PersonCell
import io.github.pernambucopirate.reelio.ui.components.PosterImage
import io.github.pernambucopirate.reelio.ui.components.RankedBars
import io.github.pernambucopirate.reelio.ui.components.VerticalBarChart
import io.github.pernambucopirate.reelio.ui.theme.ChartPalette
import io.github.pernambucopirate.reelio.util.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StatsUiState(
    val period: StatsPeriod,
    val years: List<Int>,
    val result: StatsResult,
)

class StatsViewModel(
    library: LibraryRepository,
    private val movies: MovieRepository,
    settings: SettingsRepository,
) : ViewModel() {
    private val period = MutableStateFlow<StatsPeriod>(StatsPeriod.All)

    private val localizedNames = combine(movies.genreNames, movies.collectionNames, ::Pair)

    val state: StateFlow<StatsUiState?> = combine(
        library.movies,
        library.watches,
        period,
        library.externalRatings,
        localizedNames,
    ) { movies, watches, p, ext, (genreNames, collectionNames) ->
        val years = watches.map { Fmt.toLocalDate(it.watchedAt).year }.distinct().sortedDescending()
        StatsUiState(p, years, StatsCalculator.compute(movies, watches, p, ext, genreNames, collectionNames))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        val langFlow = settings.settings.map { it.language }.distinctUntilChanged()
        viewModelScope.launch {
            langFlow.collect { movies.ensureGenresLoaded() }
        }
        viewModelScope.launch {
            combine(
                langFlow,
                state.map { s -> s?.result?.collections?.mapNotNull { it.id }.orEmpty() }.distinctUntilChanged(),
                ::Pair,
            ).collect { (_, ids) ->
                if (ids.isNotEmpty()) movies.ensureCollectionNames(ids)
            }
        }
    }

    fun setPeriod(p: StatsPeriod) {
        period.value = p
    }
}

@Composable
fun StatsScreen() {
    val vm = appViewModel { StatsViewModel(it.library, it.movies, it.settings) }
    val state by vm.state.collectAsStateWithLifecycle()
    var useHours by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(str(R.string.stats), fontWeight = FontWeight.Bold) }) },
    ) { padding ->
        val s = state
        when {
            s == null -> LoadingBox(Modifier.padding(padding))
            s.years.isEmpty() -> EmptyBox(
                Icons.Filled.Insights,
                str(R.string.no_stats_yet),
                str(R.string.mark_movies_as_watched_import),
                Modifier.padding(padding),
            )
            else -> StatsContent(s, useHours, onToggleHours = { useHours = it }, onPeriod = { vm.setPeriod(it) }, padding = padding)
        }
    }
}

@Composable
private fun StatsContent(
    ui: StatsUiState,
    useHours: Boolean,
    onToggleHours: (Boolean) -> Unit,
    onPeriod: (StatsPeriod) -> Unit,
    padding: PaddingValues,
) {
    val nav = LocalNavigator.current
    val r = ui.result
    val periods = listOf(StatsPeriod.All, StatsPeriod.Last12Months) + ui.years.map { StatsPeriod.Year(it) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "periods") {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(periods, key = { it.label }) { p ->
                    FilterChip(selected = ui.period == p, onClick = { onPeriod(p) }, label = { Text(p.label) })
                }
            }
        }

        if (r.totalWatches == 0) {
            item(key = "empty") {
                Text(
                    str(R.string.no_movies_watched_period),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            return@LazyColumn
        }

        item(key = "summary") { SummaryCard(r) }

        item(key = "activity") {
            StatCard(str(R.string.activity), str(R.string.each_square_day_darker_more)) {
                ActivityHeatmap(r.dayCounts, r.heatmapEnd)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniTile(Icons.Filled.LocalFireDepartment, "${r.longestStreak}", str(R.string.longest_streak_days), Modifier.weight(1f).fillMaxHeight())
                    MiniTile(Icons.Filled.Timer, "${r.currentStreak}", str(R.string.current_streak), Modifier.weight(1f).fillMaxHeight())
                }
                Spacer(Modifier.height(10.dp))
                r.busiestDay?.let { (d, n) ->
                    InfoLine(str(R.string.busiest_day), "${Fmt.date(d)} · ${pl(R.plurals.movies, n)}")
                }
                r.busiestMonth?.let { (m, n) ->
                    InfoLine(str(R.string.most_active_month), "${Fmt.monthYear(m)} · ${pl(R.plurals.movies, n)}")
                }
                r.byWeekday.maxByOrNull { it.count }?.takeIf { it.count > 0 }?.let {
                    InfoLine(str(R.string.favorite_weekday), it.label)
                }
            }
        }

        item(key = "metric") {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(str(R.string.charts), style = MaterialTheme.typography.labelLarge)
                FilterChip(selected = !useHours, onClick = { onToggleHours(false) }, label = { Text(str(R.string.movies)) })
                FilterChip(selected = useHours, onClick = { onToggleHours(true) }, label = { Text(str(R.string.hours)) })
            }
        }

        if (r.byYear.size > 1) {
            item(key = "byYear") { StatCard(str(R.string.by_year)) { VerticalBarChart(r.byYear, useHours = useHours) } }
        }
        item(key = "byMonth") { StatCard(r.byMonthTitle) { VerticalBarChart(r.byMonth, useHours = useHours) } }
        item(key = "byWeekday") {
            StatCard(str(R.string.weekdays)) {
                VerticalBarChart(r.byWeekday, useHours = useHours, barColor = MaterialTheme.colorScheme.tertiary)
            }
        }

        if (r.genres.isNotEmpty()) {
            item(key = "genres") { GenresCard(r.genres, useHours) { nav.browse("discover", it.label, genre = it.id ?: 0) } }
        }

        item(key = "ratings") { RatingsCard(r) }

        if (r.byDecade.isNotEmpty()) {
            item(key = "decades") {
                StatCard(str(R.string.release_decades)) {
                    VerticalBarChart(r.byDecade, useHours = useHours, barColor = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        if (r.actors.isNotEmpty()) {
            item(key = "actors") { PeopleCard(str(R.string.most_watched_actors), r.actors) { nav.person(it) } }
        }
        if (r.directors.isNotEmpty()) {
            item(key = "directors") { PeopleCard(str(R.string.most_watched_directors), r.directors) { nav.person(it) } }
        }
        if (r.writers.isNotEmpty()) {
            item(key = "writers") { PeopleCard(str(R.string.most_watched_writers), r.writers) { nav.person(it) } }
        }
        if (r.producers.isNotEmpty()) {
            item(key = "producers") { PeopleCard(str(R.string.most_watched_producers), r.producers) { nav.person(it) } }
        }

        if (r.countries.isNotEmpty()) {
            item(key = "countries") {
                StatCard(str(R.string.production_countries), pl(R.plurals.countries_distinct, r.distinctCountries)) {
                    RankedBars(r.countries.take(10), useHours = useHours)
                }
            }
        }
        if (r.languages.isNotEmpty()) {
            item(key = "languages") {
                StatCard(str(R.string.original_languages), pl(R.plurals.languages_distinct, r.distinctLanguages)) {
                    RankedBars(r.languages.take(8), useHours = useHours, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
        if (r.companies.isNotEmpty()) {
            item(key = "companies") {
                StatCard(str(R.string.studios_production_companies)) { RankedBars(r.companies.take(10), useHours = useHours, color = MaterialTheme.colorScheme.secondary) }
            }
        }
        if (r.collections.isNotEmpty()) {
            item(key = "collections") {
                StatCard(str(R.string.franchises_collections), str(R.string.tap_see_what_s_missing)) {
                    RankedBars(r.collections, useHours = useHours, onClick = { e -> e.id?.let { nav.collection(it) } })
                }
            }
        }

        if (r.records.isNotEmpty()) {
            item(key = "records") { RecordsCard(r.records) { nav.movie(it) } }
        }

        if (r.lovedMore.isNotEmpty() || r.lovedLess.isNotEmpty()) {
            item(key = "divergence") { DivergenceCard(r.lovedMore, r.lovedLess) { nav.movie(it) } }
        }

        item(key = "fun") { FunFactsCard(r) }
        item(key = "watchlist") { WatchlistCard(r) }
    }
}

// ---------------- Cartões ----------------

@Composable
private fun StatCard(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun BigTile(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun MiniTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    singleLineLabel: Boolean = false,
) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (singleLineLabel) 1 else 2,
                softWrap = !singleLineLabel,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
    }
}

@Composable
private fun SummaryCard(r: StatsResult) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigTile(Icons.Filled.Movie, Fmt.number(r.uniqueMovies), str(R.string.movies_3), Modifier.weight(1f))
            BigTile(Icons.Filled.AccessTime, Fmt.hours(r.totalMinutes), str(R.string.screen_time), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigTile(Icons.Filled.Replay, Fmt.number(r.rewatches), str(R.string.rewatches), Modifier.weight(1f))
            BigTile(Icons.Filled.CalendarMonth, Fmt.decimal1(r.avgPerMonth), str(R.string.movies_per_month), Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    str(R.string.you_ve_spent_watching_movies, Fmt.durationVerbose(r.totalMinutes)),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(8.dp))
                InfoLine(str(R.string.total_watches), Fmt.number(r.totalWatches))
                if (r.avgRuntime > 0) InfoLine(str(R.string.average_runtime), Fmt.runtime(r.avgRuntime))
                r.firstWatch?.let { InfoLine(str(R.string.first_entry), Fmt.date(it)) }
                r.lastWatch?.let { InfoLine(str(R.string.latest_entry), Fmt.date(it)) }
                InfoLine(str(R.string.favorites), Fmt.number(r.favoritesCount))
            }
        }
    }
}

@Composable
private fun GenresCard(genres: List<CountEntry>, useHours: Boolean, onGenre: (CountEntry) -> Unit) {
    val top = genres.take(6)
    val rest = genres.drop(6)
    val slices = top.map { if (useHours) it.minutes.toFloat() else it.count.toFloat() } +
        if (rest.isNotEmpty()) listOf(rest.sumOf { if (useHours) it.minutes else it.count.toLong() }.toFloat()) else emptyList()
    val labels = top.map { it.label } + if (rest.isNotEmpty()) listOf(str(R.string.others)) else emptyList()
    val total = slices.sum().coerceAtLeast(1f)
    StatCard(str(R.string.genres), str(R.string.movie_can_have_several_genres)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutChart(
                values = slices,
                colors = ChartPalette,
                modifier = Modifier.size(130.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Fmt.number(genres.size), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(str(R.string.genres_2), style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                labels.forEachIndexed { i, label ->
                    LegendItem(ChartPalette[i % ChartPalette.size], label, "${Math.round(slices[i] / total * 100)}%")
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider()
        Spacer(Modifier.height(14.dp))
        RankedBars(
            genres,
            useHours = useHours,
            valueText = { e -> "${pl(R.plurals.movies, e.count)} · ${Fmt.hours(e.minutes)}" },
            onClick = onGenre,
        )
    }
}

@Composable
private fun RatingsCard(r: StatsResult) {
    StatCard(str(R.string.ratings), if (r.ratedCount == 0) str(R.string.rate_movies_see_distribution) else pl(R.plurals.movies_rated, r.ratedCount)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniTile(Icons.Filled.Star, r.avgUserRating?.let { Fmt.decimal1(it) } ?: "—", str(R.string.average_2), Modifier.weight(1f), singleLineLabel = true)
            MiniTile(Icons.Filled.Star, r.avgImdbRating?.let { Fmt.decimal1(it) } ?: "—", str(R.string.imdb_average), Modifier.weight(1f), singleLineLabel = true)
            MiniTile(Icons.Filled.Star, r.avgMetascore?.let { Fmt.number(Math.round(it)) } ?: "—", "Metacritic", Modifier.weight(1f), singleLineLabel = true)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            buildString {
                r.avgTmdbRating?.let { append(str(R.string.tmdb_average, Fmt.decimal1(it))) }
                if (r.imdbCoverage < r.uniqueMovies) {
                    append(str(R.string.imdb_metacritic_movies, r.imdbCoverage, r.uniqueMovies))
                    append(str(R.string.download_rest_settings))
                }
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (r.ratedCount > 0) {
            Spacer(Modifier.height(12.dp))
            VerticalBarChart(r.ratings, barColor = MaterialTheme.colorScheme.tertiary, chartHeight = 110.dp)
            val diff = (r.avgUserRating ?: 0.0) - (r.avgImdbRating ?: r.avgTmdbRating ?: 0.0)
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    diff >= 0.5 -> str(R.string.you_re_more_generous_than, Fmt.decimal1(diff))
                    diff <= -0.5 -> str(R.string.you_re_tougher_than_audience, Fmt.decimal1(diff))
                    else -> str(R.string.ratings_are_line_audience_average)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PeopleCard(title: String, people: List<CountEntry>, onPerson: (Int) -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(people, key = { it.id ?: it.label.hashCode() }) { p ->
                PersonCell(
                    name = p.label,
                    role = pl(R.plurals.movies, p.count),
                    profilePath = p.imagePath,
                    onClick = { p.id?.let(onPerson) },
                )
            }
        }
    }
}

@Composable
private fun RecordsCard(records: List<RecordEntry>, onMovie: (Int) -> Unit) {
    Column {
        Text(
            str(R.string.records),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(records, key = { it.title }) { rec ->
                Column(
                    Modifier.width(118.dp).clickable { onMovie(rec.movie.id) },
                ) {
                    Text(rec.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    PosterImage(rec.movie.posterPath, Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                    Spacer(Modifier.height(4.dp))
                    Text(rec.movie.title, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Text(rec.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun DivergenceCard(more: List<Divergence>, less: List<Divergence>, onMovie: (Int) -> Unit) {
    StatCard(str(R.string.you_vs_audience), str(R.string.rating_compared_imdb_tmdb_when)) {
        if (more.isNotEmpty()) {
            Text(str(R.string.you_liked_more), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            more.forEach { DivergenceRow(it, onMovie) }
        }
        if (less.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ThumbDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(str(R.string.you_liked_less), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
            }
            less.forEach { DivergenceRow(it, onMovie) }
        }
    }
}

@Composable
private fun DivergenceRow(d: Divergence, onMovie: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onMovie(d.movie.id) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PosterImage(d.movie.posterPath, Modifier.width(36.dp).aspectRatio(2f / 3f), size = "w185", shape = RoundedCornerShape(6.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(d.movie.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                str(R.string.you_2, d.userRating, d.source, Fmt.score(d.reference)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            (if (d.diff > 0) "+" else "") + Fmt.decimal1(d.diff),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (d.diff > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun FunFactsCard(r: StatsResult) {
    StatCard(str(R.string.fun_facts)) {
        if (r.totalRevenue > 0) InfoLine(str(R.string.combined_box_office), Fmt.money(r.totalRevenue))
        if (r.totalBudget > 0) InfoLine(str(R.string.combined_budget), Fmt.money(r.totalBudget))
        InfoLine(str(R.string.different_cast_members), Fmt.number(r.distinctActors))
        InfoLine(str(R.string.different_countries), Fmt.number(r.distinctCountries))
        InfoLine(str(R.string.different_languages), Fmt.number(r.distinctLanguages))
        val days = r.totalMinutes / 1440.0
        if (days >= 1) InfoLine(str(R.string.equivalent), str(R.string.days_row, Fmt.decimal1(days)))
    }
}

@Composable
private fun WatchlistCard(r: StatsResult) {
    StatCard(str(R.string.watchlist_2)) {
        InfoLine(str(R.string.movies_list), Fmt.number(r.watchlistCount))
        InfoLine(str(R.string.time_finish), Fmt.durationVerbose(r.watchlistMinutes))
        InfoLine(str(R.string.not_released_yet), Fmt.number(r.watchlistUpcoming))
        r.watchlistAvgTmdb?.let { InfoLine(str(R.string.average_rating_tmdb), Fmt.decimal1(it)) }
    }
}

@Suppress("unused")
@Composable
private fun SeeAllButton(onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { TextButton(onClick = onClick) { Text(str(R.string.see_all)) } }
}
