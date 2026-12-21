// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package io.github.pernambucopirate.reelio.ui.screens.browse

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.data.DiscoverFilter
import io.github.pernambucopirate.reelio.data.DiscoverSort
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieCard
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.MovieStatus
import io.github.pernambucopirate.reelio.data.remote.GenreDto
import io.github.pernambucopirate.reelio.data.remote.MovieSummaryDto
import io.github.pernambucopirate.reelio.data.remote.PagedResponse
import io.github.pernambucopirate.reelio.data.toCard
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.BackButton
import io.github.pernambucopirate.reelio.ui.components.EmptyBox
import io.github.pernambucopirate.reelio.ui.components.PosterCard
import io.github.pernambucopirate.reelio.ui.components.QuickActionsSheet
import io.github.pernambucopirate.reelio.util.Fmt
import io.github.pernambucopirate.reelio.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BrowseState(
    val items: List<MovieCard> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val endReached: Boolean = false,
    val filter: DiscoverFilter = DiscoverFilter(),
    val hideWatched: Boolean = false,
    val genres: List<GenreDto> = emptyList(),
    val totalResults: Int = 0,
)

class BrowseViewModel(
    private val type: String,
    genreId: Int,
    keywordId: Int,
    private val movies: MovieRepository,
    library: LibraryRepository,
) : ViewModel() {
    val isDiscover = type == "discover"

    private val _state = MutableStateFlow(
        BrowseState(
            filter = DiscoverFilter(
                genres = if (genreId > 0) setOf(genreId) else emptySet(),
                keywords = if (keywordId > 0) setOf(keywordId) else emptySet(),
            ),
        ),
    )
    val state: StateFlow<BrowseState> = _state.asStateFlow()
    val status: StateFlow<Map<Int, MovieStatus>> =
        library.statusMap.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private var page = 0
    private var job: Job? = null

    init {
        loadMore()
        viewModelScope.launch {
            runCatching { movies.genres() }.onSuccess { g -> _state.update { it.copy(genres = g) } }
        }
    }

    private suspend fun fetch(p: Int, filter: DiscoverFilter): PagedResponse<MovieSummaryDto> = when (type) {
        "trending_day" -> movies.trending("day", p)
        "trending_week" -> movies.trending("week", p)
        "popular" -> movies.popular(p)
        "top_rated" -> movies.topRated(p)
        "now_playing" -> movies.nowPlaying(p)
        "upcoming" -> movies.upcoming(p)
        else -> movies.discover(filter, p)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.endReached) return
        _state.update { it.copy(loading = true, error = null) }
        job = viewModelScope.launch {
            try {
                val next = page + 1
                val res = fetch(next, s.filter)
                page = next
                _state.update { st ->
                    st.copy(
                        items = (st.items + res.results.map { it.toCard() }).distinctBy { it.id },
                        loading = false,
                        totalResults = res.totalResults,
                        endReached = next >= res.totalPages || res.results.isEmpty() || next >= 500,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.toUserMessage()) }
            }
        }
    }

    fun onScrolled(lastVisible: Int, displayedCount: Int) {
        if (lastVisible >= displayedCount - 8) loadMore()
    }

    fun applyFilter(filter: DiscoverFilter) {
        job?.cancel()
        page = 0
        _state.update { it.copy(filter = filter, items = emptyList(), endReached = false, loading = false, error = null) }
        loadMore()
    }

    fun toggleHideWatched() {
        _state.update { it.copy(hideWatched = !it.hideWatched) }
    }
}

