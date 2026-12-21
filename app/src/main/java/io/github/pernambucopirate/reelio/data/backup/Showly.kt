// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.backup

import io.github.pernambucopirate.reelio.util.Fmt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

data class ShowlyMovie(val traktId: Long?, val tmdbId: Int?, val title: String, val date: LocalDate?)
data class ShowlyRating(val traktId: Long?, val tmdbId: Int?, val rating: Int)
data class ShowlyList(val name: String, val description: String, val tmdbIds: List<Int>)

data class ShowlyData(
    val history: List<ShowlyMovie>,
    val watchlist: List<ShowlyMovie>,
    val hidden: List<ShowlyMovie>,
    val ratings: List<ShowlyRating>,
    val lists: List<ShowlyList>,
) {
    fun isEmpty() = history.isEmpty() && watchlist.isEmpty() && ratings.isEmpty() && lists.isEmpty()
}

/**
 * Lê o backup do Showly (Ajustes › Backup e restauração › Exportar dados, arquivo showly_export_*.json).
 * Formato: { version, platform, createdAt, shows, movies: { cH, cW, cHid, pP, rM }, lists }.
 * Filmes: { id (Trakt), tmId (TMDB), t (título), a (data ISO) }. Notas: { id, tmId, r, rA }.
 */
object ShowlyParser {

    fun looksLikeShowly(root: JsonObject): Boolean {
        val movies = root["movies"] as? JsonObject ?: return false
        return listOf("cH", "cW", "cHid", "rM", "collectionHistory", "collectionWatchlist").any { it in movies }
    }

    fun parse(root: JsonObject): ShowlyData {
        val movies = root["movies"] as? JsonObject ?: JsonObject(emptyMap())
        val history = movieArray(movies, "cH", "collectionHistory")
        val watchlist = movieArray(movies, "cW", "collectionWatchlist")
        val hidden = movieArray(movies, "cHid", "collectionHidden")
        val ratings = array(movies, "rM", "ratingsMovies").mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val r = o.int("r", "rating") ?: return@mapNotNull null
            ShowlyRating(o.long("id", "traktId"), o.int("tmId", "tmdbId")?.takeIf { it > 0 }, r.coerceIn(1, 10))
        }

        // Trakt -> TMDB, para resolver itens de listas que só trazem o id do Trakt.
        val traktToTmdb = HashMap<Long, Int>()
        (history + watchlist + hidden).forEach { m -> if (m.traktId != null && m.tmdbId != null) traktToTmdb[m.traktId] = m.tmdbId }
        ratings.forEach { r -> if (r.traktId != null && r.tmdbId != null) traktToTmdb[r.traktId] = r.tmdbId }

        return ShowlyData(history, watchlist, hidden, ratings, parseLists(root["lists"], traktToTmdb))
    }

    private fun movieArray(movies: JsonObject, vararg keys: String): List<ShowlyMovie> =
        array(movies, *keys).mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            ShowlyMovie(
                traktId = o.long("id", "traktId"),
                tmdbId = o.int("tmId", "tmdbId")?.takeIf { it > 0 },
                title = o.string("t", "title").orEmpty(),
                date = parseDate(o.string("a", "addedAt", "updatedAt")),
            )
        }

    /** As listas do Showly não têm formato documentado: leitura tolerante, só filmes. */
    private fun parseLists(element: JsonElement?, traktToTmdb: Map<Long, Int>): List<ShowlyList> {
        val listsArray: List<JsonElement> = when (element) {
            is JsonArray -> element
            is JsonObject -> element.values.firstOrNull { it is JsonArray && it.isNotEmpty() && it.first() is JsonObject } as? JsonArray ?: emptyList()
            else -> emptyList()
        }
        return listsArray.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val name = o.string("n", "name", "title", "t")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val description = o.string("d", "description", "desc").orEmpty()
            val items = o.values.filterIsInstance<JsonArray>().flatten().mapNotNull { it as? JsonObject }
            val ids = items.mapNotNull { item ->
                val type = item.string("ty", "type", "tp", "mediaType")?.lowercase()
                if (type != null && type.contains("show")) return@mapNotNull null
                item.int("tmId", "tmdbId")?.takeIf { it > 0 }
                    ?: item.long("id", "traktId", "tId", "idTrakt")?.let { traktToTmdb[it] }
            }.distinct()
            ShowlyList(name, description, ids)
        }
    }

    private fun parseDate(s: String?): LocalDate? {
        if (s.isNullOrBlank()) return null
        val zone = ZoneId.systemDefault()
        return runCatching { Instant.parse(s).atZone(zone).toLocalDate() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(s).atZoneSameInstant(zone).toLocalDate() }.getOrNull()
            ?: Fmt.parseDate(s)
    }

    private fun array(o: JsonObject, vararg keys: String): List<JsonElement> =
        keys.firstNotNullOfOrNull { o[it] as? JsonArray } ?: emptyList()

    private fun JsonObject.primitive(vararg keys: String): JsonPrimitive? =
        keys.firstNotNullOfOrNull { this[it] as? JsonPrimitive }

    private fun JsonObject.string(vararg keys: String): String? = primitive(*keys)?.contentOrNull

    private fun JsonObject.long(vararg keys: String): Long? = primitive(*keys)?.contentOrNull?.toLongOrNull()

    private fun JsonObject.int(vararg keys: String): Int? = primitive(*keys)?.contentOrNull?.toDoubleOrNull()?.toInt()
}
