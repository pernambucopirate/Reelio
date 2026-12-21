// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package io.github.pernambucopirate.reelio.ui.screens.library

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.data.LibraryMovie
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.ListSummary
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.effectiveReleaseDate
import io.github.pernambucopirate.reelio.data.local.MovieEntity
import io.github.pernambucopirate.reelio.data.local.NamedRef
import io.github.pernambucopirate.reelio.data.settings.SettingsRepository
import io.github.pernambucopirate.reelio.data.toCard
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.EmptyBox
import io.github.pernambucopirate.reelio.ui.components.LoadingBox
import io.github.pernambucopirate.reelio.ui.components.MovieListRow
import io.github.pernambucopirate.reelio.ui.components.PosterCard
import io.github.pernambucopirate.reelio.ui.components.PosterImage
import io.github.pernambucopirate.reelio.util.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class LibraryTab(val title: String) {
    WATCHED(str(R.string.watched_3)),
    WATCHLIST(str(R.string.watchlist)),
    FAVORITES(str(R.string.favorites)),
    UPCOMING(str(R.string.coming_soon)),
    LISTS(str(R.string.lists_3)),
}

enum class LibrarySort(val label: String) {
    RECENT(str(R.string.most_recent)),
    TITLE(str(R.string.title_az)),
    RELEASE_NEW(str(R.string.release_newest_first)),
    RELEASE_OLD(str(R.string.release_oldest_first)),
    USER_RATING(str(R.string.rating)),
    IMDB_RATING(str(R.string.imdb_rating)),
    METASCORE("Metacritic"),
    TMDB_RATING(str(R.string.tmdb_rating)),
    RUNTIME_LONG(str(R.string.longest_2)),
    RUNTIME_SHORT(str(R.string.shortest_2)),
    REWATCHED(str(R.string.most_rewatched_2)),
}

data class LibraryControls(
    val tab: LibraryTab = LibraryTab.WATCHED,
    val sort: LibrarySort = LibrarySort.RECENT,
    val query: String = "",
    val genre: Int? = null,
)

data class LibraryUiState(
    val controls: LibraryControls = LibraryControls(),
    val items: List<LibraryMovie> = emptyList(),
    val counts: Map<LibraryTab, Int> = emptyMap(),
    val lists: List<ListSummary> = emptyList(),
    val moviesById: Map<Int, MovieEntity> = emptyMap(),
    val genres: List<NamedRef> = emptyList(),
    val genreNames: Map<Int, String> = emptyMap(),
    val totalMinutes: Long = 0,
    val grid: Boolean = true,
    val loaded: Boolean = false,
)