@Composable
fun BrowseScreen(type: String, genreId: Int, keywordId: Int, title: String) {
    val vm = appViewModel { BrowseViewModel(type, genreId, keywordId, it.movies, it.library) }
    val state by vm.state.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showFilters by remember { mutableStateOf(false) }
    var quick by remember { mutableStateOf<MovieCard?>(null) }
    val gridState = rememberLazyGridState()

    val displayed = if (state.hideWatched) state.items.filter { status[it.id]?.watched != true } else state.items

    LaunchedEffect(gridState, displayed.size) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { vm.onScrolled(it, displayed.size) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title.ifBlank { str(R.string.movies) }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (state.totalResults > 0) {
                            Text(
                                pl(R.plurals.movies, state.totalResults),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = { BackButton() },
                actions = {
                    IconButton(onClick = { vm.toggleHideWatched() }) {
                        Icon(
                            if (state.hideWatched) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (state.hideWatched) str(R.string.show_watched) else str(R.string.hide_watched),
                        )
                    }
                    if (vm.isDiscover) {
                        IconButton(onClick = { showFilters = true }) {
                            val active = state.filter.activeCount
                            if (active > 0) {
                                BadgedBox(badge = { Badge { Text(active.toString()) } }) {
                                    Icon(Icons.Filled.Tune, contentDescription = str(R.string.filters))
                                }
                            } else {
                                Icon(Icons.Filled.Tune, contentDescription = str(R.string.filters))
                            }
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (!state.loading && displayed.isEmpty() && state.error == null && state.endReached) {
            EmptyBox(Icons.Filled.SearchOff, str(R.string.nothing_found), str(R.string.try_changing_filters), Modifier.padding(padding))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(106.dp),
                state = gridState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(displayed, key = { it.id }, contentType = { "poster" }) { m ->
                    PosterCard(
                        movie = m,
                        status = status[m.id],
                        onClick = { nav.movie(m.id) },
                        onLongClick = { quick = m },
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        val err = state.error
                        when {
                            state.loading -> CircularProgressIndicator()
                            err != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(err, color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { vm.loadMore() }) { Text(str(R.string.try_again)) }
                            }
                            !state.endReached -> OutlinedButton(onClick = { vm.loadMore() }) { Text(str(R.string.load_more)) }
                            else -> Text(str(R.string.end_list), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            initial = state.filter,
            genres = state.genres,
            onDismiss = { showFilters = false },
            onApply = {
                showFilters = false
                vm.applyFilter(it)
            },
        )
    }

    QuickActionsSheet(
        movie = quick,
        status = quick?.let { status[it.id] },
        onDismiss = { quick = null },
        onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
    )
}

private val LANGUAGES get() = listOf(
    null to str(R.string.any),
    "pt" to Fmt.language("pt"),
    "en" to Fmt.language("en"),
    "es" to Fmt.language("es"),
    "fr" to Fmt.language("fr"),
    "ja" to Fmt.language("ja"),
    "ko" to Fmt.language("ko"),
    "it" to Fmt.language("it"),
    "de" to Fmt.language("de"),
    "hi" to Fmt.language("hi"),
    "zh" to Fmt.language("zh"),
    "ru" to Fmt.language("ru"),
    "ar" to Fmt.language("ar"),
    "bn" to Fmt.language("bn"),
    "ur" to Fmt.language("ur"),
    "tr" to Fmt.language("tr"),
    "th" to Fmt.language("th"),
)

@Composable
private fun FilterSheet(
    initial: DiscoverFilter,
    genres: List<GenreDto>,
    onDismiss: () -> Unit,
    onApply: (DiscoverFilter) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sort by remember { mutableStateOf(initial.sort) }
    var selectedGenres by remember { mutableStateOf(initial.genres) }
    var yearFrom by remember { mutableStateOf(initial.yearFrom?.toString().orEmpty()) }
    var yearTo by remember { mutableStateOf(initial.yearTo?.toString().orEmpty()) }
    var minRating by remember { mutableFloatStateOf(initial.minRating) }
    var minVotes by remember { mutableStateOf(initial.minVotes) }
    var language by remember { mutableStateOf(initial.originalLanguage) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(str(R.string.filters), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Text(str(R.string.sort_by), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoverSort.entries.forEach { s ->
                    FilterChip(selected = sort == s, onClick = { sort = s }, label = { Text(s.label) })
                }
            }

            if (genres.isNotEmpty()) {
                Text(str(R.string.genres_all_selected), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    genres.forEach { g ->
                        val selected = g.id in selectedGenres
                        FilterChip(
                            selected = selected,
                            onClick = { selectedGenres = if (selected) selectedGenres - g.id else selectedGenres + g.id },
                            label = { Text(g.name) },
                        )
                    }
                }
            }

            Text(str(R.string.release_year), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = yearFrom,
                    onValueChange = { v -> yearFrom = v.filter { it.isDigit() }.take(4) },
                    label = { Text(str(R.string.from)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = yearTo,
                    onValueChange = { v -> yearTo = v.filter { it.isDigit() }.take(4) },
                    label = { Text(str(R.string.to)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                if (minRating > 0f) str(R.string.minimum_tmdb_rating, Fmt.decimal1(minRating.toDouble())) else str(R.string.minimum_tmdb_rating_any),
                style = MaterialTheme.typography.titleSmall,
            )
            Slider(value = minRating, onValueChange = { minRating = (it * 2).toInt() / 2f }, valueRange = 0f..9f, steps = 17)

            Text(str(R.string.minimum_votes), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 50, 200, 1000, 5000).forEach { v ->
                    FilterChip(selected = minVotes == v, onClick = { minVotes = v }, label = { Text(if (v == 0) str(R.string.any) else Fmt.number(v)) })
                }
            }

            Text(str(R.string.original_language), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LANGUAGES.forEach { (code, label) ->
                    FilterChip(selected = language == code, onClick = { language = code }, label = { Text(label) })
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { onApply(DiscoverFilter()) }, modifier = Modifier.weight(1f)) { Text(str(R.string.clear)) }
                Button(
                    onClick = {
                        onApply(
                            initial.copy(
                                sort = sort,
                                genres = selectedGenres,
                                yearFrom = yearFrom.toIntOrNull(),
                                yearTo = yearTo.toIntOrNull(),
                                minRating = minRating,
                                minVotes = minVotes,
                                originalLanguage = language,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(str(R.string.apply)) }
            }
            Spacer(Modifier.width(1.dp))
        }
    }
}
