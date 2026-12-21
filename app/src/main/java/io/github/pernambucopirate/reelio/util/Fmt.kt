// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.util

import android.text.format.DateFormat
import io.github.pernambucopirate.reelio.R
import io.github.pernambucopirate.reelio.i18n.L
import io.github.pernambucopirate.reelio.i18n.pl
import io.github.pernambucopirate.reelio.i18n.str
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.Period
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** Formatação de números, datas e durações no idioma escolhido no app. */
object Fmt {
    private val loc: Locale get() = L.locale

    // Formatadores refeitos só quando o idioma muda.
    private var cachedFor: Locale? = null
    private lateinit var dateFmt: DateTimeFormatter
    private lateinit var shortFmt: DateTimeFormatter
    private lateinit var dayMonthFmt: DateTimeFormatter
    private lateinit var monthYearFmt: DateTimeFormatter
    private lateinit var timeFmt: DateTimeFormatter

    private fun best(skeleton: String, fallback: FormatStyle): DateTimeFormatter =
        runCatching { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(loc, skeleton), loc) }
            .getOrElse { DateTimeFormatter.ofLocalizedDate(fallback).withLocale(loc) }

    @Synchronized
    private fun ensure() {
        if (cachedFor == loc) return
        dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(loc)
        shortFmt = best("ddMMyyyy", FormatStyle.SHORT)
        dayMonthFmt = best("dMMM", FormatStyle.MEDIUM)
        monthYearFmt = best("MMMMyyyy", FormatStyle.LONG)
        timeFmt = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(loc)
        cachedFor = loc
    }

    fun runtime(minutes: Int): String {
        if (minutes <= 0) return ""
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> str(R.string.fmt_runtime_m, number(m))
            m == 0 -> str(R.string.fmt_runtime_h, number(h))
            else -> str(R.string.fmt_runtime_hm, number(h), number(m))
        }
    }

    /** "12,5 h" ou "1.234 h". */
    fun hours(minutes: Long): String {
        val h = minutes / 60.0
        return str(R.string.fmt_hours, if (h < 100) decimal1(h) else number(Math.round(h)))
    }

    /** "3 dias, 4 h e 12 min". */
    fun durationVerbose(minutes: Long): String {
        if (minutes <= 0) return str(R.string.fmt_minutes, number(0))
        val d = minutes / 1440
        val h = (minutes % 1440) / 60
        val m = minutes % 60
        val parts = buildList {
            if (d > 0) add(pl(R.plurals.days, d.toInt()))
            if (h > 0) add(str(R.string.fmt_hours, number(h)))
            if (m > 0) add(str(R.string.fmt_minutes, number(m)))
        }
        return when (parts.size) {
            1 -> parts[0]
            2 -> str(R.string.fmt_join2, parts[0], parts[1])
            else -> str(R.string.fmt_join3, parts[0], parts[1], parts[2])
        }
    }

    fun date(d: LocalDate?): String {
        ensure()
        return d?.format(dateFmt) ?: "—"
    }

    fun shortDate(d: LocalDate?): String {
        ensure()
        return d?.format(shortFmt) ?: "—"
    }

    fun dayMonth(d: LocalDate): String {
        ensure()
        return d.format(dayMonthFmt)
    }

    fun time(epochMs: Long): String {
        ensure()
        return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalTime()
            .withSecond(0).withNano(0).format(timeFmt)
    }

    fun time(t: LocalTime): String {
        ensure()
        return t.format(timeFmt)
    }

    fun monthYear(ym: YearMonth): String {
        ensure()
        return ym.atDay(1).format(monthYearFmt).cap()
    }

    fun monthShort(month: Int): String =
        Month.of(month).getDisplayName(TextStyle.SHORT_STANDALONE, loc).trimEnd('.').let {
            // Alguns idiomas devolvem só o número no formato "standalone"; usa o normal nesse caso.
            if (it.all { c -> c.isDigit() }) Month.of(month).getDisplayName(TextStyle.SHORT, loc).trimEnd('.') else it
        }

    fun weekdayShort(d: LocalDate): String =
        d.dayOfWeek.getDisplayName(TextStyle.SHORT, loc).trimEnd('.').cap()

    fun weekdayFull(d: LocalDate): String =
        d.dayOfWeek.getDisplayName(TextStyle.FULL, loc).cap()

    fun number(n: Number): String = NumberFormat.getIntegerInstance(loc).format(n)

    fun decimal1(v: Double): String {
        val f = NumberFormat.getNumberInstance(loc)
        f.minimumFractionDigits = 1
        f.maximumFractionDigits = 1
        return f.format(v)
    }

    fun score(v: Double): String = decimal1(v)

    /** 2.345.678 -> "2,3 mi"; 45.300 -> "45 mil". */
    fun compact(n: Long): String = when {
        n >= 1_000_000 -> str(R.string.fmt_compact_million, decimal1(n / 1e6))
        n >= 10_000 -> str(R.string.fmt_compact_thousand, number(Math.round(n / 1e3)))
        else -> number(n)
    }

    /** Valores do TMDB são sempre em dólares americanos. */
    fun money(v: Long): String {
        if (v <= 0) return "—"
        val d = v.toDouble()
        return when {
            d >= 1e9 -> str(R.string.fmt_money_billion, decimal1(d / 1e9))
            d >= 1e6 -> str(R.string.fmt_money_million, decimal1(d / 1e6))
            d >= 1e3 -> str(R.string.fmt_money_thousand, number(Math.round(d / 1e3)))
            else -> str(R.string.fmt_money, number(v))
        }
    }

    fun language(code: String?): String {
        if (code.isNullOrBlank()) return "—"
        val name = Locale.forLanguageTag(code).getDisplayLanguage(loc)
        return if (name.isBlank() || name.equals(code, ignoreCase = true)) code.uppercase(Locale.ROOT) else name.cap()
    }

    fun country(code: String?): String {
        if (code.isNullOrBlank()) return "—"
        val name = runCatching { Locale("", code).getDisplayCountry(loc) }.getOrNull()
        return if (name.isNullOrBlank()) code else name
    }

    fun parseDate(s: String?): LocalDate? {
        if (s.isNullOrBlank() || s.length < 10) return null
        return runCatching { LocalDate.parse(s.substring(0, 10)) }.getOrNull()
    }

    fun year(s: String?): String? {
        if (s == null || s.length < 4) return null
        val y = s.substring(0, 4)
        return if (y.all { it.isDigit() }) y else null
    }

    fun toLocalDate(epochMs: Long): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Meio-dia local do dia informado, evita "pular" de data com fuso horário. */
    fun noonEpoch(d: LocalDate): Long =
        d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun age(birth: LocalDate, end: LocalDate = LocalDate.now()): Int = Period.between(birth, end).years

    fun relativeDays(target: LocalDate, today: LocalDate = LocalDate.now()): String {
        val days = java.time.temporal.ChronoUnit.DAYS.between(today, target)
        return when {
            days == 0L -> str(R.string.rel_today)
            days == 1L -> str(R.string.rel_tomorrow)
            days == -1L -> str(R.string.rel_yesterday)
            days > 1 -> pl(R.plurals.rel_in_days, days.toInt())
            else -> pl(R.plurals.rel_days_ago, (-days).toInt())
        }
    }

    private fun String.cap(): String =
        replaceFirstChar { if (it.isLowerCase()) it.titlecase(loc) else it.toString() }
}
