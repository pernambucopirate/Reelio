// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.backup

import io.github.pernambucopirate.reelio.util.Fmt
import java.time.LocalDate

/** Parser de CSV com suporte a aspas, vírgulas e quebras de linha dentro de campos. */
object Csv {
    fun parse(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        row.add(field.toString())
                        field.setLength(0)
                    }
                    '\n' -> {
                        row.add(field.toString())
                        field.setLength(0)
                        rows.add(row)
                        row = mutableListOf()
                    }
                    '\r' -> Unit
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows.filter { r -> r.any { it.isNotBlank() } }
    }
}

data class LbKey(val name: String, val year: Int?)

data class LbRow(
    val name: String,
    val year: Int?,
    val date: LocalDate?,
    val rating: Double?,
    val rewatch: Boolean,
) {
    val key: LbKey get() = LbKey(name, year)
}

data class LetterboxdData(
    val diary: List<LbRow>,
    val watched: List<LbRow>,
    val ratings: List<LbRow>,
    val watchlist: List<LbRow>,
) {
    fun isEmpty() = diary.isEmpty() && watched.isEmpty() && ratings.isEmpty() && watchlist.isEmpty()
    val allKeys: List<LbKey> get() = (diary + watched + ratings + watchlist).map { it.key }.distinct()
}

/**
 * Lê a exportação do Letterboxd (Configurações > Importar e exportar > Exportar seus dados).
 * Aceita diary.csv, watched.csv, ratings.csv e watchlist.csv.
 */
object LetterboxdParser {

    fun parse(files: Map<String, String>): LetterboxdData {
        val diary = mutableListOf<LbRow>()
        val watched = mutableListOf<LbRow>()
        val ratings = mutableListOf<LbRow>()
        val watchlist = mutableListOf<LbRow>()

        for ((fileName, content) in files) {
            val base = fileName.substringAfterLast('/').lowercase()
            if (base.startsWith("reviews") || base.startsWith("profile") || base.startsWith("comments")) continue
            val rows = Csv.parse(content.removePrefix("﻿"))
            if (rows.size < 2) continue
            val header = rows.first().map { it.trim().lowercase() }
            val iName = header.indexOf("name")
            if (iName < 0) continue
            val iYear = header.indexOf("year")
            val iDate = header.indexOf("date")
            val iWatched = header.indexOf("watched date")
            val iRating = header.indexOf("rating")
            val iRewatch = header.indexOf("rewatch")

            val parsed = rows.drop(1).mapNotNull { r ->
                val name = r.getOrNull(iName)?.trim().orEmpty()
                if (name.isEmpty()) return@mapNotNull null
                LbRow(
                    name = name,
                    year = r.getOrNull(iYear)?.trim()?.toIntOrNull(),
                    date = Fmt.parseDate(r.getOrNull(if (iWatched >= 0) iWatched else iDate)?.trim()),
                    rating = r.getOrNull(iRating)?.trim()?.replace(',', '.')?.toDoubleOrNull(),
                    rewatch = r.getOrNull(iRewatch)?.trim().equals("yes", ignoreCase = true),
                )
            }
            when {
                base.startsWith("diary") -> diary += parsed
                base.startsWith("watchlist") -> watchlist += parsed
                base.startsWith("ratings") -> ratings += parsed
                base.startsWith("watched") -> watched += parsed
                iWatched >= 0 -> diary += parsed
                iRating >= 0 -> ratings += parsed
                else -> watched += parsed
            }
        }
        return LetterboxdData(diary, watched, ratings, watchlist)
    }
}
