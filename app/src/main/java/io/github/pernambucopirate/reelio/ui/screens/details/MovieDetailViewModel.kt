// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.ui.screens.details

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.pernambucopirate.reelio.data.ListSummary
import io.github.pernambucopirate.reelio.data.MovieDetailsUi
import io.github.pernambucopirate.reelio.data.MovieStatus
import io.github.pernambucopirate.reelio.data.local.MovieEntity
import io.github.pernambucopirate.reelio.data.local.UserListEntity
import io.github.pernambucopirate.reelio.data.local.WatchEntity
import io.github.pernambucopirate.reelio.data.local.ExternalRatingEntity
import io.github.pernambucopirate.reelio.data.remote.MovieDetailsDto
import io.github.pernambucopirate.reelio.data.toDetailsUi
import io.github.pernambucopirate.reelio.data.toUi
import io.github.pernambucopirate.reelio.di.AppContainer
import io.github.pernambucopirate.reelio.ui.Async
import io.github.pernambucopirate.reelio.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val details: Async<MovieDetailsUi> = Async.Loading,
    val external: ExternalRatingEntity? = null,
    val hasOmdbKey: Boolean = false,
    val entity: MovieEntity? = null,
    val watches: List<WatchEntity> = emptyList(),
    val lists: List<UserListEntity> = emptyList(),
    val listIds: Set<Long> = emptySet(),
    val status: Map<Int, MovieStatus> = emptyMap(),
)

private data class UserPart(
    val entity: MovieEntity?,
    val watches: List<WatchEntity>,
    val lists: List<ListSummary>,
)

class MovieDetailViewModel(private val movieId: Int, private val container: AppContainer) : ViewModel() {
    private val library = container.library
    private val details = MutableStateFlow<Async<MovieDetailsUi>>(Async.Loading)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()
    private var lastDto: MovieDetailsDto? = null

    private val userPart = combine(
        library.observeMovie(movieId),
        library.observeWatches(movieId),
        library.lists,
    ) { entity, watches, lists -> UserPart(entity, watches, lists) }

    val state: StateFlow<DetailUiState> = combine(details, container.ratings.observe(movieId), userPart, library.statusMap) { d, ext, u, status ->
        DetailUiState(
            details = d,
            external = ext,
            hasOmdbKey = container.ratings.hasKey,
            entity = u.entity,
            watches = u.watches,
            lists = u.lists.map { it.list },
            listIds = u.lists.filter { movieId in it.movieIds }.map { it.list.id }.toSet(),
            status = status,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            details.value = Async.Loading
            try {
                val dto = container.movies.details(movieId)
                lastDto = dto
                val ui = dto.toUi(container.config.region)
                details.value = Async.Success(ui)
                // Se já está na biblioteca, aproveita para atualizar os metadados salvos.
                if (library.getMovie(movieId) != null) library.saveDetails(dto)
                loadExternal(ui.imdbId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val local = library.getMovie(movieId)
                details.value = if (local != null && local.detailsFetched) {
                    Async.Success(local.toDetailsUi())
                } else {
                    Async.Failure(e.toUserMessage())
                }
            }
        }
    }

    private fun loadExternal(imdbId: String?) {
        if (imdbId.isNullOrBlank() || !container.ratings.hasKey) return
        viewModelScope.launch { container.ratings.refreshIfNeeded(movieId, imdbId) }
    }

    private suspend fun ensureSaved() {
        val dto = lastDto ?: return
        if (library.getMovie(movieId)?.detailsFetched != true) library.saveDetails(dto)
    }

    private fun act(message: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                ensureSaved()
                block()
                if (message != null) _messages.emit(message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.emit(e.toUserMessage())
            }
        }
    }

    fun addWatch(at: Long, count: Int = 1, dateUnknown: Boolean = false) =
        act(if (count > 1) pl(R.plurals.watches_logged, count) else str(R.string.watch_logged)) {
            library.addWatch(movieId, at, count, dateUnknown)
        }

    fun removeWatch(watchId: Long) = act(str(R.string.watch_removed)) { library.removeWatch(watchId) }

    fun toggleWatchlist() = act {
        val inList = library.getMovie(movieId)?.inWatchlist == true
        library.setWatchlist(movieId, !inList)
        _messages.emit(if (inList) str(R.string.removed_from_watchlist) else str(R.string.added_watchlist))
    }

    fun toggleFavorite() = act {
        val fav = library.getMovie(movieId)?.favorite == true
        library.setFavorite(movieId, !fav)
        _messages.emit(if (fav) str(R.string.removed_from_favorites) else str(R.string.added_favorites))
    }

    fun setRating(rating: Int?) = act(if (rating == null) str(R.string.rating_removed) else str(R.string.rating_saved_10, rating)) {
        library.setRating(movieId, rating)
    }

    fun setNotes(notes: String) = act(str(R.string.note_saved)) { library.setNotes(movieId, notes) }

    fun setInList(listId: Long, add: Boolean) = act { library.setInList(listId, movieId, add) }

    fun createListAndAdd(name: String) = act(str(R.string.list_created, name)) {
        val id = library.createList(name, "")
        library.setInList(id, movieId, true)
    }
}
