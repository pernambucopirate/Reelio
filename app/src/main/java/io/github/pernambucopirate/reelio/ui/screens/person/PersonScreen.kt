// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package io.github.pernambucopirate.reelio.ui.screens.person

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.MovieStatus
import io.github.pernambucopirate.reelio.data.PersonCredit
import io.github.pernambucopirate.reelio.data.PersonUi
import io.github.pernambucopirate.reelio.data.toUi
import io.github.pernambucopirate.reelio.ui.Async
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.BackButton
import io.github.pernambucopirate.reelio.ui.components.ErrorBox
import io.github.pernambucopirate.reelio.ui.components.LoadingBox
import io.github.pernambucopirate.reelio.ui.components.PosterCard
import io.github.pernambucopirate.reelio.ui.components.ProfileImage
import io.github.pernambucopirate.reelio.ui.safeOpen
import io.github.pernambucopirate.reelio.util.Fmt
import io.github.pernambucopirate.reelio.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CreditSort(val label: String) { NEWEST(str(R.string.most_recent)), POPULAR(str(R.string.most_popular)), RATING(str(R.string.highest_rated)), OLDEST(str(R.string.oldest)) }
enum class CreditFilter(val label: String) { ALL(str(R.string.all)), WATCHED(str(R.string.seen_2)), UNWATCHED(str(R.string.not_seen)) }

data class PersonState(
    val person: Async<PersonUi> = Async.Loading,
    val tab: Int = 0,
    val sort: CreditSort = CreditSort.NEWEST,
    val filter: CreditFilter = CreditFilter.ALL,
)

class PersonViewModel(private val personId: Int, private val movies: MovieRepository, library: LibraryRepository) : ViewModel() {
    private val _state = MutableStateFlow(PersonState())
    val state: StateFlow<PersonState> = _state.asStateFlow()
    val status: StateFlow<Map<Int, MovieStatus>> =
        library.statusMap.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(person = Async.Loading) }
            try {
                val p = movies.person(personId).toUi()
                val tab = if (p.acting.isEmpty() || (p.department != str(R.string.acting) && p.crew.isNotEmpty())) 1 else 0
                _state.update { it.copy(person = Async.Success(p), tab = tab) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(person = Async.Failure(e.toUserMessage())) }
            }
        }
    }

    fun setTab(tab: Int) = _state.update { it.copy(tab = tab) }
    fun setSort(sort: CreditSort) = _state.update { it.copy(sort = sort) }
    fun setFilter(filter: CreditFilter) = _state.update { it.copy(filter = filter) }
}

@Composable
fun PersonScreen(personId: Int) {
    val vm = appViewModel { PersonViewModel(personId, it.movies, it.library) }
    val state by vm.state.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text((state.person as? Async.Success)?.data?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton() },
                actions = {
                    IconButton(onClick = { uriHandler.safeOpen("https://www.themoviedb.org/person/$personId") }) {
                        Icon(Icons.Filled.Link, contentDescription = str(R.string.open_tmdb))
                    }
                },
            )
        },
    ) { padding ->
        when (val p = state.person) {
            is Async.Loading -> LoadingBox(Modifier.padding(padding))
            is Async.Failure -> ErrorBox(p.message, onRetry = { vm.load() }, modifier = Modifier.padding(padding))
            is Async.Success -> PersonContent(p.data, state, status, vm, padding)
        }
    }
}

@Composable
private fun PersonContent(
    person: PersonUi,
    state: PersonState,
    status: Map<Int, MovieStatus>,
    vm: PersonViewModel,
    padding: PaddingValues,
) {
    val nav = LocalNavigator.current
    val credits = if (state.tab == 0) person.acting else person.crew
    val shown = remember(credits, state.sort, state.filter, status) {
        credits
            .filter { c ->
                when (state.filter) {
                    CreditFilter.ALL -> true
                    CreditFilter.WATCHED -> status[c.movie.id]?.watched == true
                    CreditFilter.UNWATCHED -> status[c.movie.id]?.watched != true
                }
            }
            .let { list -> sortCredits(list, state.sort) }
    }
    val allIds = remember(person) { (person.acting + person.crew).map { it.movie.id }.distinct() }
    val watchedIds = allIds.filter { status[it]?.watched == true }
    val ratings = watchedIds.mapNotNull { status[it]?.rating }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(104.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { PersonHeader(person) }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        pl(R.plurals.watched_x_of_y, allIds.size, Fmt.number(watchedIds.size)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (allIds.isEmpty()) 0f else watchedIds.size / allIds.size.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (ratings.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            str(R.string.average_rating_person_s_movies, Fmt.decimal1(ratings.average())),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
        if (person.knownFor.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text(str(R.string.known), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(person.knownFor, key = { it.id }) { m ->
                            PosterCard(m, status[m.id], onClick = { nav.movie(m.id) }, modifier = Modifier.width(100.dp))
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                TabRow(selectedTabIndex = state.tab) {
                    Tab(selected = state.tab == 0, onClick = { vm.setTab(0) }, text = { Text(str(R.string.acting_2, person.acting.size)) })
                    Tab(selected = state.tab == 1, onClick = { vm.setTab(1) }, text = { Text(str(R.string.crew_2, person.crew.size)) })
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CreditSort.entries.forEach { s ->
                        FilterChip(selected = state.sort == s, onClick = { vm.setSort(s) }, label = { Text(s.label) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CreditFilter.entries.forEach { f ->
                        FilterChip(selected = state.filter == f, onClick = { vm.setFilter(f) }, label = { Text(f.label) })
                    }
                }
            }
        }
        items(shown, key = { it.movie.id }, contentType = { "poster" }) { c ->
            PosterCard(
                movie = c.movie,
                status = status[c.movie.id],
                onClick = { nav.movie(c.movie.id) },
                subtitle = listOfNotNull(c.movie.year, c.role.ifBlank { null }).joinToString(" · "),
            )
        }
        if (shown.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(str(R.string.nothing_here_filter), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

private fun sortCredits(list: List<PersonCredit>, sort: CreditSort): List<PersonCredit> = when (sort) {
    CreditSort.NEWEST -> list.sortedByDescending { it.movie.releaseDate ?: "9999-99-99" }
    CreditSort.OLDEST -> list.sortedBy { it.movie.releaseDate ?: "9999-99-99" }
    CreditSort.POPULAR -> list.sortedByDescending { it.voteCount }
    CreditSort.RATING -> list.filter { it.voteCount >= 20 }.sortedByDescending { it.movie.voteAverage } +
        list.filter { it.voteCount < 20 }
}

@Composable
private fun PersonHeader(person: PersonUi) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Row {
            ProfileImage(person.profilePath, Modifier.width(110.dp).aspectRatio(2f / 3f), shape = RoundedCornerShape(12.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(person.department, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                person.birthday?.let { b ->
                    val age = Fmt.age(b, person.deathday ?: java.time.LocalDate.now())
                    Text(
                        str(R.string.born, Fmt.date(b)) + if (person.deathday == null) " (" + pl(R.plurals.years_old, age) + ")" else "",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                person.deathday?.let { d ->
                    Text(str(R.string.died, Fmt.date(d)) + (person.birthday?.let { " (" + pl(R.plurals.years_old, Fmt.age(it, d)) + ")" } ?: ""), style = MaterialTheme.typography.bodySmall)
                }
                person.placeOfBirth?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        if (person.biography.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.clickable { expanded = !expanded }) {
                Text(
                    person.biography,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expanded) Int.MAX_VALUE else 6,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!expanded && person.biography.length > 300) {
                    Text(str(R.string.read_more), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
