// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package io.github.pernambucopirate.reelio.ui.screens.history

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.local.MovieEntity
import io.github.pernambucopirate.reelio.data.local.WatchEntity
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.BackButton
import io.github.pernambucopirate.reelio.ui.components.EmptyBox
import io.github.pernambucopirate.reelio.ui.components.PosterImage
import io.github.pernambucopirate.reelio.util.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class HistoryEntry(
    val watch: WatchEntity,
    val movie: MovieEntity,
    val date: LocalDate,
    val rewatch: Boolean,
)

/** [month] null = exibições sem data. */
data class HistoryGroup(val month: YearMonth?, val entries: List<HistoryEntry>) {
    val minutes: Long get() = entries.sumOf { it.movie.runtime.toLong() }
}

data class HistoryState(
    val loaded: Boolean = false,
    val years: List<Int> = emptyList(),
    val year: Int? = null,
    val groups: List<HistoryGroup> = emptyList(),
    val total: Int = 0,
)

class HistoryViewModel(private val library: LibraryRepository) : ViewModel() {
    private val year = MutableStateFlow<Int?>(null)

    val state: StateFlow<HistoryState> = combine(library.watches, library.movies, year) { watches, movies, y ->
        val byId = movies.associateBy { it.id }
        // Primeira exibição de cada filme = não é reassistido.
        val firstWatchId = watches.groupBy { it.movieId }.mapValues { (_, ws) -> ws.minByOrNull { it.watchedAt }?.id }
        val entries = watches.mapNotNull { w ->
            val m = byId[w.movieId] ?: return@mapNotNull null
            HistoryEntry(w, m, Fmt.toLocalDate(w.watchedAt), rewatch = firstWatchId[w.movieId] != w.id)
        }
        val datedEntries = entries.filter { !it.watch.dateUnknown }
        val undated = entries.filter { it.watch.dateUnknown }
        val years = datedEntries.map { it.date.year }.distinct().sortedDescending()
        val filtered = if (y == null) datedEntries else datedEntries.filter { it.date.year == y }
        val groups = filtered.sortedByDescending { it.watch.watchedAt }
            .groupBy { YearMonth.from(it.date) }
            .map { (ym, list) -> HistoryGroup(ym, list) } +
            if (y == null && undated.isNotEmpty()) listOf(HistoryGroup(null, undated.sortedBy { it.movie.title })) else emptyList()
        HistoryState(loaded = true, years = years, year = y, groups = groups, total = groups.sumOf { it.entries.size })
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryState())

    fun setYear(y: Int?) {
        year.value = y
    }

    fun remove(watchId: Long) {
        viewModelScope.launch { library.removeWatch(watchId) }
    }
}

@Composable
fun HistoryScreen() {
    val vm = appViewModel { HistoryViewModel(it.library) }
    val state by vm.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    var toDelete by remember { mutableStateOf<HistoryEntry?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(str(R.string.diary))
                        if (state.loaded) {
                            Text(
                                pl(R.plurals.watches, state.total),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = { BackButton() },
            )
        },
    ) { padding ->
        if (state.loaded && state.groups.isEmpty() && state.year == null) {
            EmptyBox(Icons.Filled.CalendarMonth, str(R.string.diary_empty), str(R.string.every_movie_you_mark_as), Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            if (state.years.size > 1) {
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(selected = state.year == null, onClick = { vm.setYear(null) }, label = { Text(str(R.string.all)) }) }
                        items(state.years) { y ->
                            FilterChip(selected = state.year == y, onClick = { vm.setYear(y) }, label = { Text(y.toString()) })
                        }
                    }
                }
            }
            state.groups.forEach { group ->
                stickyHeader(key = "h-${group.month ?: "sem-data"}") {
                    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                group.month?.let { Fmt.monthYear(it) } ?: str(R.string.no_date),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${pl(R.plurals.movies, group.entries.size)} · ${Fmt.hours(group.minutes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(group.entries, key = { "w-${it.watch.id}" }, contentType = { "diary" }) { e ->
                    DiaryRow(e, onClick = { nav.movie(e.movie.id) }, onLongClick = { toDelete = e })
                }
            }
        }
    }

    toDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(str(R.string.remove_watch_2)) },
            text = { Text(if (e.watch.dateUnknown) str(R.string.no_date_2, e.movie.title) else str(R.string.on, e.movie.title, Fmt.date(e.date))) },
            confirmButton = {
                TextButton(onClick = {
                    vm.remove(e.watch.id)
                    toDelete = null
                }) { Text(str(R.string.remove)) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(str(R.string.cancel)) } },
        )
    }
}

@Composable
private fun DiaryRow(e: HistoryEntry, onClick: () -> Unit, onLongClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (e.watch.dateUnknown) {
                Text("?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            } else {
                Text(e.date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(Fmt.weekdayShort(e.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.width(10.dp))
        PosterImage(e.movie.posterPath, Modifier.width(46.dp).aspectRatio(2f / 3f), size = "w185")
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.movie.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(Fmt.year(e.movie.releaseDate), Fmt.runtime(e.movie.runtime).ifBlank { null }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            e.movie.userRating?.let {
                Text("★ $it/10", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
            }
        }
        if (e.rewatch) {
            Icon(Icons.Filled.Replay, contentDescription = str(R.string.rewatched), tint = MaterialTheme.colorScheme.primary)
        }
    }
}
