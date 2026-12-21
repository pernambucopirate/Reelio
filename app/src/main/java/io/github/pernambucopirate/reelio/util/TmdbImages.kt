// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.util

object TmdbImages {
    private const val BASE = "https://image.tmdb.org/t/p/"

    /** Tamanhos úteis: w92, w185, w342, w500, w780, w1280, original. */
    fun url(path: String?, size: String = "w342"): String? =
        if (path.isNullOrBlank()) null else BASE + size + path
}
