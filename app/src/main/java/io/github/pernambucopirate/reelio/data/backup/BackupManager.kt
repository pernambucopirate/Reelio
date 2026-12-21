// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.backup

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.room.withTransaction
import io.github.pernambucopirate.reelio.data.LibraryRepository
import io.github.pernambucopirate.reelio.data.MovieRepository
import io.github.pernambucopirate.reelio.data.RatingSyncStatus
import io.github.pernambucopirate.reelio.data.RatingsRepository
import io.github.pernambucopirate.reelio.data.local.AppDatabase
import io.github.pernambucopirate.reelio.data.local.ExternalRatingEntity
import io.github.pernambucopirate.reelio.data.local.ListItemEntity
import io.github.pernambucopirate.reelio.data.local.MovieDao
import io.github.pernambucopirate.reelio.data.local.MovieEntity
import io.github.pernambucopirate.reelio.data.local.UserListEntity
import io.github.pernambucopirate.reelio.data.local.WatchEntity
import io.github.pernambucopirate.reelio.data.remote.NextcloudClient
import io.github.pernambucopirate.reelio.data.settings.SettingsRepository
import io.github.pernambucopirate.reelio.util.Fmt
import io.github.pernambucopirate.reelio.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import retrofit2.HttpException
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
data class BackupFile(
    val app: String = "Reelio",
    val version: Int = 1,
    val exportedAt: Long = 0,
    val movies: List<MovieEntity> = emptyList(),
    val watches: List<WatchEntity> = emptyList(),
    val lists: List<UserListEntity> = emptyList(),
    val listItems: List<ListItemEntity> = emptyList(),
    val externalRatings: List<ExternalRatingEntity> = emptyList(),
)

data class OperationProgress(
    val title: String,
    val current: Int = 0,
    val total: Int = 0,
)

