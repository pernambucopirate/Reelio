// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.pernambucopirate.reelio.ui

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import io.github.pernambucopirate.reelio.notifications.Notifications
import io.github.pernambucopirate.reelio.ui.screens.browse.BrowseScreen
import io.github.pernambucopirate.reelio.ui.screens.collection.CollectionScreen
import io.github.pernambucopirate.reelio.ui.screens.details.MovieDetailScreen
import io.github.pernambucopirate.reelio.ui.screens.discover.DiscoverScreen
import io.github.pernambucopirate.reelio.ui.screens.history.HistoryScreen
import io.github.pernambucopirate.reelio.ui.screens.library.LibraryScreen
import io.github.pernambucopirate.reelio.ui.screens.lists.ListDetailScreen
import io.github.pernambucopirate.reelio.ui.screens.person.PersonScreen
import io.github.pernambucopirate.reelio.ui.screens.search.SearchScreen
import io.github.pernambucopirate.reelio.ui.screens.settings.SettingsScreen
import io.github.pernambucopirate.reelio.ui.screens.stats.StatsScreen

object Routes {
    const val DISCOVER = "discover"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val HISTORY = "history"
    const val MOVIE = "movie/{id}"
    const val PERSON = "person/{id}"
    const val COLLECTION = "collection/{id}"
    const val LIST = "list/{id}"
    const val BROWSE = "browse/{type}?genre={genre}&keyword={keyword}&title={title}"
}

enum class TopLevel(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    DISCOVER(Routes.DISCOVER, str(R.string.discover), Icons.Outlined.Explore, Icons.Filled.Explore),
    SEARCH(Routes.SEARCH, str(R.string.search), Icons.Outlined.Search, Icons.Filled.Search),
    LIBRARY(Routes.LIBRARY, str(R.string.library), Icons.Outlined.VideoLibrary, Icons.Filled.VideoLibrary),
    STATS(Routes.STATS, str(R.string.stats), Icons.Outlined.Insights, Icons.Filled.Insights),
    SETTINGS(Routes.SETTINGS, str(R.string.settings), Icons.Outlined.Settings, Icons.Filled.Settings),
}

class Navigator(private val nav: NavHostController) {
    fun movie(id: Int) {
        nav.navigate("movie/$id")
    }

    fun person(id: Int) {
        nav.navigate("person/$id")
    }

    fun collection(id: Int) {
        nav.navigate("collection/$id")
    }

    fun list(id: Long) {
        nav.navigate("list/$id")
    }

    fun history() {
        nav.navigate(Routes.HISTORY)
    }

    fun settings() {
        nav.navigate(Routes.SETTINGS) { launchSingleTop = true }
    }

    /** type: trending_day, trending_week, popular, top_rated, now_playing, upcoming ou discover. */
    fun browse(type: String, title: String, genre: Int = 0, keyword: Int = 0) {
        nav.navigate("browse/$type?genre=$genre&keyword=$keyword&title=${Uri.encode(title)}")
    }

    fun back() {
        nav.popBackStack()
    }
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("Navigator not provided") }

@Composable
fun ReelioNavHost(pendingMovieId: Int?, onPendingConsumed: () -> Unit) {
    val navController = rememberNavController()
    val navigator = remember(navController) { Navigator(navController) }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute == null || TopLevel.entries.any { it.route == currentRoute }

    // Android 13+: pede a permissão de notificação uma vez para avisar estreias.
    val context = LocalContext.current
    val container = LocalAppContainer.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) container.appScope.launch { container.settings.setNotifications(false) }
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !Notifications.canNotify(context)) {
            if (container.settings.settings.first().notifications) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(pendingMovieId) {
        if (pendingMovieId != null) {
            navigator.movie(pendingMovieId)
            onPendingConsumed()
        }
    }

    // Telas largas (tablets, dobráveis abertos, celular na horizontal): barra lateral em vez da inferior.
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val goTo: (TopLevel) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar && !wide) {
                    NavigationBar {
                        TopLevel.entries.forEach { dest ->
                            val selected = backStack?.destination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { goTo(dest) },
                                icon = { Icon(if (selected) dest.selectedIcon else dest.icon, contentDescription = dest.label) },
                                label = { NavLabel(dest.label) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
          Row(Modifier.padding(padding).consumeWindowInsets(padding)) {
            if (showBottomBar && wide) {
                NavigationRail(Modifier.fillMaxHeight()) {
                    Spacer(Modifier.weight(1f))
                    TopLevel.entries.forEach { dest ->
                        val selected = backStack?.destination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { goTo(dest) },
                            icon = { Icon(if (selected) dest.selectedIcon else dest.icon, contentDescription = dest.label) },
                            label = { NavLabel(dest.label) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            NavHost(
                navController = navController,
                startDestination = Routes.DISCOVER,
                modifier = Modifier.weight(1f),
            ) {
                composable(Routes.DISCOVER) { DiscoverScreen() }
                composable(Routes.SEARCH) { Readable { SearchScreen() } }
                composable(Routes.LIBRARY) { LibraryScreen() }
                composable(Routes.STATS) { Readable { StatsScreen() } }
                composable(Routes.SETTINGS) { Readable { SettingsScreen() } }
                composable(Routes.HISTORY) { Readable { HistoryScreen() } }
                composable(
                    Routes.MOVIE,
                    arguments = listOf(navArgument("id") { type = NavType.IntType }),
                ) { entry -> Readable { MovieDetailScreen(entry.arguments?.getInt("id") ?: 0) } }
                composable(
                    Routes.PERSON,
                    arguments = listOf(navArgument("id") { type = NavType.IntType }),
                ) { entry -> PersonScreen(entry.arguments?.getInt("id") ?: 0) }
                composable(
                    Routes.COLLECTION,
                    arguments = listOf(navArgument("id") { type = NavType.IntType }),
                ) { entry -> Readable { CollectionScreen(entry.arguments?.getInt("id") ?: 0) } }
                composable(
                    Routes.LIST,
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry -> Readable { ListDetailScreen(entry.arguments?.getLong("id") ?: 0L) } }
                composable(
                    Routes.BROWSE,
                    arguments = listOf(
                        navArgument("type") { type = NavType.StringType },
                        navArgument("genre") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("keyword") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("title") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { entry ->
                    val args = entry.arguments
                    BrowseScreen(
                        type = args?.getString("type") ?: "popular",
                        genreId = args?.getInt("genre") ?: 0,
                        keywordId = args?.getInt("keyword") ?: 0,
                        title = args?.getString("title").orEmpty(),
                    )
                }
            }
          }
        }
    }
}

/** Em telas largas, limita a largura das telas de leitura (listas, detalhes, ajustes). */
@Composable
private fun Readable(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) { content() }
    }
}

/**
 * Rótulo da barra de navegação: diminui a fonte até caber, para nenhum idioma ficar cortado.
 */
@Composable
private fun NavLabel(text: String) {
    var size by remember(text) { mutableStateOf(11f) }
    var ready by remember(text) { mutableStateOf(false) }
    Text(
        text,
        maxLines = 1,
        softWrap = false,
        style = MaterialTheme.typography.labelSmall,
        fontSize = size.sp,
        letterSpacing = 0.sp,
        modifier = Modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { r ->
            if (r.didOverflowWidth && size > 7.5f) size -= 0.5f else ready = true
        },
    )
}
