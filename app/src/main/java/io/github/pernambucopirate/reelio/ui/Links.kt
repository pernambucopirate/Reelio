// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import io.github.pernambucopirate.reelio.R
import io.github.pernambucopirate.reelio.i18n.str

/** Endereços públicos do projeto. Troque aqui se o repositório mudar de lugar. */
object Links {
    const val GITHUB = "https://github.com/pernambucopirate/Reelio"
    const val ISSUES = "$GITHUB/issues"
    const val PRIVACY = "$GITHUB/blob/main/PRIVACY.md"
    const val KOFI = "https://ko-fi.com/pernambucopirate"
    const val PIX_KEY = "7794a7c2-b1c8-4f7a-af95-3ae05116a46c"
}

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

fun openUrl(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        copyText(ctx, url, str(R.string.link_copied))
    }
}

fun copyText(ctx: Context, text: String, toast: String = str(R.string.copied)) {
    val cm = ContextCompat.getSystemService(ctx, ClipboardManager::class.java) ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Reelio", text))
    // O Android 13+ já mostra um aviso próprio ao copiar.
    if (Build.VERSION.SDK_INT < 33) Toast.makeText(ctx, toast, Toast.LENGTH_SHORT).show()
}