/** Backup em JSON, importação do Letterboxd e manutenção dos dados. Roda no escopo do app. */
class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val dao: MovieDao,
    private val library: LibraryRepository,
    private val movies: MovieRepository,
    private val ratings: RatingsRepository,
    private val settings: SettingsRepository,
    private val nextcloud: NextcloudClient,
    private val json: Json,
    private val scope: CoroutineScope,
) {
    private val _progress = MutableStateFlow<OperationProgress?>(null)
    val progress: StateFlow<OperationProgress?> = _progress.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    private fun runOperation(title: String, block: suspend () -> String) {
        if (_progress.value != null) {
            _message.value = str(R.string.please_wait_current_operation_finish)
            return
        }
        _progress.value = OperationProgress(title)
        // Serviço em primeiro plano: a importação continua com a tela apagada ou em outro app.
        OperationService.start(context)
        scope.launch(Dispatchers.IO) {
            val result = try {
                block()
            } catch (e: CancellationException) {
                _progress.value = null
                throw e
            } catch (e: Exception) {
                str(R.string.failed, e.toUserMessage())
            }
            _progress.value = null
            _message.value = result
        }
    }

    // ---------- Backup JSON ----------

    private suspend fun buildBackup(): Pair<BackupFile, String> {
        val data = BackupFile(
            exportedAt = System.currentTimeMillis(),
            movies = dao.getAll(),
            watches = dao.getAllWatches(),
            lists = dao.getAllLists(),
            listItems = dao.getAllListItems(),
            externalRatings = dao.getAllRatings(),
        )
        return data to json.encodeToString(BackupFile.serializer(), data)
    }

    fun export(uri: Uri) = runOperation(str(R.string.exporting_backup)) {
        val (data, text) = buildBackup()
        val stream = context.contentResolver.openOutputStream(uri) ?: error(str(R.string.couldn_t_create_file))
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        str(R.string.backup_saved, pl(R.plurals.movies, data.movies.size), pl(R.plurals.watches, data.watches.size))
    }

    fun import(uri: Uri) = runOperation(str(R.string.importing_backup)) {
        importText(readBytes(uri).toString(Charsets.UTF_8))
    }

    // ---------- Nextcloud ----------

    private suspend fun account(): NextcloudClient.Account {
        val s = settings.settings.first()
        return NextcloudClient.Account(s.nextcloudUrl, s.nextcloudUser, s.nextcloudPassword)
    }

    fun cloudBackup() = runOperation(str(R.string.sending_backup_nextcloud)) { uploadToCloud() }

    /** Também usado pelo backup automático (sem progresso na tela). */
    suspend fun uploadToCloud(): String {
        val acc = account()
        if (!acc.isSet) error(str(R.string.connect_nextcloud_account_first))
        val (data, text) = buildBackup()
        val bytes = text.toByteArray(Charsets.UTF_8)
        nextcloud.upload(acc, NextcloudClient.MAIN_FILE, bytes)
        // Cópia do dia, para poder voltar a uma versão anterior pela interface do Nextcloud.
        nextcloud.upload(acc, "reelio-backup-${LocalDate.now()}.json", bytes)
        settings.setNextcloudLastBackup(System.currentTimeMillis())
        return str(R.string.rep_cloud_sent, NextcloudClient.FOLDER, pl(R.plurals.movies, data.movies.size), pl(R.plurals.watches, data.watches.size))
    }

    fun cloudRestore() = runOperation(str(R.string.restoring_from_nextcloud)) {
        val acc = account()
        if (!acc.isSet) error(str(R.string.connect_nextcloud_account_first))
        val bytes = nextcloud.download(acc, NextcloudClient.MAIN_FILE)
            ?: nextcloud.download(acc, NextcloudClient.LEGACY_MAIN_FILE, NextcloudClient.LEGACY_FOLDER)
            ?: error(str(R.string.no_backup_found_folder_nextcloud, NextcloudClient.FOLDER))
        importText(bytes.toString(Charsets.UTF_8))
    }

    private suspend fun importText(text: String): String {
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: error(str(R.string.file_not_valid_json))
        if (ShowlyParser.looksLikeShowly(root)) return importShowlyData(root)
        val data = json.decodeFromString(BackupFile.serializer(), text)
        var newWatches = 0
        db.withTransaction {
            data.movies.forEach { m -> dao.upsert(mergeMovie(dao.getMovie(m.id), m)) }

            // Conta repetições: o mesmo filme pode ter várias exibições na mesma data (ou sem data).
            val existingCounts = dao.getAllWatches()
                .groupingBy { Triple(it.movieId, it.watchedAt, it.dateUnknown) }.eachCount()
            val toInsert = data.watches
                .groupBy { Triple(it.movieId, it.watchedAt, it.dateUnknown) }
                .flatMap { (key, list) -> list.drop(existingCounts[key] ?: 0) }
                .map { it.copy(id = 0) }
            dao.insertWatches(toInsert)
            newWatches = toInsert.size

            val listsByName = dao.getAllLists().associateBy { it.name.lowercase() }
            val idMap = HashMap<Long, Long>()
            data.lists.forEach { l ->
                idMap[l.id] = listsByName[l.name.lowercase()]?.id ?: dao.insertList(l.copy(id = 0))
            }
            data.listItems.forEach { item ->
                val newId = idMap[item.listId]
                if (newId != null) dao.upsertListItem(item.copy(listId = newId))
            }
            if (data.externalRatings.isNotEmpty()) dao.upsertRatings(data.externalRatings)
        }
        return str(R.string.rep_backup_imported, pl(R.plurals.movies, data.movies.size), pl(R.plurals.new_watches, newWatches), pl(R.plurals.lists, data.lists.size))
    }

    private fun mergeMovie(old: MovieEntity?, new: MovieEntity): MovieEntity {
        if (old == null) return new
        val useNew = (new.detailsFetched && new.updatedAt >= old.updatedAt) || !old.detailsFetched
        val base = if (useNew) new else old
        return base.copy(
            inWatchlist = old.inWatchlist || new.inWatchlist,
            watchlistAddedAt = old.watchlistAddedAt ?: new.watchlistAddedAt,
            favorite = old.favorite || new.favorite,
            userRating = new.userRating ?: old.userRating,
            ratedAt = new.ratedAt ?: old.ratedAt,
            notes = new.notes ?: old.notes,
        )
    }

    // ---------- Showly ----------

    fun importShowly(uri: Uri) = runOperation(str(R.string.reading_showly_backup)) {
        val text = readBytes(uri).toString(Charsets.UTF_8)
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: error(str(R.string.file_not_valid_json))
        if (!ShowlyParser.looksLikeShowly(root)) {
            error(str(R.string.file_doesn_t_look_like))
        }
        importShowlyData(root)
    }

    private suspend fun importShowlyData(root: JsonObject): String {
        val data = ShowlyParser.parse(root)
        if (data.isEmpty()) error(str(R.string.showly_backup_has_no_movies))

        // Filmes sem id do TMDB: tenta achar pelo título.
        val semaphore = Semaphore(4)
        val noTmdb = (data.history + data.watchlist + data.hidden).filter { it.tmdbId == null && it.title.isNotBlank() }
        val byTitle = ConcurrentHashMap<String, Int>()
        coroutineScope {
            noTmdb.map { it.title }.distinct().map { title ->
                async { semaphore.withPermit { runCatching { resolveId(title, null) }.getOrNull()?.let { byTitle[title] = it } } }
            }.awaitAll()
        }
        fun idOf(m: ShowlyMovie): Int? = m.tmdbId ?: byTitle[m.title]

        val allIds = (data.history.mapNotNull { idOf(it) } + data.watchlist.mapNotNull { idOf(it) } +
            data.ratings.mapNotNull { it.tmdbId } + data.lists.flatMap { it.tmdbIds }).distinct()

        val download = downloadDetails(allIds, str(R.string.downloading_movies_from_showly))
        val stored = dao.getAll().map { it.id }.toHashSet()

        _progress.value = OperationProgress(str(R.string.saving_library))
        val existingWatches = dao.getAllWatches()
        val moviesWithWatch = existingWatches.map { it.movieId }.toHashSet()
        val watchedBefore = moviesWithWatch.toSet()
        val newWatches = mutableListOf<WatchEntity>()
        val today = LocalDate.now()
        data.history.forEach { m ->
            val id = idOf(m) ?: return@forEach
            if (id !in stored || !moviesWithWatch.add(id)) return@forEach
            newWatches += WatchEntity(movieId = id, watchedAt = Fmt.noonEpoch(m.date ?: today))
        }

        var watchlistCount = 0
        var ratingCount = 0
        var listCount = 0
        db.withTransaction {
            dao.insertWatches(newWatches)
            val now = System.currentTimeMillis()
            data.watchlist.forEach { m ->
                val id = idOf(m) ?: return@forEach
                if (id in stored && id !in moviesWithWatch) {
                    dao.setWatchlist(id, true, m.date?.let { Fmt.noonEpoch(it) } ?: now)
                    watchlistCount++
                }
            }
            data.ratings.forEach { r ->
                val id = r.tmdbId ?: return@forEach
                if (id in stored) {
                    dao.setRating(id, r.rating, now)
                    ratingCount++
                }
            }
            val listsByName = dao.getAllLists().associateBy { it.name.lowercase() }
            data.lists.forEach { l ->
                val listId = listsByName[l.name.lowercase()]?.id
                    ?: dao.insertList(UserListEntity(name = l.name, description = l.description, createdAt = now))
                l.tmdbIds.filter { it in stored }.forEach { dao.upsertListItem(ListItemEntity(listId, it, now)) }
                listCount++
            }
        }

        // Relatório: o que veio, o que já existia e o que faltou (e por quê).
        val historyKeys = data.history.map { it.tmdbId?.toString() ?: "t:${it.title}" }.distinct()
        val historyIds = data.history.mapNotNull { idOf(it) }.distinct()
        val noMatch = data.history.filter { idOf(it) == null }
        val failedHistory = historyIds.filter { it in download.failed }
        val goneHistory = historyIds.filter { it in download.gone }
        val already = historyIds.count { it in watchedBefore }
        val missingTitles = (noMatch.map { it.title.ifBlank { "Trakt ${it.traktId}" } } +
            data.history.filter { m -> idOf(m)?.let { it in download.failed || it in download.gone } == true }.map { it.title })
            .filter { it.isNotBlank() }
        return buildList {
            add(str(R.string.rep_showly_in_file, Fmt.number(historyKeys.size)))
            add(str(R.string.rep_imported_now, Fmt.number(newWatches.size)))
            if (already > 0) add(str(R.string.rep_already_present, Fmt.number(already)))
            add(str(R.string.rep_watchlist_count, Fmt.number(watchlistCount)))
            add(str(R.string.rep_ratings_count, Fmt.number(ratingCount)))
            if (listCount > 0) add(str(R.string.rep_lists_count, Fmt.number(listCount)))
            if (failedHistory.isNotEmpty()) add(str(R.string.rep_failed_retry, Fmt.number(failedHistory.size)))
            if (goneHistory.isNotEmpty()) add(str(R.string.rep_gone, Fmt.number(goneHistory.size)))
            if (noMatch.isNotEmpty()) add(str(R.string.rep_no_match, Fmt.number(noMatch.size)))
            if (missingTitles.isNotEmpty()) add(str(R.string.rep_missing, listWithMore(missingTitles, 8)))
            if (data.hidden.isNotEmpty()) add(str(R.string.rep_hidden_ignored, Fmt.number(data.hidden.size)))
        }.joinToString("\n")
    }

    // ---------- Download robusto ----------

    data class DownloadResult(val failed: Set<Int>, val gone: Set<Int>)

    /**
     * Baixa os detalhes (4 em paralelo) e depois tenta de novo, em fila, os que falharam:
     * conexão instável, limite do TMDB ou rede cortada com a tela apagada.
     */
    private suspend fun downloadDetails(ids: List<Int>, title: String, force: Boolean = false): DownloadResult {
        val semaphore = Semaphore(4)
        val done = AtomicInteger(0)
        val failed: MutableSet<Int> = ConcurrentHashMap.newKeySet()
        val gone: MutableSet<Int> = ConcurrentHashMap.newKeySet()

        suspend fun tryOne(id: Int) {
            val error = runCatching { library.ensureStored(id, force) }.exceptionOrNull() ?: return
            if (error is CancellationException) throw error
            if (error is HttpException && error.code() == 404) gone += id else failed += id
        }

        _progress.value = OperationProgress(title, 0, ids.size)
        coroutineScope {
            ids.map { id ->
                async {
                    semaphore.withPermit {
                        tryOne(id)
                        _progress.value = OperationProgress(title, done.incrementAndGet(), ids.size)
                    }
                }
            }.awaitAll()
        }

        var round = 1
        while (failed.isNotEmpty() && round <= 4) {
            val retry = failed.toList()
            failed.clear()
            waitForNetwork()
            delay(1_500L * round)
            retry.forEachIndexed { i, id ->
                _progress.value = OperationProgress(str(R.string.op_retry_round, title, round), i + 1, retry.size)
                tryOne(id)
            }
            round++
        }
        return DownloadResult(failed.toSet(), gone.toSet())
    }

    private suspend fun waitForNetwork(maxMs: Long = 90_000) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        var waited = 0L
        while (waited < maxMs) {
            val online = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            } else {
                @Suppress("DEPRECATION")
                cm.activeNetworkInfo?.isConnected == true
            }
            if (online) return
            _progress.value = OperationProgress(str(R.string.waiting_internet_connection))
            delay(3_000)
            waited += 3_000
        }
    }

    // ---------- Notas do IMDb / Metacritic ----------

    /** Baixa as notas do OMDb para os filmes da biblioteca que ainda não têm (respeita a cota diária). */
    fun fetchExternalRatings(limit: Int = 900) = runOperation(str(R.string.downloading_imdb_metacritic_ratings)) {
        if (!ratings.hasKey) error(str(R.string.set_up_omdb_key_first))
        val known = dao.getAllRatings().filter { System.currentTimeMillis() - it.fetchedAt < RatingsRepository.MAX_AGE_MS }
            .map { it.movieId }.toHashSet()
        val watchedIds = dao.getAllWatches().map { it.movieId }.toHashSet()
        val todo = dao.getAll()
            .filter { !it.imdbId.isNullOrBlank() && it.id !in known }
            .sortedByDescending { (if (it.id in watchedIds) 2 else 0) + (if (it.inWatchlist) 1 else 0) }
            .take(limit)
        if (todo.isEmpty()) return@runOperation str(R.string.all_ratings_are_already_up)
        var processed = 0
        var saved = 0
        var notFound = 0
        var failed = 0
        var blocked: String? = null
        _progress.value = OperationProgress(str(R.string.downloading_imdb_metacritic_ratings), 0, todo.size)
        for (m in todo) {
            when (val status = ratings.refreshIfNeeded(m.id, m.imdbId)) {
                RatingSyncStatus.Saved -> saved++
                RatingSyncStatus.NotFound -> notFound++
                RatingSyncStatus.NetworkError -> failed++
                is RatingSyncStatus.Blocked -> {
                    blocked = status.reason
                    break
                }
                RatingSyncStatus.Cached, RatingSyncStatus.Skipped -> Unit
            }
            processed++
            _progress.value = OperationProgress(str(R.string.downloading_imdb_metacritic_ratings), processed, todo.size)
        }
        buildList {
            if (blocked != null) {
                add(str(R.string.rep_ratings_stopped, Fmt.number(saved), Fmt.number(todo.size), blocked))
            } else {
                add(str(R.string.rep_ratings_downloaded, pl(R.plurals.movies, saved)))
            }
            if (notFound > 0) add(str(R.string.rep_ratings_not_found, Fmt.number(notFound)))
            if (failed > 0) add(str(R.string.rep_ratings_failed, Fmt.number(failed)))
        }.joinToString("\n")
    }

    // ---------- Letterboxd ----------

    fun importLetterboxd(uri: Uri) = runOperation(str(R.string.reading_letterboxd_export)) {
        val name = displayName(uri)?.lowercase().orEmpty()
        val bytes = readBytes(uri)
        val isZip = name.endsWith(".zip") ||
            (bytes.size > 3 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte())
        val files = if (isZip) unzipCsvs(bytes) else mapOf(name.ifBlank { "watched.csv" } to bytes.toString(Charsets.UTF_8))
        val data = LetterboxdParser.parse(files)
        if (data.isEmpty()) {
            error(str(R.string.no_data_found_select_zip))
        }

        // 1) Encontrar cada filme no TMDB.
        val keys = data.allKeys
        val resolved = ConcurrentHashMap<LbKey, Int>()
        val done = AtomicInteger(0)
        val semaphore = Semaphore(4)
        _progress.value = OperationProgress(str(R.string.looking_up_movies_tmdb), 0, keys.size)
        coroutineScope {
            keys.map { key ->
                async {
                    semaphore.withPermit {
                        val id = runCatching { resolveId(key.name, key.year) }.getOrNull()
                        if (id != null) resolved[key] = id
                        _progress.value = OperationProgress(str(R.string.looking_up_movies_tmdb), done.incrementAndGet(), keys.size)
                    }
                }
            }.awaitAll()
        }

        // 2) Baixar detalhes (elenco, gêneros...) para as estatísticas.
        val ids = resolved.values.distinct()
        val download = downloadDetails(ids, str(R.string.downloading_movie_details))
        val stored = dao.getAll().map { it.id }.toHashSet()

        // 3) Aplicar exibições, notas e lista.
        _progress.value = OperationProgress(str(R.string.saving_library))
        val existingWatches = dao.getAllWatches()
        val watchDays = existingWatches.map { it.movieId to Fmt.toLocalDate(it.watchedAt) }.toHashSet()
        val moviesWithWatch = existingWatches.map { it.movieId }.toHashSet()
        val newWatches = mutableListOf<WatchEntity>()
        val today = LocalDate.now()

        fun addWatch(id: Int, date: LocalDate) {
            if (watchDays.add(id to date)) {
                newWatches += WatchEntity(movieId = id, watchedAt = Fmt.noonEpoch(date))
                moviesWithWatch += id
            }
        }

        val diaryKeys = HashSet<LbKey>()
        data.diary.forEach { row ->
            val id = resolved[row.key] ?: return@forEach
            if (id !in stored) return@forEach
            diaryKeys += row.key
            addWatch(id, row.date ?: today)
        }
        data.watched.forEach { row ->
            val id = resolved[row.key] ?: return@forEach
            if (id !in stored || row.key in diaryKeys || id in moviesWithWatch) return@forEach
            addWatch(id, row.date ?: today)
        }

        val ratingById = HashMap<Int, Int>()
        (data.diary + data.ratings).forEach { row ->
            val id = resolved[row.key] ?: return@forEach
            val r = row.rating ?: return@forEach
            if (r > 0) ratingById[id] = (r * 2).roundToInt().coerceIn(1, 10)
        }

        var watchlistCount = 0
        db.withTransaction {
            dao.insertWatches(newWatches)
            val now = System.currentTimeMillis()
            ratingById.forEach { (id, r) -> if (id in stored) dao.setRating(id, r, now) }
            data.watchlist.forEach { row ->
                val id = resolved[row.key] ?: return@forEach
                if (id in stored && id !in moviesWithWatch) {
                    dao.setWatchlist(id, true, row.date?.let { Fmt.noonEpoch(it) } ?: now)
                    watchlistCount++
                }
            }
        }

        val missing = keys.filter { !resolved.containsKey(it) }
        buildList {
            add(str(R.string.rep_lb_recognized, Fmt.number(resolved.size), Fmt.number(keys.size)))
            add(str(R.string.rep_watches_count, Fmt.number(newWatches.size)))
            add(str(R.string.rep_ratings_count, Fmt.number(ratingById.size)))
            add(str(R.string.rep_watchlist_count, Fmt.number(watchlistCount)))
            if (download.failed.isNotEmpty()) add(str(R.string.rep_failed_retry, Fmt.number(download.failed.size)))
            if (missing.isNotEmpty()) {
                add(str(R.string.rep_not_found, listWithMore(missing.map { k -> if (k.year != null) "${k.name} (${k.year})" else k.name }, 5)))
            }
        }.joinToString("\n")
    }

    private suspend fun resolveId(name: String, year: Int?): Int? {
        val exact = movies.searchMovies(name, 1, year).results
        if (exact.isNotEmpty()) {
            return (exact.firstOrNull { it.title.equals(name, true) || it.originalTitle.equals(name, true) } ?: exact.first()).id
        }
        if (year == null) return null
        val loose = movies.searchMovies(name, 1, null).results
        return loose.firstOrNull { r ->
            val y = Fmt.year(r.releaseDate)?.toIntOrNull()
            y != null && abs(y - year) <= 1
        }?.id
    }

    private fun unzipCsvs(bytes: ByteArray): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val skipFolders = listOf("deleted/", "orphaned/", "lists/", "likes/")
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val path = entry.name.lowercase()
                val base = path.substringAfterLast('/')
                if (!entry.isDirectory && base.endsWith(".csv") && skipFolders.none { path.contains(it) } && base !in out) {
                    out[base] = zis.readBytes().toString(Charsets.UTF_8)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return out
    }

    // ---------- Manutenção ----------

    fun refreshMetadata() = runOperation(str(R.string.updating_metadata)) {
        val all = dao.getAll().map { it.id }
        val result = downloadDetails(all, str(R.string.updating_metadata), force = true)
        val bad = result.failed.size + result.gone.size
        str(R.string.rep_metadata_updated, Fmt.number(all.size - bad), Fmt.number(all.size)) +
            if (result.failed.isNotEmpty()) "\n" + str(R.string.rep_metadata_failed, Fmt.number(result.failed.size)) else ""
    }

    fun clearAll() = runOperation(str(R.string.deleting_data)) {
        library.clearAll()
        str(R.string.all_data_has_been_deleted)
    }

    // ---------- Utilidades ----------

    /** "A, B, C e mais 4" no idioma do app. */
    private fun listWithMore(items: List<String>, max: Int): String {
        val shown = items.take(max).joinToString()
        return if (items.size > max) str(R.string.list_and_more, shown, Fmt.number(items.size - max)) else shown
    }

    private fun readBytes(uri: Uri): ByteArray =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error(str(R.string.couldn_t_read_file))

    private fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
