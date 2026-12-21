// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package io.github.pernambucopirate.reelio.ui.components

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.pernambucopirate.reelio.data.MovieCard
import io.github.pernambucopirate.reelio.data.MovieStatus
import io.github.pernambucopirate.reelio.ui.LocalAppContainer
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.util.Fmt
import io.github.pernambucopirate.reelio.util.TmdbImages
import io.github.pernambucopirate.reelio.util.toUserMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------- Imagens ----------------

@Composable
fun PosterImage(
    path: String?,
    modifier: Modifier = Modifier,
    size: String = "w342",
    shape: Shape = RoundedCornerShape(10.dp),
) {
    Box(
        modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val url = TmdbImages.url(path, size)
        if (url == null) {
            Icon(
                Icons.Filled.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun ProfileImage(path: String?, modifier: Modifier = Modifier, shape: Shape = CircleShape) {
    Box(
        modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val url = TmdbImages.url(path, "w185")
        if (url == null) {
            Icon(
                Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        } else {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

// ---------------- Selos ----------------

@Composable
fun ScoreChip(score: Double, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(6.dp), color = Color.Black.copy(alpha = 0.68f)) {
        Row(Modifier.padding(horizontal = 5.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(2.dp))
            Text(Fmt.score(score), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Selo amarelo do IMDb, usado como nota principal quando disponível. */
@Composable
fun ImdbChip(rating: Double, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(6.dp), color = ImdbYellow) {
        Row(Modifier.padding(horizontal = 5.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("IMDb", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(3.dp))
            Text(Fmt.score(rating), color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

val ImdbYellow = Color(0xFFF5C518)

fun metascoreColor(score: Int): Color = when {
    score >= 61 -> Color(0xFF54A72A)
    score >= 40 -> Color(0xFFFFBD3F)
    else -> Color(0xFFFF6874)
}

/** Texto curto de notas para listas: "IMDb 8,1 · MC 76" ou "★ 7,8" (TMDB). */
fun ratingsText(status: MovieStatus?, tmdb: Double): String? {
    val parts = buildList {
        status?.imdb?.let { add("IMDb ${Fmt.score(it)}") }
        status?.metascore?.let { add("MC $it") }
        if (isEmpty() && tmdb > 0) add("★ ${Fmt.score(tmdb)}")
    }
    return parts.joinToString(" · ").ifBlank { null }
}

@Composable
fun StatusIcon(status: MovieStatus?, modifier: Modifier = Modifier, small: Boolean = false) {
    if (status == null) return
    val iconSize = if (small) 12.dp else 15.dp
    when {
        status.watched -> Surface(modifier = modifier, shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
            Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Check, contentDescription = str(R.string.watched), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(iconSize))
                if (status.watchCount > 1) {
                    Text("${status.watchCount}×", color = MaterialTheme.colorScheme.onPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        status.inWatchlist -> Surface(modifier = modifier, shape = CircleShape, color = MaterialTheme.colorScheme.tertiary) {
            Icon(
                Icons.Filled.Bookmark,
                contentDescription = str(R.string.watchlist),
                tint = MaterialTheme.colorScheme.onTertiary,
                modifier = Modifier.padding(3.dp).size(iconSize),
            )
        }
        status.favorite -> Surface(modifier = modifier, shape = CircleShape, color = Color(0xFFE0455F)) {
            Icon(Icons.Filled.Favorite, contentDescription = str(R.string.favorite), tint = Color.White, modifier = Modifier.padding(3.dp).size(iconSize))
        }
    }
}

@Composable
fun UserRatingChip(rating: Int, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Text(
            str(R.string.you, rating),
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}

// ---------------- Cartões de filme ----------------

@Composable
fun PosterCard(
    movie: MovieCard,
    status: MovieStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    subtitle: String? = null,
) {
    Column(modifier.clip(RoundedCornerShape(10.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f)) {
            PosterImage(movie.posterPath, Modifier.fillMaxSize())
            val imdb = status?.imdb
            if (imdb != null) {
                ImdbChip(imdb, Modifier.align(Alignment.TopStart).padding(5.dp))
            } else if (movie.voteAverage > 0) {
                ScoreChip(movie.voteAverage, Modifier.align(Alignment.TopStart).padding(5.dp))
            }
            StatusIcon(status, Modifier.align(Alignment.TopEnd).padding(5.dp))
            status?.rating?.let { UserRatingChip(it, Modifier.align(Alignment.BottomStart).padding(5.dp)) }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            movie.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle ?: movie.year.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MovieListRow(
    movie: MovieCard,
    status: MovieStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    supporting: String? = null,
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(62.dp).aspectRatio(2f / 3f)) {
            PosterImage(movie.posterPath, Modifier.fillMaxSize(), size = "w185", shape = RoundedCornerShape(8.dp))
            StatusIcon(status, Modifier.align(Alignment.TopEnd).padding(3.dp), small = true)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                movie.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = subtitle ?: listOfNotNull(movie.year, ratingsText(status, movie.voteAverage)).joinToString(" · ")
            if (sub.isNotBlank()) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            val sup = supporting ?: movie.overview
            if (sup.isNotBlank()) {
                Text(
                    sup,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            status?.rating?.let {
                Text(str(R.string.rating_10, it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun SectionHeader(title: String, onSeeAll: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (onSeeAll != null) TextButton(onClick = onSeeAll) { Text(str(R.string.see_all)) }
    }
}

@Composable
fun MovieCarousel(
    title: String,
    movies: List<MovieCard>,
    status: Map<Int, MovieStatus>,
    onMovie: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onSeeAll: (() -> Unit)? = null,
    onLongPress: ((MovieCard) -> Unit)? = null,
    cardWidth: Dp = 116.dp,
) {
    val unique = remember(movies) { movies.distinctBy { it.id } }
    Column(modifier) {
        SectionHeader(title, onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(unique, key = { it.id }, contentType = { "poster" }) { m ->
                PosterCard(
                    movie = m,
                    status = status[m.id],
                    onClick = { onMovie(m.id) },
                    modifier = Modifier.width(cardWidth),
                    onLongClick = if (onLongPress != null) { { onLongPress(m) } } else null,
                )
            }
        }
    }
}

@Composable
fun CarouselPlaceholder(title: String) {
    Column {
        SectionHeader(title)
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) {
                Box(
                    Modifier
                        .width(116.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                )
            }
        }
    }
}

@Composable
fun PersonCell(name: String, role: String, profilePath: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.width(92.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfileImage(profilePath, Modifier.size(78.dp))
        Spacer(Modifier.height(6.dp))
        Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
        if (role.isNotBlank()) {
            Text(
                role,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun BackButton() {
    val nav = LocalNavigator.current
    IconButton(onClick = { nav.back() }) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back))
    }
}

// ---------------- Estados ----------------

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.CloudOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text(message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(str(R.string.try_again))
        }
    }
}

@Composable
fun EmptyBox(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

// ---------------- Ações rápidas (toque longo) ----------------

@Composable
fun QuickActionsSheet(
    movie: MovieCard?,
    status: MovieStatus?,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit,
) {
    if (movie == null) return
    val container = LocalAppContainer.current
    val nav = LocalNavigator.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun act(success: String, block: suspend () -> Unit) {
        onDismiss()
        container.appScope.launch {
            val msg = try {
                block()
                success
            } catch (e: Exception) {
                e.toUserMessage()
            }
            withContext(Dispatchers.Main) { onMessage(msg) }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PosterImage(movie.posterPath, Modifier.width(54.dp).aspectRatio(2f / 3f), size = "w185")
            Spacer(Modifier.width(14.dp))
            Column {
                Text(movie.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(movie.year.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        val watched = status?.watched == true
        val inWatchlist = status?.inWatchlist == true
        val favorite = status?.favorite == true
        ListItem(
            headlineContent = { Text(if (watched) str(R.string.watched_again_today) else str(R.string.mark_as_watched_today)) },
            leadingContent = { Icon(Icons.Filled.CheckCircle, contentDescription = null) },
            modifier = Modifier.clickable {
                act(str(R.string.marked_as_watched, movie.title)) {
                    container.library.addWatch(movie.id, System.currentTimeMillis())
                }
            },
        )
        ListItem(
            headlineContent = { Text(if (inWatchlist) str(R.string.remove_from_watchlist) else str(R.string.add_watchlist)) },
            leadingContent = { Icon(if (inWatchlist) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, contentDescription = null) },
            modifier = Modifier.clickable {
                act(if (inWatchlist) str(R.string.removed_from_watchlist) else str(R.string.added_watchlist)) {
                    container.library.setWatchlist(movie.id, !inWatchlist)
                }
            },
        )
        ListItem(
            headlineContent = { Text(if (favorite) str(R.string.remove_from_favorites) else str(R.string.add_favorites)) },
            leadingContent = { Icon(if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = null) },
            modifier = Modifier.clickable {
                act(if (favorite) str(R.string.removed_from_favorites) else str(R.string.added_favorites)) {
                    container.library.setFavorite(movie.id, !favorite)
                }
            },
        )
        ListItem(
            headlineContent = { Text(str(R.string.open_details)) },
            leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
            modifier = Modifier.clickable {
                onDismiss()
                nav.movie(movie.id)
            },
        )
        Spacer(Modifier.navigationBarsPadding().height(12.dp))
    }
}
