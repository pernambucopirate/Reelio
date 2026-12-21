// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package io.github.pernambucopirate.reelio.ui.screens.details

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import io.github.pernambucopirate.reelio.data.CrewGroup
import io.github.pernambucopirate.reelio.data.MovieDetailsUi
import io.github.pernambucopirate.reelio.data.ProviderUi
import io.github.pernambucopirate.reelio.data.ProvidersUi
import io.github.pernambucopirate.reelio.data.VideoUi
import io.github.pernambucopirate.reelio.data.local.NamedRef
import io.github.pernambucopirate.reelio.data.local.PersonRef
import io.github.pernambucopirate.reelio.data.local.WatchEntity
import io.github.pernambucopirate.reelio.data.local.ExternalRatingEntity
import io.github.pernambucopirate.reelio.ui.components.ImdbYellow
import io.github.pernambucopirate.reelio.ui.components.metascoreColor
import io.github.pernambucopirate.reelio.data.statusPt
import io.github.pernambucopirate.reelio.ui.Async
import io.github.pernambucopirate.reelio.ui.LocalAppContainer
import io.github.pernambucopirate.reelio.ui.LocalNavigator
import io.github.pernambucopirate.reelio.ui.appViewModel
import io.github.pernambucopirate.reelio.ui.components.ErrorBox
import io.github.pernambucopirate.reelio.ui.components.LoadingBox
import io.github.pernambucopirate.reelio.ui.components.MovieCarousel
import io.github.pernambucopirate.reelio.ui.components.PersonCell
import io.github.pernambucopirate.reelio.ui.components.PosterImage
import io.github.pernambucopirate.reelio.ui.safeOpen
import io.github.pernambucopirate.reelio.ui.theme.scoreColor
import io.github.pernambucopirate.reelio.util.Fmt
import io.github.pernambucopirate.reelio.util.TmdbImages
import kotlin.math.roundToInt

@Composable
fun MovieDetailScreen(movieId: Int) {
    val vm = appViewModel { MovieDetailViewModel(movieId, it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val d = state.details) {
                is Async.Loading -> LoadingBox()
                is Async.Failure -> ErrorBox(d.message, onRetry = { vm.load() }, modifier = Modifier.statusBarsPadding())
                is Async.Success -> DetailContent(d.data, state, vm)
            }
            TopOverlay((state.details as? Async.Success)?.data, onBack = { nav.back() })
        }
    }
}

