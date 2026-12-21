// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.i18n

import android.content.Context
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import io.github.pernambucopirate.reelio.util.Fmt
import java.util.Locale

/**
 * Acesso aos textos traduzidos fora e dentro do Compose (ViewModels, workers, serviços).
 * Usa o idioma escolhido no app, em qualquer versão do Android.
 */
object L {
    @Volatile private var res: Resources? = null

    @Volatile var locale: Locale = Locale.getDefault()
        private set

    fun init(context: Context) {
        val app = context.applicationContext ?: context
        locale = LocaleHelper.currentLocale(app)
        res = LocaleHelper.wrap(app).resources
    }

    private fun r(): Resources = res ?: Resources.getSystem()

    fun s(@StringRes id: Int): String = r().getString(id)

    fun s(@StringRes id: Int, vararg args: Any?): String = r().getString(id, *args)

    /** O primeiro argumento (%1$s) é sempre a quantidade já formatada no idioma. */
    fun p(@PluralsRes id: Int, count: Int, vararg extra: Any?): String =
        r().getQuantityString(id, count, Fmt.number(count), *extra)
}

fun str(@StringRes id: Int): String = L.s(id)

fun str(@StringRes id: Int, vararg args: Any?): String = L.s(id, *args)

fun pl(@PluralsRes id: Int, count: Int, vararg extra: Any?): String = L.p(id, count, *extra)
