// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.pernambucopirate.reelio.ui.screens.collection

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieCard
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.MovieStatus
import io.github.pernambucopirate.reelio.data.toCard
import io.github.pernambucopirate.reelio.ui.Async
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.BackButton
import io.github.pernambucopirate.reelio.ui.components.ErrorBox
import io.github.pernambucopirate.reelio.ui.components.LoadingBox
import io.github.pernambucopirate.reelio.ui.components.MovieListRow
import io.github.pernambucopirate.reelio.ui.components.ratingsText
import io.github.pernambucopirate.reelio.util.Fmt
import io.github.pernambucopirate.reelio.util.TmdbImages
import io.github.pernambucopirate.reelio.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class CollectionUi(
    val id: Int,
    val name: String,
    val overview: String,
    val backdropPath: String?,
    val parts: List<MovieCard>,
)

class CollectionViewModel(
    private val collectionId: Int,
    private val movies: MovieRepository,
    private val library: LibraryRepository,
) : ViewModel() {
    private val _data = MutableStateFlow<Async<CollectionUi>>(Async.Loading)
    val data: StateFlow<Async<CollectionUi>> = _data.asStateFlow()
    val status: StateFlow<Map<Int, MovieStatus>> =
        library.statusMap.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _data.value = Async.Loading
            _data.value = try {
                val c = movies.collection(collectionId)
                Async.Success(
                    CollectionUi(
                        id = c.id,
                        name = c.name,
                        overview = c.overview,
                        backdropPath = c.backdropPath ?: c.posterPath,
                        parts = c.parts.map { it.toCard() }
                            .distinctBy { it.id }
                            .sortedBy { it.releaseDate ?: "9999" },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Async.Failure(e.toUserMessage())
            }
        }
    }

    /** Adiciona à lista os filmes já lançados que você ainda não viu. */
    fun addMissingToWatchlist(parts: List<MovieCard>, status: Map<Int, MovieStatus>) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val missing = parts.filter { m ->
                val s = status[m.id]
                s?.watched != true && s?.inWatchlist != true &&
                    (Fmt.parseDate(m.releaseDate)?.let { !it.isAfter(today) } ?: false)
            }
            var added = 0
            missing.forEach { m -> if (runCatching { library.setWatchlist(m.id, true) }.isSuccess) added++ }
            _messages.emit(if (added == 0) str(R.string.nothing_add_you_ve_already) else pl(R.plurals.movies_added_watchlist, added))
        }
    }
}

@Composable
fun CollectionScreen(collectionId: Int) {
    val vm = appViewModel { CollectionViewModel(collectionId, it.movies, it.library) }
    val data by vm.data.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text((data as? Async.Success)?.data?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton() },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when (val d = data) {
            is Async.Loading -> LoadingBox(Modifier.padding(padding))
            is Async.Failure -> ErrorBox(d.message, onRetry = { vm.load() }, modifier = Modifier.padding(padding))
            is Async.Success -> {
                val c = d.data
                val watched = c.parts.count { status[it.id]?.watched == true }
                val totalRuntimeHint = c.parts.size
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
                ) {
                    item {
                        Box(Modifier.fillMaxWidth().height(190.dp)) {
                            AsyncImage(
                                model = TmdbImages.url(c.backdropPath, "w1280"),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to MaterialTheme.colorScheme.background)),
                            )
                        }
                    }
                    item {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Text(c.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            if (c.overview.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(c.overview, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                pl(R.plurals.watched_x_of_y, totalRuntimeHint, Fmt.number(watched)),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { if (c.parts.isEmpty()) 0f else watched / c.parts.size.toFloat() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(12.dp))
                            FilledTonalButton(onClick = { vm.addMissingToWatchlist(c.parts, status) }) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(str(R.string.add_missing_ones_watchlist))
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    items(c.parts, key = { it.id }) { m ->
                        MovieListRow(
                            movie = m,
                            status = status[m.id],
                            onClick = { nav.movie(m.id) },
                            subtitle = listOfNotNull(
                                Fmt.parseDate(m.releaseDate)?.let { Fmt.date(it) } ?: str(R.string.no_date),
                                ratingsText(status[m.id], m.voteAverage),
                            ).joinToString(" · "),
                        )
                    }
                }
            }
        }
    }
}