@Composable
private fun DetailContent(ui: MovieDetailsUi, state: DetailUiState, vm: MovieDetailViewModel) {
    val nav = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val region = LocalAppContainer.current.config.region
    var showWatchSheet by remember { mutableStateOf(false) }
    var showRating by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var showLists by remember { mutableStateOf(false) }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val entity = state.entity

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = navBottom + 24.dp)) {
        item(key = "header") { Header(ui, onGenre = { nav.browse("discover", it.name, genre = it.id) }) }
        item(key = "ratings") {
            RatingsRow(ui, state.external, entity?.userRating, state.hasOmdbKey, onSetup = { nav.settings() })
        }
        item(key = "actions") {
            ActionsRow(
                watchCount = state.watches.size,
                inWatchlist = entity?.inWatchlist == true,
                favorite = entity?.favorite == true,
                rating = entity?.userRating,
                listCount = state.listIds.size,
                onWatched = { showWatchSheet = true },
                onWatchlist = { vm.toggleWatchlist() },
                onFavorite = { vm.toggleFavorite() },
                onRate = { showRating = true },
                onLists = { showLists = true },
            )
        }
        if (ui.offline) item(key = "offline") { OfflineBanner() }
        if (ui.overview.isNotBlank()) item(key = "overview") { Overview(ui.overview) }
        state.external?.awards?.let { awards -> item(key = "awards") { AwardsRow(awards) } }
        if (ui.videos.isNotEmpty()) {
            item(key = "videos") {
                VideosRow(ui.videos) { uriHandler.safeOpen("https://www.youtube.com/watch?v=${it.key}") }
            }
        }
        val providers = ui.providers
        if (providers != null && providers.hasAny) {
            item(key = "providers") {
                ProvidersSection(providers) {
                    uriHandler.safeOpen(providers.link ?: "https://www.themoviedb.org/movie/${ui.id}/watch")
                }
            }
        }
        if (ui.cast.isNotEmpty()) item(key = "cast") { CastRow(ui.cast) { nav.person(it) } }
        if (ui.crew.isNotEmpty()) item(key = "crew") { CrewSection(ui.crew) { nav.person(it) } }
        item(key = "info") { InfoSection(ui, region) }
        ui.collection?.let { c ->
            item(key = "collection") { CollectionCard(c, ui.collectionBackdrop) { nav.collection(c.id) } }
        }
        item(key = "personal") {
            PersonalSection(
                watches = state.watches,
                notes = entity?.notes,
                onAddWatch = { showWatchSheet = true },
                onRemoveWatch = { vm.removeWatch(it) },
                onEditNotes = { showNotes = true },
            )
        }
        if (ui.keywords.isNotEmpty()) {
            item(key = "keywords") {
                KeywordsSection(ui.keywords) { nav.browse("discover", str(R.string.keyword, it.name), keyword = it.id) }
            }
        }
        if (ui.recommendations.isNotEmpty()) {
            item(key = "recs") { MovieCarousel(str(R.string.recommendations), ui.recommendations, state.status, onMovie = { nav.movie(it) }) }
        }
        if (ui.similar.isNotEmpty()) {
            item(key = "similar") { MovieCarousel(str(R.string.similar_movies), ui.similar, state.status, onMovie = { nav.movie(it) }) }
        }
        item(key = "attribution") {
            Text(
                str(R.string.data_images_tmdb_where_watch),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    if (showWatchSheet) {
        WatchSheet(
            ui = ui,
            watches = state.watches,
            onDismiss = { showWatchSheet = false },
            onAdd = { at, count, unknown -> vm.addWatch(at, count, unknown) },
            onRemove = { vm.removeWatch(it) },
        )
    }
    if (showRating) {
        RatingDialog(
            current = entity?.userRating,
            onDismiss = { showRating = false },
            onSave = {
                vm.setRating(it)
                showRating = false
            },
        )
    }
    if (showNotes) {
        NotesDialog(
            current = entity?.notes.orEmpty(),
            onDismiss = { showNotes = false },
            onSave = {
                vm.setNotes(it)
                showNotes = false
            },
        )
    }
    if (showLists) {
        ListsSheet(
            lists = state.lists,
            selected = state.listIds,
            onDismiss = { showLists = false },
            onToggle = { id, add -> vm.setInList(id, add) },
            onCreate = { vm.createListAndAdd(it) },
        )
    }
}

// ---------------- Cabeçalho ----------------

@Composable
private fun TopOverlay(ui: MovieDetailsUi?, onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OverlayButton(Icons.AutoMirrored.Filled.ArrowBack, str(R.string.back), onBack)
        Spacer(Modifier.weight(1f))
        if (ui != null) {
            OverlayButton(Icons.Filled.Share, str(R.string.share)) { share(context, ui) }
            Spacer(Modifier.width(4.dp))
            Box {
                OverlayButton(Icons.Filled.MoreVert, str(R.string.more_options)) { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(str(R.string.open_tmdb)) },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                        onClick = {
                            menu = false
                            uriHandler.safeOpen("https://www.themoviedb.org/movie/${ui.id}")
                        },
                    )
                    ui.imdbId?.let { imdb ->
                        DropdownMenuItem(
                            text = { Text(str(R.string.open_imdb)) },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                            onClick = {
                                menu = false
                                uriHandler.safeOpen("https://www.imdb.com/title/$imdb/")
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(str(R.string.open_letterboxd)) },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                        onClick = {
                            menu = false
                            uriHandler.safeOpen("https://letterboxd.com/tmdb/${ui.id}/")
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(str(R.string.where_watch_justwatch)) },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                        onClick = {
                            menu = false
                            uriHandler.safeOpen(ui.providers?.link ?: "https://www.themoviedb.org/movie/${ui.id}/watch")
                        },
                    )
                    ui.homepage?.let { home ->
                        DropdownMenuItem(
                            text = { Text(str(R.string.official_website)) },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                            onClick = {
                                menu = false
                                uriHandler.safeOpen(home)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.45f), contentColor = Color.White),
    ) {
        Icon(icon, contentDescription = description)
    }
}

private fun share(context: Context, ui: MovieDetailsUi) {
    val text = buildString {
        append(ui.title)
        ui.releaseDate?.let { append(" (${it.year})") }
        append("\nhttps://www.themoviedb.org/movie/${ui.id}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, str(R.string.share_movie))) }
}

@Composable
private fun Header(ui: MovieDetailsUi, onGenre: (NamedRef) -> Unit) {
    val bg = MaterialTheme.colorScheme.background
    Column {
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(270.dp)) {
                AsyncImage(
                    model = TmdbImages.url(ui.backdropPath ?: ui.posterPath, "w1280"),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(0f to bg.copy(alpha = 0.35f), 0.4f to Color.Transparent, 1f to bg)),
                )
            }
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 175.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                PosterImage(ui.posterPath, Modifier.width(112.dp).aspectRatio(2f / 3f), size = "w342")
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f).padding(bottom = 2.dp)) {
                    Text(ui.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (ui.originalTitle.isNotBlank() && !ui.originalTitle.equals(ui.title, ignoreCase = true)) {
                        Text(ui.originalTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ui.certification?.let {
                            CertificationBadge(it)
                            Spacer(Modifier.width(8.dp))
                        }
                        val meta = listOfNotNull(
                            (ui.localReleaseDate ?: ui.releaseDate)?.year?.toString(),
                            Fmt.runtime(ui.runtime).ifBlank { null },
                        ).joinToString(" • ")
                        Text(meta, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        if (ui.genres.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 10.dp),
            ) {
                items(ui.genres, key = { it.id }) { g ->
                    SuggestionChip(onClick = { onGenre(g) }, label = { Text(g.name) })
                }
            }
        }
        if (ui.tagline.isNotBlank()) {
            Text(
                "“${ui.tagline}”",
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun CertificationBadge(cert: String) {
    val color = when (cert.uppercase()) {
        "L" -> Color(0xFF0C9447)
        "10" -> Color(0xFF0F7DC2)
        "12" -> Color(0xFFF8C411)
        "14" -> Color(0xFFE67824)
        "16" -> Color(0xFFDB2827)
        "18" -> Color(0xFF1D1815)
        else -> MaterialTheme.colorScheme.outline
    }
    Surface(shape = RoundedCornerShape(4.dp), color = color) {
        Text(
            cert,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun RatingsRow(
    ui: MovieDetailsUi,
    ext: ExternalRatingEntity?,
    userRating: Int?,
    hasOmdbKey: Boolean,
    onSetup: () -> Unit,
) {
    val imdb = ext?.imdbRating
    val meta = ext?.metascore
    val rt = ext?.rottenTomatoes
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // IMDb e Metacritic são as notas principais.
            if (imdb != null) ImdbBadge(imdb, ext?.imdbVotes)
            if (meta != null) MetascoreBadge(meta)
            if (imdb == null && meta == null) {
                ScoreRing(ui.voteAverage)
                Column {
                    Text("TMDB", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(pl(R.plurals.votes, ui.voteCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (rt != null) RatingPill("Rotten Tomatoes", "$rt%", null, Color(0xFFFA320A))
            if (imdb != null || meta != null) {
                if (ui.voteAverage > 0) RatingPill("TMDB", Fmt.score(ui.voteAverage), str(R.string.votes, Fmt.compact(ui.voteCount.toLong())), MaterialTheme.colorScheme.outline)
            }
            if (userRating != null) RatingPill(str(R.string.rating), "$userRating/10", null, MaterialTheme.colorScheme.tertiary)
        }
        if (!hasOmdbKey && imdb == null && meta == null) {
            TextButton(onClick = onSetup, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text(str(R.string.enable_imdb_metacritic_ratings_free))
            }
        }
    }
}

@Composable
private fun ImdbBadge(rating: Double, votes: Int?) {
    Surface(shape = RoundedCornerShape(12.dp), color = ImdbYellow) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(4.dp), color = Color.Black) {
                Text(
                    "IMDb",
                    color = ImdbYellow,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(Fmt.score(rating), color = Color.Black, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("/10", color = Color.Black.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 2.dp, bottom = 3.dp))
                }
                if (votes != null) {
                    Text(str(R.string.votes, Fmt.compact(votes.toLong())), color = Color.Black.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MetascoreBadge(score: Int) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(metascoreColor(score)),
                contentAlignment = Alignment.Center,
            ) {
                Text("$score", color = if (score >= 40) Color.Black else Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text("Metascore", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        score >= 81 -> str(R.string.universal_acclaim)
                        score >= 61 -> str(R.string.generally_favorable)
                        score >= 40 -> str(R.string.mixed_reviews)
                        else -> str(R.string.generally_unfavorable)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScoreRing(score: Double, size: Dp = 50.dp) {
    val color = scoreColor(score)
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        CircularProgressIndicator(
            progress = { (score / 10.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxSize(),
            color = color,
            strokeWidth = 4.dp,
            trackColor = color.copy(alpha = 0.2f),
        )
        Text(
            if (score > 0) "${(score * 10).roundToInt()}%" else "–",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun RatingPill(source: String, value: String, extra: String?, accent: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (extra != null) Text(extra, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ActionsRow(
    watchCount: Int,
    inWatchlist: Boolean,
    favorite: Boolean,
    rating: Int?,
    listCount: Int,
    onWatched: () -> Unit,
    onWatchlist: () -> Unit,
    onFavorite: () -> Unit,
    onRate: () -> Unit,
    onLists: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        ActionButton(
            icon = if (watchCount > 0) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
            label = when {
                watchCount > 1 -> str(R.string.seen, watchCount)
                watchCount == 1 -> str(R.string.watched)
                else -> str(R.string.watched_2)
            },
            active = watchCount > 0,
            onClick = onWatched,
        )
        ActionButton(if (inWatchlist) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, str(R.string.watchlist), inWatchlist, onWatchlist)
        ActionButton(if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, str(R.string.favorite), favorite, onFavorite)
        ActionButton(if (rating != null) Icons.Filled.Star else Icons.Outlined.StarBorder, rating?.let { "$it/10" } ?: str(R.string.rate), rating != null, onRate)
        ActionButton(Icons.Filled.LibraryAdd, if (listCount > 0) str(R.string.lists_2, listCount) else str(R.string.lists_3), listCount > 0, onLists)
    }
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .widthIn(min = 62.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OfflineBanner() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CloudOff, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(str(R.string.offline_showing_data_saved_device), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = modifier.padding(bottom = 8.dp))
}

@Composable
private fun Overview(text: String) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        SectionTitle(str(R.string.overview))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (expanded) Int.MAX_VALUE else 5,
            overflow = TextOverflow.Ellipsis,
        )
        if (!expanded && text.length > 260) {
            Text(str(R.string.read_more), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun AwardsRow(awards: String) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color(0xFFE0B300))
        Spacer(Modifier.width(8.dp))
        Text(awards, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun VideosRow(videos: List<VideoUi>, onClick: (VideoUi) -> Unit) {
    Column(Modifier.padding(top = 10.dp)) {
        SectionTitle(str(R.string.trailers_videos), Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(videos.take(15), key = { it.key }) { v ->
                Column(Modifier.width(220.dp).clip(RoundedCornerShape(12.dp)).clickable { onClick(v) }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color.Black)) {
                        AsyncImage(
                            model = "https://img.youtube.com/vi/${v.key}/hqdefault.jpg",
                            contentDescription = v.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Icon(
                            Icons.Filled.PlayCircle,
                            contentDescription = str(R.string.play),
                            tint = Color.White,
                            modifier = Modifier.size(48.dp).align(Alignment.Center),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(v.name, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ProvidersSection(p: ProvidersUi, onOpen: () -> Unit) {
    Column(Modifier.padding(top = 14.dp)) {
        SectionTitle(str(R.string.where_watch), Modifier.padding(horizontal = 16.dp))
        listOf(
            str(R.string.streaming) to p.streaming,
            str(R.string.free_ads) to p.free,
            str(R.string.rent) to p.rent,
            str(R.string.buy) to p.buy,
        ).filter { it.second.isNotEmpty() }.forEach { (label, list) ->
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 6.dp),
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.id }) { pr -> ProviderCell(pr, onOpen) }
            }
            Spacer(Modifier.height(6.dp))
        }
        Text(
            str(R.string.availability_provided_by_justwatch_tap),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun ProviderCell(p: ProviderUi, onOpen: () -> Unit) {
    Column(
        Modifier.width(64.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpen),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = TmdbImages.url(p.logoPath, "w92"),
            contentDescription = p.name,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(Modifier.height(4.dp))
        Text(p.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CastRow(cast: List<PersonRef>, onPerson: (Int) -> Unit) {
    Column(Modifier.padding(top = 14.dp)) {
        SectionTitle(str(R.string.cast), Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(cast.take(40), key = { it.id }) { p ->
                PersonCell(p.name, p.role, p.profilePath, onClick = { onPerson(p.id) })
            }
        }
    }
}

/** Tabela de rótulo + valor, com linhas separadas, usada em Equipe e Informações. */
@Composable
private fun LabeledTable(rows: List<Pair<String, @Composable () -> Unit>>) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            rows.forEachIndexed { i, (label, value) ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(118.dp).padding(end = 12.dp),
                    )
                    Box(Modifier.weight(1f)) { value() }
                }
            }
        }
    }
}

@Composable
private fun CrewSection(crew: List<CrewGroup>, onPerson: (Int) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        SectionTitle(str(R.string.crew))
        LabeledTable(
            crew.map { g ->
                g.label to @Composable {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        g.people.take(6).forEach { p ->
                            Text(
                                p.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { onPerson(p.id) },
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun InfoSection(ui: MovieDetailsUi, region: String) {
    val rows = buildList {
        add(str(R.string.status) to statusPt(ui.status))
        ui.localReleaseDate?.let { add(str(R.string.release, Fmt.country(region)) to Fmt.date(it)) }
        ui.releaseDate?.let { add(str(R.string.worldwide_release) to Fmt.date(it)) }
        if (ui.runtime > 0) add(str(R.string.runtime) to str(R.string.min, Fmt.runtime(ui.runtime), ui.runtime))
        add(str(R.string.original_language) to Fmt.language(ui.originalLanguage))
        if (ui.spokenLanguages.isNotEmpty()) add(str(R.string.spoken_languages) to ui.spokenLanguages.joinToString(", "))
        if (ui.countries.isNotEmpty()) add(str(R.string.countries) to ui.countries.joinToString(", ") { Fmt.country(it.code) })
        if (ui.budget > 0) add(str(R.string.budget) to Fmt.money(ui.budget))
        if (ui.revenue > 0) add(str(R.string.box_office) to Fmt.money(ui.revenue))
        if (ui.budget > 0 && ui.revenue > 0) {
            add(str(R.string.movie_return) to str(R.string.budget_2, Fmt.decimal1(ui.revenue.toDouble() / ui.budget)))
        }
        if (ui.companies.isNotEmpty()) add(str(R.string.production_companies) to ui.companies.take(6).joinToString(", ") { it.name })
    }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        SectionTitle(str(R.string.details))
        LabeledTable(
            rows.map { (label, value) ->
                label to @Composable { Text(value, style = MaterialTheme.typography.bodyMedium) }
            },
        )
    }
}

@Composable
private fun CollectionCard(collection: NamedRef, backdrop: String?, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(120.dp)) {
            AsyncImage(
                model = TmdbImages.url(backdrop, "w780"),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.2f)))))
            Column(Modifier.align(Alignment.CenterStart).padding(16.dp)) {
                Text(str(R.string.part_collection), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                Text(collection.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(str(R.string.see_all_movies_progress), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PersonalSection(
    watches: List<WatchEntity>,
    notes: String?,
    onAddWatch: () -> Unit,
    onRemoveWatch: (Long) -> Unit,
    onEditNotes: () -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        SectionTitle(str(R.string.history))
        if (watches.isEmpty()) {
            Text(str(R.string.you_haven_t_logged_movie), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                pl(R.plurals.watched_times, watches.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            watches.forEachIndexed { index, w ->
                val date = Fmt.toLocalDate(w.watchedAt)
                val dateText = if (w.dateUnknown) str(R.string.unknown_date) else "${Fmt.weekdayFull(date)}, ${Fmt.date(date)}"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${str(R.string.fmt_watch_ordinal, Fmt.number(watches.size - index))} · $dateText",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onRemoveWatch(w.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = str(R.string.remove_watch), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        TextButton(onClick = onAddWatch) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (watches.isEmpty()) str(R.string.log_watch) else str(R.string.watched_again_2))
        }
        Spacer(Modifier.height(6.dp))
        SectionTitle(str(R.string.notes))
        OutlinedCard(onClick = onEditNotes, modifier = Modifier.fillMaxWidth()) {
            Text(
                notes ?: str(R.string.tap_write_thoughts_where_you),
                style = MaterialTheme.typography.bodyMedium,
                color = if (notes == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp),
            )
        }
    }
}

@Composable
private fun KeywordsSection(keywords: List<NamedRef>, onClick: (NamedRef) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        SectionTitle(str(R.string.keywords))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            keywords.take(25).forEach { k ->
                SuggestionChip(onClick = { onClick(k) }, label = { Text(k.name) })
            }
        }
    }
}

// ---------------- Diálogos ----------------

private val RATING_LABELS = listOf(
    str(R.string.awful), str(R.string.very_bad), str(R.string.bad), str(R.string.weak), str(R.string.average),
    str(R.string.good), str(R.string.very_good), str(R.string.great), str(R.string.excellent), str(R.string.masterpiece),
)

@Composable
private fun RatingDialog(current: Int?, onDismiss: () -> Unit, onSave: (Int?) -> Unit) {
    var value by remember { mutableStateOf(current ?: 7) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str(R.string.rating)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("$value", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(RATING_LABELS[value - 1], style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    (1..10).forEach { star ->
                        Icon(
                            if (star <= value) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "$star",
                            tint = if (star <= value) Color(0xFFFFC107) else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(24.dp).clickable { value = star },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(str(R.string.tap_stars_1_10), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(value) }) { Text(str(R.string.save)) } },
        dismissButton = {
            Row {
                if (current != null) TextButton(onClick = { onSave(null) }) { Text(str(R.string.remove)) }
                TextButton(onClick = onDismiss) { Text(str(R.string.cancel)) }
            }
        },
    )
}

@Composable
private fun NotesDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str(R.string.notes_2)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                minLines = 4,
                maxLines = 10,
                placeholder = { Text(str(R.string.what_did_you_think_where)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(str(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(str(R.string.cancel)) } },
    )
}