class LibraryViewModel(
    private val library: LibraryRepository,
    private val settings: SettingsRepository,
    private val movies: MovieRepository,
) : ViewModel() {
    private val controls = MutableStateFlow(LibraryControls())
    private val all: StateFlow<List<LibraryMovie>> =
        library.library.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val state: StateFlow<LibraryUiState> = combine(
        library.library,
        library.lists,
        controls,
        settings.settings.map { it.libraryGrid },
        movies.genreNames,
    ) { lib, lists, c, grid, genreNames -> build(lib, lists, c, grid, genreNames) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    init {
        viewModelScope.launch {
            settings.settings.map { it.language }.distinctUntilChanged().collect {
                movies.ensureGenresLoaded()
            }
        }
    }

    fun setTab(tab: LibraryTab) = controls.update { it.copy(tab = tab, genre = null, sort = LibrarySort.RECENT) }
    fun setSort(sort: LibrarySort) = controls.update { it.copy(sort = sort) }
    fun setQuery(q: String) = controls.update { it.copy(query = q) }
    fun setGenre(id: Int?) = controls.update { it.copy(genre = id) }

    fun toggleGrid() {
        viewModelScope.launch { settings.setLibraryGrid(!settings.settings.first().libraryGrid) }
    }

    fun createList(name: String, description: String) {
        viewModelScope.launch { library.createList(name, description) }
    }

    fun sortsFor(tab: LibraryTab): List<LibrarySort> = when (tab) {
        LibraryTab.WATCHED -> LibrarySort.entries
        else -> LibrarySort.entries.filter { it != LibrarySort.REWATCHED }
    }

    /** Sorteia um filme já lançado da lista "Para assistir". */
    fun randomPick(maxRuntime: Int?): LibraryMovie? {
        val today = LocalDate.now()
        return all.value.filter { m ->
            m.movie.inWatchlist &&
                (m.movie.effectiveReleaseDate()?.let { !it.isAfter(today) } ?: false) &&
                (maxRuntime == null || m.movie.runtime in 1..maxRuntime)
        }.randomOrNull()
    }

    private fun inTab(m: LibraryMovie, tab: LibraryTab, today: LocalDate): Boolean = when (tab) {
        LibraryTab.WATCHED -> m.watched
        LibraryTab.WATCHLIST -> m.movie.inWatchlist
        LibraryTab.FAVORITES -> m.movie.favorite
        LibraryTab.UPCOMING -> m.movie.inWatchlist && (m.movie.effectiveReleaseDate()?.isAfter(today) ?: true)
        LibraryTab.LISTS -> false
    }

    private fun build(
        all: List<LibraryMovie>,
        lists: List<ListSummary>,
        c: LibraryControls,
        grid: Boolean,
        genreNames: Map<Int, String>,
    ): LibraryUiState {
        val today = LocalDate.now()
        val counts = LibraryTab.entries.associateWith { t ->
            if (t == LibraryTab.LISTS) lists.size else all.count { inTab(it, t, today) }
        }
        val tabItems = all.filter { inTab(it, c.tab, today) }
        val genres = tabItems.flatMap { it.movie.genres }
            .distinctBy { it.id }
            .map { g -> genreNames[g.id]?.let { g.copy(name = it) } ?: g }
            .sortedBy { it.name }
        var items = tabItems
        if (c.genre != null) items = items.filter { m -> m.movie.genres.any { it.id == c.genre } }
        if (c.query.isNotBlank()) {
            val q = c.query.trim().lowercase()
            items = items.filter { it.movie.title.lowercase().contains(q) || it.movie.originalTitle.lowercase().contains(q) }
        }
        items = if (c.tab == LibraryTab.UPCOMING) {
            items.sortedBy { it.movie.effectiveReleaseDate()?.toEpochDay() ?: Long.MAX_VALUE }
        } else {
            sort(items, c.sort, c.tab)
        }
        return LibraryUiState(
            controls = c,
            items = items,
            counts = counts,
            lists = lists,
            moviesById = all.associate { it.movie.id to it.movie },
            genres = genres,
            genreNames = genreNames,
            totalMinutes = items.sumOf { it.movie.runtime.toLong() },
            grid = grid,
            loaded = true,
        )
    }

    private fun sort(items: List<LibraryMovie>, sort: LibrarySort, tab: LibraryTab): List<LibraryMovie> = when (sort) {
        LibrarySort.RECENT -> items.sortedByDescending { recentKey(it, tab) }
        LibrarySort.TITLE -> items.sortedBy { it.movie.title.lowercase() }
        LibrarySort.RELEASE_NEW -> items.sortedByDescending { it.movie.releaseDate.orEmpty() }
        LibrarySort.RELEASE_OLD -> items.sortedBy { it.movie.releaseDate?.takeIf { d -> d.isNotBlank() } ?: "9999" }
        LibrarySort.USER_RATING -> items.sortedWith(compareByDescending<LibraryMovie> { it.movie.userRating ?: 0 }.thenByDescending { it.movie.voteAverage })
        LibrarySort.IMDB_RATING -> items.sortedByDescending { it.imdb ?: -1.0 }
        LibrarySort.METASCORE -> items.sortedByDescending { it.metascore ?: -1 }
        LibrarySort.TMDB_RATING -> items.sortedByDescending { it.movie.voteAverage }
        LibrarySort.RUNTIME_LONG -> items.sortedByDescending { it.movie.runtime }
        LibrarySort.RUNTIME_SHORT -> items.sortedBy { if (it.movie.runtime > 0) it.movie.runtime else Int.MAX_VALUE }
        LibrarySort.REWATCHED -> items.sortedWith(compareByDescending<LibraryMovie> { it.watchCount }.thenByDescending { it.lastWatchedAt ?: 0L })
    }

    private fun recentKey(m: LibraryMovie, tab: LibraryTab): Long = when (tab) {
        LibraryTab.WATCHED -> m.lastWatchedAt ?: 0L
        LibraryTab.WATCHLIST, LibraryTab.UPCOMING -> m.movie.watchlistAddedAt ?: 0L
        else -> maxOf(m.lastWatchedAt ?: 0L, m.movie.ratedAt ?: 0L, m.movie.watchlistAddedAt ?: 0L, m.movie.updatedAt)
    }
}

@Composable
fun LibraryScreen() {
    val vm = appViewModel { LibraryViewModel(it.library, it.settings, it.movies) }
    val state by vm.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    var showRandom by remember { mutableStateOf(false) }
    var showNewList by remember { mutableStateOf(false) }
    val c = state.controls

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(str(R.string.library), fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = {
                            showSearch = !showSearch
                            if (!showSearch) vm.setQuery("")
                        }) { Icon(if (showSearch) Icons.Filled.Close else Icons.Filled.Search, contentDescription = str(R.string.search_library)) }
                        if (c.tab != LibraryTab.LISTS && c.tab != LibraryTab.UPCOMING) {
                            Box {
                                IconButton(onClick = { sortMenu = true }) { Icon(Icons.Filled.SwapVert, contentDescription = str(R.string.sort)) }
                                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                                    vm.sortsFor(c.tab).forEach { s ->
                                        DropdownMenuItem(
                                            text = { Text(s.label) },
                                            onClick = {
                                                vm.setSort(s)
                                                sortMenu = false
                                            },
                                            leadingIcon = if (s == c.sort) { { Icon(Icons.Filled.Check, contentDescription = null) } } else null,
                                        )
                                    }
                                }
                            }
                        }
                        if (c.tab != LibraryTab.LISTS && c.tab != LibraryTab.UPCOMING) {
                            IconButton(onClick = { vm.toggleGrid() }) {
                                Icon(if (state.grid) Icons.Filled.ViewAgenda else Icons.Filled.GridView, contentDescription = str(R.string.toggle_grid_list))
                            }
                        }
                        IconButton(onClick = { nav.history() }) { Icon(Icons.Filled.History, contentDescription = str(R.string.diary)) }
                    },
                )
                ScrollableTabRow(selectedTabIndex = c.tab.ordinal, edgePadding = 12.dp) {
                    LibraryTab.entries.forEach { t ->
                        Tab(
                            selected = t == c.tab,
                            onClick = { vm.setTab(t) },
                            text = { Text("${t.title} · ${state.counts[t] ?: 0}") },
                        )
                    }
                }
                if (showSearch) {
                    OutlinedTextField(
                        value = c.query,
                        onValueChange = { vm.setQuery(it) },
                        placeholder = { Text(str(R.string.search_tab)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
                if (c.tab != LibraryTab.LISTS && state.genres.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(selected = c.genre == null, onClick = { vm.setGenre(null) }, label = { Text(str(R.string.all)) })
                        }
                        items(state.genres, key = { it.id }) { g ->
                            FilterChip(
                                selected = c.genre == g.id,
                                onClick = { vm.setGenre(if (c.genre == g.id) null else g.id) },
                                label = { Text(g.name) },
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (c.tab == LibraryTab.WATCHLIST && state.items.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showRandom = true },
                    icon = { Icon(Icons.Filled.Casino, contentDescription = null) },
                    text = { Text(str(R.string.pick_me)) },
                )
            } else if (c.tab == LibraryTab.LISTS) {
                FloatingActionButton(onClick = { showNewList = true }) { Icon(Icons.Filled.Add, contentDescription = str(R.string.new_list)) }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            !state.loaded -> LoadingBox(modifier)
            c.tab == LibraryTab.LISTS -> ListsTab(state, modifier, onOpen = { nav.list(it) })
            state.items.isEmpty() -> EmptyState(c, modifier)
            c.tab == LibraryTab.UPCOMING -> UpcomingList(state.items, state.genreNames, modifier) { nav.movie(it) }
            state.grid -> LibraryGrid(state, modifier) { nav.movie(it) }
            else -> LibraryList(state, modifier) { nav.movie(it) }
        }
    }

    if (showRandom) RandomPickDialog(vm, state.genreNames, onDismiss = { showRandom = false }, onOpen = { nav.movie(it) })
    if (showNewList) {
        NewListDialog(
            onDismiss = { showNewList = false },
            onCreate = { name, desc ->
                vm.createList(name, desc)
                showNewList = false
            },
        )
    }
}

@Composable
private fun EmptyState(c: LibraryControls, modifier: Modifier) {
    if (c.query.isNotBlank() || c.genre != null) {
        EmptyBox(Icons.Filled.SearchOff, str(R.string.nothing_found), str(R.string.no_movie_tab_matches_filter), modifier)
        return
    }
    when (c.tab) {
        LibraryTab.WATCHED -> EmptyBox(Icons.Filled.Movie, str(R.string.no_watched_movies_yet), str(R.string.open_movie_tap_watched_import), modifier)
        LibraryTab.WATCHLIST -> EmptyBox(Icons.Filled.Bookmark, str(R.string.list_empty), str(R.string.add_movies_you_want_see), modifier)
        LibraryTab.FAVORITES -> EmptyBox(Icons.Filled.Favorite, str(R.string.no_favorites), str(R.string.mark_movies_you_love_most), modifier)
        LibraryTab.UPCOMING -> EmptyBox(Icons.Filled.Event, str(R.string.nothing_coming_up), str(R.string.unreleased_movies_from_list_show), modifier)
        LibraryTab.LISTS -> Unit
    }
}

private fun subtitleFor(m: LibraryMovie, tab: LibraryTab): String {
    val parts = mutableListOf<String>()
    when (tab) {
        LibraryTab.WATCHED -> {
            m.lastWatchedAt?.let { parts += Fmt.shortDate(Fmt.toLocalDate(it)) }
            if (m.watchCount > 1) parts += "${m.watchCount}×"
        }
        else -> {
            Fmt.year(m.movie.releaseDate)?.let { parts += it }
            Fmt.runtime(m.movie.runtime).takeIf { it.isNotBlank() }?.let { parts += it }
        }
    }
    m.imdb?.let { parts += "IMDb ${Fmt.score(it)}" }
    m.metascore?.let { parts += "MC $it" }
    return parts.joinToString(" · ")
}

@Composable
private fun LibraryGrid(state: LibraryUiState, modifier: Modifier, onOpen: (Int) -> Unit) {
    val tab = state.controls.tab
    LazyVerticalGrid(
        columns = GridCells.Adaptive(106.dp),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier,
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { SummaryLine(state) }
        items(state.items, key = { it.movie.id }, contentType = { "poster" }) { m ->
            PosterCard(
                movie = m.movie.toCard(),
                status = m.status(),
                onClick = { onOpen(m.movie.id) },
                subtitle = subtitleFor(m, tab),
            )
        }
    }
}

@Composable
private fun LibraryList(state: LibraryUiState, modifier: Modifier, onOpen: (Int) -> Unit) {
    val tab = state.controls.tab
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 96.dp)) {
        item { SummaryLine(state) }
        items(state.items, key = { it.movie.id }, contentType = { "row" }) { m ->
            MovieListRow(
                movie = m.movie.toCard(),
                status = m.status(),
                onClick = { onOpen(m.movie.id) },
                subtitle = subtitleFor(m, tab),
                supporting = m.movie.genres.take(3).joinToString { state.genreNames[it.id] ?: it.name },
            )
        }
    }
}

