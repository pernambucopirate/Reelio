// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.i18n

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import io.github.pernambucopirate.reelio.MainActivity
import java.util.Locale

/**
 * Idioma da interface escolhido dentro do app. Funciona do Android 5 ao 17:
 * no 13+ também aparece em Configurações > Idiomas do app.
 */
object LocaleHelper {

    data class AppLanguage(val tag: String, val nativeName: String)

    /** "" = idioma do sistema. */
    val LANGUAGES = listOf(
        AppLanguage("pt-BR", "Português (Brasil)"),
        AppLanguage("en", "English"),
        AppLanguage("es", "Español"),
        AppLanguage("zh-CN", "中文（简体）"),
        AppLanguage("hi", "हिन्दी"),
        AppLanguage("fr", "Français"),
        AppLanguage("ar", "العربية"),
        AppLanguage("bn", "বাংলা"),
        AppLanguage("ru", "Русский"),
        AppLanguage("ur", "اردو"),
    )

    private const val PREFS = "reelio_locale"
    private const val KEY = "tag"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun savedTag(c: Context): String = prefs(c).getString(KEY, "").orEmpty()

    private fun systemLocale(): Locale {
        val cfg = Resources.getSystem().configuration
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= 24) cfg.locales[0] else cfg.locale
    }

    fun currentLocale(c: Context): Locale {
        val tag = savedTag(c)
        return if (tag.isBlank()) systemLocale() else Locale.forLanguageTag(tag)
    }

    /** Contexto com o idioma do app aplicado (Activity, Application, serviços). */
    fun wrap(base: Context): Context {
        val tag = savedTag(base)
        if (tag.isBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val cfg = Configuration(base.resources.configuration)
        if (Build.VERSION.SDK_INT >= 24) {
            cfg.setLocales(LocaleList(locale))
        } else {
            @Suppress("DEPRECATION")
            cfg.locale = locale
        }
        cfg.setLayoutDirection(locale)
        return base.createConfigurationContext(cfg)
    }

    /**
     * No Android 13+ a pessoa pode trocar o idioma pelas Configurações do sistema.
     * Retorna true se mudou em relação ao que o app tinha salvo.
     */
    fun syncFromSystem(c: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return false
        val lm = c.getSystemService(LocaleManager::class.java) ?: return false
        val sys = lm.applicationLocales
        val tag = if (sys.isEmpty) "" else sys[0].toLanguageTag()
        val saved = savedTag(c)
        if (tag == saved) return false
        // Etiquetas equivalentes ("pt-BR" x "pt-br") não contam como mudança.
        if (tag.isNotBlank() && saved.isNotBlank() && Locale.forLanguageTag(tag) == Locale.forLanguageTag(saved)) return false
        prefs(c).edit().putString(KEY, tag).commit()
        return true
    }

    /** Salva o idioma e reinicia o app para todos os textos (inclusive os já calculados) mudarem. */
    fun change(activity: Activity, tag: String) {
        prefs(activity).edit().putString(KEY, tag).commit()
        if (Build.VERSION.SDK_INT >= 33) {
            activity.getSystemService(LocaleManager::class.java)?.applicationLocales =
                if (tag.isBlank()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        }
        restart(activity)
    }

    fun restart(activity: Activity) {
        val intent = Intent(activity, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity.startActivity(intent)
        activity.finish()
        Runtime.getRuntime().exit(0)
    }

    /** Nome do idioma atual para mostrar nos ajustes. */
    fun currentName(c: Context, systemLabel: String): String {
        val tag = savedTag(c)
        if (tag.isBlank()) return systemLabel
        return LANGUAGES.firstOrNull { Locale.forLanguageTag(it.tag) == Locale.forLanguageTag(tag) }?.nativeName ?: tag
    }

    /** Código de idioma do TMDB para o idioma do app (ex.: pt-BR, en-US, zh-CN). */
    fun tmdbLanguage(locale: Locale): String {
        val lang = locale.language.ifBlank { "en" }
        if (locale.country.isNotBlank()) return "$lang-${locale.country}"
        return when (lang) {
            "pt" -> "pt-BR"
            "en" -> "en-US"
            "es" -> "es-MX"
            "zh" -> "zh-CN"
            "hi" -> "hi-IN"
            "fr" -> "fr-FR"
            "ar" -> "ar-SA"
            "bn" -> "bn-BD"
            "ru" -> "ru-RU"
            "ur" -> "ur-PK"
            else -> lang
        }
    }

    /** País do aparelho (para datas de estreia e onde assistir), com um padrão sensato. */
    fun deviceRegion(): String {
        val country = systemLocale().country
        if (country.length == 2) return country.uppercase(Locale.ROOT)
        return when (systemLocale().language) {
            "pt" -> "BR"; "es" -> "MX"; "zh" -> "CN"; "hi" -> "IN"; "fr" -> "FR"
            "ar" -> "SA"; "bn" -> "BD"; "ru" -> "RU"; "ur" -> "PK"; else -> "US"
        }
    }
}
