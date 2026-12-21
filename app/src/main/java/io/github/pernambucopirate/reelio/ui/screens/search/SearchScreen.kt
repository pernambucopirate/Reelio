// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.ui.screens.search

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieCard
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.MovieStatus
import io.github.pernambucopirate.reelio.data.PersonCard
import io.github.pernambucopirate.reelio.data.departmentPt
import io.github.pernambucopirate.reelio.data.toCard
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.EmptyBox
import io.github.pernambucopirate.reelio.ui.components.MovieListRow
import io.github.pernambucopirate.reelio.ui.components.ProfileImage
import io.github.pernambucopirate.reelio.ui.components.QuickActionsSheet
import io.github.pernambucopirate.reelio.ui.components.SectionHeader
import io.github.pernambucopirate.reelio.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchState(
    val query: String = "",
    val movies: List<MovieCard> = emptyList(),
    val people: List<PersonCard> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val suggestions: List<MovieCard> = emptyList(),
    val moviePage: Int = 1,
    val movieTotalPages: Int = 1,
    val searchedQuery: String = "",
)

@OptIn(FlowPreview::class)
class SearchViewModel(private val movies: MovieRepository, library: LibraryRepository) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state.asStateFlow()
    val status: StateFlow<Map<Int, MovieStatus>> =
        library.statusMap.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val queryFlow = MutableStateFlow("")

    init {
        viewModelScope.launch {
            runCatching { movies.trending("week") }.onSuccess { r ->
                _state.update { it.copy(suggestions = r.results.map { m -> m.toCard() }.distinctBy { m -> m.id }) }
            }
        }
        viewModelScope.launch {
            queryFlow.debounce(350).map { it.trim() }.distinctUntilChanged().collectLatest { q -> search(q) }
        }
    }

    fun onQueryChange(q: String) {
        _state.update { it.copy(query = q) }
        queryFlow.value = q
    }

    /** "matrix 1999" busca só filmes de 1999. */
    private fun parse(q: String): Pair<String, Int?> {
        val last = q.substringAfterLast(' ', "")
        val year = last.toIntOrNull()
        return if (year != null && year in 1880..2100 && q.contains(' ')) {
            q.substringBeforeLast(' ').trim() to year
        } else {
            q to null
        }
    }

    private suspend fun search(q: String) {
        if (q.length < 2) {
            _state.update { it.copy(movies = emptyList(), people = emptyList(), loading = false, error = null, searchedQuery = "") }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        try {
            val (text, year) = parse(q)
            coroutineScope {
                val m = async { movies.searchMovies(text, 1, year) }
                val p = async { movies.searchPeople(text, 1) }
                val mr = m.await()
                val pr = p.await()
                _state.update {
                    it.copy(
                        movies = mr.results.map { x -> x.toCard() }.distinctBy { x -> x.id },
                        people = pr.results.map { x -> x.toCard() }.distinctBy { x -> x.id },
                        loading = false,
                        moviePage = 1,
                        movieTotalPages = mr.totalPages,
                        searchedQuery = q,
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(loading = false, error = e.toUserMessage()) }
        }
    }

    fun loadMoreMovies() {
        val s = _state.value
        if (s.loading || s.loadingMore || s.moviePage >= s.movieTotalPages || s.searchedQuery.isBlank()) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            try {
                val (text, year) = parse(s.searchedQuery)
                val next = s.moviePage + 1
                val r = movies.searchMovies(text, next, year)
                _state.update { st ->
                    if (st.searchedQuery != s.searchedQuery) st.copy(loadingMore = false) else st.copy(
                        movies = (st.movies + r.results.map { it.toCard() }).distinctBy { it.id },
                        moviePage = next,
                        loadingMore = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loadingMore = false) }
            }
        }
    }
}

@Composable
fun SearchScreen() {
    val vm = appViewModel { SearchViewModel(it.movies, it.library) }
    val state by vm.state.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val keyboard = LocalSoftwareKeyboardController.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var quick by remember { mutableStateOf<MovieCard?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(listState, tab, state.movies.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (tab == 0 && last >= state.movies.size - 5) vm.loadMoreMovies() }
    }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.statusBarsPadding()) {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = vm::onQueryChange,
                        placeholder = { Text(str(R.string.movies_actors_directors_e_g)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.query.isNotEmpty()) {
                                IconButton(onClick = { vm.onQueryChange("") }) { Icon(Icons.Filled.Close, contentDescription = str(R.string.clear)) }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    if (state.searchedQuery.isNotBlank()) {
                        TabRow(selectedTabIndex = tab) {
                            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(str(R.string.movies_2, state.movies.size)) })
                            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(str(R.string.people, state.people.size)) })
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 16.dp)
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> EmptyBox(Icons.Filled.SearchOff, str(R.string.search_failed), state.error.orEmpty(), Modifier.padding(padding))
            state.searchedQuery.isBlank() -> LazyColumn(contentPadding = contentPadding) {
                item { SectionHeader(str(R.string.trending_week_2)) }
                items(state.suggestions, key = { it.id }, contentType = { "row" }) { m ->
                    MovieListRow(m, status[m.id], onClick = { nav.movie(m.id) }, onLongClick = { quick = m })
                }
            }
            tab == 0 -> if (state.movies.isEmpty()) {
                EmptyBox(Icons.Filled.SearchOff, str(R.string.no_movies_found), str(R.string.try_another_title_original_title), Modifier.padding(padding))
            } else {
                LazyColumn(state = listState, contentPadding = contentPadding) {
                    items(state.movies, key = { it.id }, contentType = { "row" }) { m ->
                        MovieListRow(m, status[m.id], onClick = { nav.movie(m.id) }, onLongClick = { quick = m })
                    }
                    if (state.loadingMore) {
                        item { Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                    }
                }
            }
            else -> if (state.people.isEmpty()) {
                EmptyBox(Icons.Filled.PersonSearch, str(R.string.no_one_found), str(R.string.check_spelling_name), Modifier.padding(padding))
            } else {
                LazyColumn(contentPadding = contentPadding) {
                    items(state.people, key = { it.id }) { p -> PersonRow(p) { nav.person(p.id) } }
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
private fun PersonRow(person: PersonCard, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileImage(person.profilePath, Modifier.size(56.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(person.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(departmentPt(person.department), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            if (person.knownFor.isNotBlank()) {
                Text(
                    person.knownFor,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