@Composable
private fun SummaryLine(state: LibraryUiState) {
    val n = state.items.size
    Text(
        str(R.string.combined_runtime, pl(R.plurals.movies, n), Fmt.durationVerbose(state.totalMinutes)),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

@Composable
private fun UpcomingList(items: List<LibraryMovie>, genreNames: Map<Int, String>, modifier: Modifier, onOpen: (Int) -> Unit) {
    val today = LocalDate.now()
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 96.dp)) {
        items(items, key = { it.movie.id }) { m ->
            val date = m.movie.effectiveReleaseDate()
            val subtitle = if (date == null) str(R.string.no_release_date_yet) else str(R.string.releases_2, Fmt.date(date), Fmt.relativeDays(date, today))
            MovieListRow(
                movie = m.movie.toCard(),
                status = m.status(),
                onClick = { onOpen(m.movie.id) },
                subtitle = subtitle,
                supporting = m.movie.genres.take(3).joinToString { genreNames[it.id] ?: it.name },
            )
        }
    }
}

@Composable
private fun ListsTab(state: LibraryUiState, modifier: Modifier, onOpen: (Long) -> Unit) {
    if (state.lists.isEmpty()) {
        EmptyBox(Icons.Filled.Bookmarks, str(R.string.no_lists), str(R.string.create_lists_like_nolan_marathon), modifier)
        return
    }
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 96.dp)) {
        items(state.lists, key = { it.list.id }) { summary ->
            val movies = summary.movieIds.mapNotNull { state.moviesById[it] }
            ListItem(
                headlineContent = { Text(summary.list.name, fontWeight = FontWeight.SemiBold) },
                supportingContent = {
                    Text(
                        buildString {
                            append(pl(R.plurals.movies, summary.movieIds.size))
                            if (summary.list.description.isNotBlank()) append(" · ${summary.list.description}")
                        },
                        maxLines = 2,
                    )
                },
                leadingContent = { StackedPosters(movies.take(3)) },
                modifier = Modifier.clickable { onOpen(summary.list.id) },
            )
        }
    }
}

