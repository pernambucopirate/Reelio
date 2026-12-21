// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.pernambucopirate.reelio.ui.screens.lists

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.data.LibraryMovie
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.local.UserListEntity
import io.github.pernambucopirate.reelio.data.settings.SettingsRepository
import io.github.pernambucopirate.reelio.data.toCard
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.BackButton
import io.github.pernambucopirate.reelio.ui.components.EmptyBox
import io.github.pernambucopirate.reelio.ui.components.LoadingBox
import io.github.pernambucopirate.reelio.ui.components.MovieListRow
import io.github.pernambucopirate.reelio.ui.screens.library.NewListDialog
import io.github.pernambucopirate.reelio.util.Fmt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ListSort(val label: String) {
    ADDED(str(R.string.recently_added)),
    TITLE(str(R.string.title)),
    RELEASE(str(R.string.release_date_2)),
    RATING(str(R.string.rating)),
    TMDB(str(R.string.tmdb_rating_2)),
}

data class ListDetailState(
    val loaded: Boolean = false,
    val list: UserListEntity? = null,
    val items: List<LibraryMovie> = emptyList(),
    val sort: ListSort = ListSort.ADDED,
    val genreNames: Map<Int, String> = emptyMap(),
)

class ListDetailViewModel(
    private val listId: Long,
    private val library: LibraryRepository,
    private val movies: MovieRepository,
    settings: SettingsRepository,
    private val appScope: CoroutineScope,
) : ViewModel() {
    private val sort = MutableStateFlow(ListSort.ADDED)

    val state: StateFlow<ListDetailState> = combine(
        library.observeList(listId),
        library.lists,
        library.library,
        sort,
        movies.genreNames,
    ) { list, lists, all, s, genreNames ->
        val ids = lists.firstOrNull { it.list.id == listId }?.movieIds.orEmpty()
        val byId = all.associateBy { it.movie.id }
        val movies = ids.mapNotNull { byId[it] }
        val sorted = when (s) {
            ListSort.ADDED -> movies
            ListSort.TITLE -> movies.sortedBy { it.movie.title.lowercase() }
            ListSort.RELEASE -> movies.sortedBy { it.movie.releaseDate ?: "9999" }
            ListSort.RATING -> movies.sortedByDescending { it.movie.userRating ?: 0 }
            ListSort.TMDB -> movies.sortedByDescending { it.movie.voteAverage }
        }
        ListDetailState(loaded = true, list = list, items = sorted, sort = s, genreNames = genreNames)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListDetailState())

    init {
        viewModelScope.launch {
            settings.settings.map { it.language }.distinctUntilChanged().collect {
                movies.ensureGenresLoaded()
            }
        }
    }

    fun setSort(s: ListSort) {
        sort.value = s
    }

    fun remove(movieId: Int) {
        viewModelScope.launch { library.setInList(listId, movieId, false) }
    }

    fun rename(name: String, description: String) {
        viewModelScope.launch { library.updateList(listId, name, description) }
    }

    /** Roda no escopo do app porque a tela fecha logo em seguida. */
    fun delete() {
        appScope.launch { library.deleteList(listId) }
    }
}

@Composable
fun ListDetailScreen(listId: Long) {
    val vm = appViewModel { ListDetailViewModel(listId, it.library, it.movies, it.settings, it.appScope) }
    val state by vm.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.list?.name ?: str(R.string.list), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton() },
                actions = {
                    if (state.list != null) {
                        IconButton(onClick = { showEdit = true }) { Icon(Icons.Filled.Edit, contentDescription = str(R.string.edit_list)) }
                        IconButton(onClick = { showDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = str(R.string.delete_list)) }
                    }
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            !state.loaded -> LoadingBox(modifier)
            state.list == null -> EmptyBox(Icons.Filled.Bookmarks, str(R.string.list_not_found), str(R.string.may_have_been_deleted), modifier)
            else -> {
                val list = state.list!!
                val watched = state.items.count { it.watched }
                val minutes = state.items.sumOf { it.movie.runtime.toLong() }
                LazyColumn(modifier, contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        Card(Modifier.fillMaxWidth().padding(16.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (list.description.isNotBlank()) Text(list.description, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${pl(R.plurals.movies, state.items.size)} · ${Fmt.durationVerbose(minutes)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(str(R.string.you_ve_watched, watched, state.items.size), style = MaterialTheme.typography.bodySmall)
                                LinearProgressIndicator(
                                    progress = { if (state.items.isEmpty()) 0f else watched / state.items.size.toFloat() },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ListSort.entries) { s ->
                                FilterChip(selected = state.sort == s, onClick = { vm.setSort(s) }, label = { Text(s.label) })
                            }
                        }
                    }
                    if (state.items.isEmpty()) {
                        item {
                            Text(
                                str(R.string.empty_list_open_movie_tap),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                    items(state.items, key = { it.movie.id }) { m ->
                        MovieListRow(
                            movie = m.movie.toCard(),
                            status = m.status(),
                            onClick = { nav.movie(m.movie.id) },
                            supporting = m.movie.genres.take(3).joinToString { state.genreNames[it.id] ?: it.name },
                            trailing = {
                                IconButton(onClick = { vm.remove(m.movie.id) }) {
                                    Icon(Icons.Filled.RemoveCircleOutline, contentDescription = str(R.string.remove_from_list))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    val list = state.list
    if (showEdit && list != null) {
        NewListDialog(
            title = str(R.string.edit_list),
            initialName = list.name,
            initialDescription = list.description,
            onDismiss = { showEdit = false },
            onCreate = { name, desc ->
                vm.rename(name, desc)
                showEdit = false
            },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(str(R.string.delete_list_2)) },
            text = { Text(str(R.string.movies_stay_library_only_list)) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.delete()
                    nav.back()
                }) { Text(str(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text(str(R.string.cancel)) } },
        )
    }
}
