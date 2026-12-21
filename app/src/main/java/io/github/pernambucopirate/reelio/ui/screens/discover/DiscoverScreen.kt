// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package io.github.pernambucopirate.reelio.ui.screens.discover

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import io.github.pernambucopirate.reelio.data.LibraryMovie
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieCard
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.MovieStatus
import io.github.pernambucopirate.reelio.data.remote.GenreDto
import io.github.pernambucopirate.reelio.data.remote.MovieSummaryDto
import io.github.pernambucopirate.reelio.data.remote.PagedResponse
import io.github.pernambucopirate.reelio.data.toCard
import io.github.pernambucopirate.reelio.ui.Async
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.CarouselPlaceholder
import io.github.pernambucopirate.reelio.ui.components.ErrorBox
import io.github.pernambucopirate.reelio.ui.components.MovieCarousel
import io.github.pernambucopirate.reelio.ui.components.QuickActionsSheet
import io.github.pernambucopirate.reelio.ui.components.SectionHeader
import io.github.pernambucopirate.reelio.util.Fmt
import io.github.pernambucopirate.reelio.util.TmdbImages
import io.github.pernambucopirate.reelio.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DiscoverSection(val title: String, val browseType: String) {
    TRENDING_WEEK(str(R.string.trending_week), "trending_week"),
    NOW_PLAYING(str(R.string.now_theaters), "now_playing"),
    UPCOMING(str(R.string.coming_soon_theaters), "upcoming"),
    POPULAR(str(R.string.popular), "popular"),
    TOP_RATED(str(R.string.top_rated_all_time), "top_rated"),
}

data class DiscoverUiState(
    val hero: Async<List<MovieCard>> = Async.Loading,
    val sections: Map<DiscoverSection, Async<List<MovieCard>>> = emptyMap(),
    val forYou: List<MovieCard> = emptyList(),
    val genres: List<GenreDto> = emptyList(),
)