@Composable
private fun StackedPosters(movies: List<MovieEntity>) {
    Box(Modifier.width(84.dp).height(72.dp)) {
        if (movies.isEmpty()) {
            PosterImage(null, Modifier.width(48.dp).aspectRatio(2f / 3f), shape = RoundedCornerShape(6.dp))
        }
        movies.reversed().forEachIndexed { index, m ->
            val offset = (movies.size - 1 - index) * 16
            PosterImage(
                m.posterPath,
                Modifier.offset(x = offset.dp).width(48.dp).aspectRatio(2f / 3f),
                size = "w185",
                shape = RoundedCornerShape(6.dp),
            )
        }
    }
}

@Composable
private fun RandomPickDialog(vm: LibraryViewModel, genreNames: Map<Int, String>, onDismiss: () -> Unit, onOpen: (Int) -> Unit) {
    var maxRuntime by remember { mutableStateOf<Int?>(null) }
    var pick by remember { mutableStateOf(vm.randomPick(null)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Casino, contentDescription = null) },
        title = { Text(str(R.string.what_watch_today)) },
        text = {
            Column {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(null to str(R.string.any), 100 to str(R.string.up_1h40), 120 to str(R.string.up_2h), 150 to str(R.string.up_2h30)).forEach { (v, label) ->
                        FilterChip(
                            selected = maxRuntime == v,
                            onClick = {
                                maxRuntime = v
                                pick = vm.randomPick(v)
                            },
                            label = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                val p = pick
                if (p == null) {
                    Text(str(R.string.no_released_movie_from_list))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PosterImage(p.movie.posterPath, Modifier.width(80.dp).aspectRatio(2f / 3f))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(p.movie.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                listOfNotNull(
                                    Fmt.year(p.movie.releaseDate),
                                    Fmt.runtime(p.movie.runtime).ifBlank { null },
                                    p.imdb?.let { "IMDb ${Fmt.score(it)}" } ?: p.movie.voteAverage.takeIf { it > 0 }?.let { "★ ${Fmt.score(it)}" },
                                    p.metascore?.let { "MC $it" },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                p.movie.genres.take(3).joinToString { genreNames[it.id] ?: it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = pick != null,
                onClick = {
                    pick?.let { onOpen(it.movie.id) }
                    onDismiss()
                },
            ) { Text(str(R.string.see_movie)) }
        },
        dismissButton = { TextButton(onClick = { pick = vm.randomPick(maxRuntime) }) { Text(str(R.string.pick_again)) } },
    )
}

@Composable
fun NewListDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
    initialName: String = "",
    initialDescription: String = "",
    title: String = str(R.string.new_list),
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(str(R.string.name)) }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(str(R.string.description_optional)) })
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onCreate(name.trim(), description.trim()) }) { Text(str(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(str(R.string.cancel)) } },
    )
}