class DiscoverViewModel(
    private val movies: MovieRepository,
    private val library: LibraryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(DiscoverUiState())
    val state: StateFlow<DiscoverUiState> = _state.asStateFlow()
    val status: StateFlow<Map<Int, MovieStatus>> =
        library.statusMap.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    init {
        refresh()
    }

    fun refresh() {
        _state.value = DiscoverUiState()
        viewModelScope.launch {
            val hero = load {
                movies.trending("day").results.filter { it.backdropPath != null }.take(10).map { it.toCard() }
            }
            _state.update { it.copy(hero = hero) }
        }
        DiscoverSection.entries.forEach { section ->
            viewModelScope.launch {
                val result = load { fetch(section).results.map { it.toCard() }.distinctBy { it.id } }
                _state.update { it.copy(sections = it.sections + (section to result)) }
            }
        }
        viewModelScope.launch {
            runCatching { movies.genres() }.onSuccess { g -> _state.update { it.copy(genres = g) } }
        }
        viewModelScope.launch {
            val forYou = try {
                buildForYou()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            _state.update { it.copy(forYou = forYou) }
        }
    }

    private suspend fun fetch(section: DiscoverSection): PagedResponse<MovieSummaryDto> = when (section) {
        DiscoverSection.TRENDING_WEEK -> movies.trending("week")
        DiscoverSection.POPULAR -> movies.popular()
        DiscoverSection.NOW_PLAYING -> movies.nowPlaying()
        DiscoverSection.UPCOMING -> movies.upcoming()
        DiscoverSection.TOP_RATED -> movies.topRated()
    }

    /** Recomendações a partir dos seus favoritos e filmes mais bem avaliados por você. */
    private suspend fun buildForYou(): List<MovieCard> {
        val lib = library.library.first()
        val seenIds = lib.filter { it.watched }.map { it.movie.id }.toSet()
        val seeds = lib.filter { it.watched || it.movie.favorite }
            .sortedWith(
                compareByDescending<LibraryMovie> { it.movie.favorite }
                    .thenByDescending { it.movie.userRating ?: 0 }
                    .thenByDescending { it.lastWatchedAt ?: 0L },
            )
            .take(5)
        if (seeds.isEmpty()) return emptyList()
        val results = coroutineScope {
            seeds.map { s ->
                async { runCatching { movies.recommendations(s.movie.id).results }.getOrDefault(emptyList()) }
            }.awaitAll()
        }
        val scored = LinkedHashMap<Int, Pair<MovieCard, Int>>()
        results.flatten()
            .filter { it.id !in seenIds && it.posterPath != null }
            .forEach { dto ->
                val prev = scored[dto.id]
                scored[dto.id] = (prev?.first ?: dto.toCard()) to ((prev?.second ?: 0) + 1)
            }
        return scored.values.sortedByDescending { it.second }.map { it.first }.take(24)
    }

    private suspend fun <T> load(block: suspend () -> T): Async<T> = try {
        Async.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Async.Failure(e.toUserMessage())
    }
}

@Composable
fun DiscoverScreen() {
    val vm = appViewModel { DiscoverViewModel(it.movies, it.library) }
    val state by vm.state.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var quick by remember { mutableStateOf<MovieCard?>(null) }
    val onLong: (MovieCard) -> Unit = { quick = it }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(str(R.string.discover), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { nav.browse("discover", str(R.string.explore_movies)) }) {
                        Icon(Icons.Filled.Tune, contentDescription = str(R.string.explore_filters))
                    }
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = str(R.string.refresh))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val hero = state.hero
        val allFailed = hero is Async.Failure &&
            state.sections.size == DiscoverSection.entries.size &&
            state.sections.values.all { it is Async.Failure }
        if (allFailed && hero is Async.Failure) {
            ErrorBox(hero.message, onRetry = { vm.refresh() }, modifier = Modifier.padding(padding))
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 24.dp),
            ) {
                when (hero) {
                    is Async.Success -> if (hero.data.isNotEmpty()) {
                        item(key = "hero") { HeroPager(hero.data, onClick = { nav.movie(it) }) }
                    }
                    is Async.Loading -> item(key = "hero") {
                        Box(
                            Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                    is Async.Failure -> Unit
                }

                if (state.genres.isNotEmpty()) {
                    item(key = "genres") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            items(state.genres, key = { it.id }) { g ->
                                AssistChip(onClick = { nav.browse("discover", g.name, genre = g.id) }, label = { Text(g.name) })
                            }
                        }
                    }
                }

                if (state.forYou.isNotEmpty()) {
                    item(key = "foryou", contentType = "carousel") {
                        MovieCarousel(
                            title = str(R.string.recommended_you),
                            movies = state.forYou,
                            status = status,
                            onMovie = { nav.movie(it) },
                            onLongPress = onLong,
                        )
                    }
                }

                DiscoverSection.entries.forEach { section ->
                    item(key = section.name, contentType = "carousel") {
                        when (val s = state.sections[section]) {
                            is Async.Success -> MovieCarousel(
                                title = section.title,
                                movies = s.data,
                                status = status,
                                onMovie = { nav.movie(it) },
                                onSeeAll = { nav.browse(section.browseType, section.title) },
                                onLongPress = onLong,
                            )
                            is Async.Failure -> Column {
                                SectionHeader(section.title)
                                Text(
                                    s.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            else -> CarouselPlaceholder(section.title)
                        }
                    }
                }

                item(key = "hint") {
                    Text(
                        str(R.string.tip_touch_hold_poster_mark),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }

    QuickActionsSheet(
        movie = quick,
        status = quick?.let { status[it.id] },
        onDismiss = { quick = null },
        onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
    )
}

@Composable
private fun HeroPager(movies: List<MovieCard>, onClick: (Int) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { movies.size })
    LaunchedEffect(pagerState, movies.size) {
        if (movies.size > 1) {
            while (true) {
                delay(6_000)
                if (!pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage((pagerState.currentPage + 1) % movies.size)
                }
            }
        }
    }
    Column {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val m = movies[page]
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onClick(m.id) },
            ) {
                AsyncImage(
                    model = TmdbImages.url(m.backdropPath ?: m.posterPath, "w780"),
                    contentDescription = m.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.88f))),
                )
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(
                        str(R.string.trending_today, page + 1),
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        m.title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (m.voteAverage > 0) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(Fmt.score(m.voteAverage), color = Color.White, style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(m.year.orEmpty(), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
            repeat(movies.size) { i ->
                val selected = pagerState.currentPage == i
                Box(
                    Modifier
                        .padding(3.dp)
                        .size(if (selected) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
