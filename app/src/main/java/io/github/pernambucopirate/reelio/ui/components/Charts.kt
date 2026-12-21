// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package io.github.pernambucopirate.reelio.ui.components

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.pl

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pernambucopirate.reelio.domain.CountEntry
import io.github.pernambucopirate.reelio.util.Fmt
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private fun CountEntry.value(useHours: Boolean): Float = if (useHours) minutes / 60f else count.toFloat()

private fun formatValue(v: Float, useHours: Boolean): String =
    if (useHours) {
        if (v >= 10f) Fmt.number(Math.round(v)) else Fmt.decimal1(v.toDouble())
    } else {
        Fmt.number(Math.round(v))
    }

/** Gráfico de barras verticais. Rola na horizontal quando as barras não cabem. */
@Composable
fun VerticalBarChart(
    entries: List<CountEntry>,
    modifier: Modifier = Modifier,
    useHours: Boolean = false,
    barColor: Color = MaterialTheme.colorScheme.primary,
    chartHeight: Dp = 140.dp,
) {
    if (entries.isEmpty()) return
    val values = entries.map { it.value(useHours) }
    val max = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
    val longestLabel = entries.maxOf { it.label.length }
    val minColWidth = (longestLabel * 7 + 6).coerceAtLeast(24).dp
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val spacing = 4.dp
        val needed = minColWidth * entries.size + spacing * (entries.size - 1)
        val scrollable = needed > maxWidth
        val rowModifier = if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth()
        Row(
            rowModifier.height(chartHeight + 48.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.Bottom,
        ) {
            entries.forEachIndexed { i, e ->
                val v = values[i]
                val colModifier = if (scrollable) Modifier.width(minColWidth) else Modifier.weight(1f)
                Column(
                    colModifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Área das barras: ocupa o espaço que sobra; valor + barra nunca passam dela.
                    Column(
                        Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Text(
                            if (v > 0f) formatValue(v, useHours) else "",
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Box(
                            Modifier
                                .fillMaxWidth(0.72f)
                                .fillMaxHeight((v / max).coerceIn(0.015f, 1f))
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (v > 0f) barColor else barColor.copy(alpha = 0.15f)),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        e.label,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Ranking com barras horizontais (gêneros, países, estúdios...). */
@Composable
fun RankedBars(
    entries: List<CountEntry>,
    modifier: Modifier = Modifier,
    useHours: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary,
    valueText: (CountEntry) -> String = { e ->
        if (useHours) Fmt.hours(e.minutes) else pl(R.plurals.movies, e.count)
    },
    onClick: ((CountEntry) -> Unit)? = null,
) {
    val max = entries.maxOfOrNull { it.value(useHours) }?.coerceAtLeast(0.01f) ?: 1f
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        entries.forEach { e ->
            val rowModifier = if (onClick != null) Modifier.clickable { onClick(e) } else Modifier
            Column(rowModifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        e.label,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(valueText(e), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth((e.value(useHours) / max).coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
        }
    }
}

/** Rosca (donut) com legenda ao lado. */
@Composable
fun DonutChart(
    values: List<Float>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    thickness: Dp = 22.dp,
    center: @Composable () -> Unit = {},
) {
    val total = values.sum().takeIf { it > 0f } ?: 1f
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            val stroke = thickness.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            var start = -90f
            values.forEachIndexed { i, v ->
                val sweep = 360f * v / total
                drawArc(
                    color = colors[i % colors.size],
                    startAngle = start,
                    sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = arcSize,
                    style = Stroke(width = stroke),
                )
                start += sweep
            }
        }
        center()
    }
}

@Composable
fun LegendItem(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(6.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Mapa de calor estilo GitHub: um quadrado por dia nas últimas 53 semanas. */
@Composable
fun ActivityHeatmap(dayCounts: Map<LocalDate, Int>, end: LocalDate, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val start = end.minusWeeks(52).with(DayOfWeek.MONDAY)
    val weeks = (ChronoUnit.DAYS.between(start, end) / 7 + 1).toInt()
    val cell = 12.dp
    val gap = 3.dp
    val top = 16.dp
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }

    Box(modifier.fillMaxWidth().horizontalScroll(scroll)) {
        Canvas(Modifier.width((cell + gap) * weeks).height(top + (cell + gap) * 7).graphicsLayer()) {
            val c = cell.toPx()
            val g = gap.toPx()
            val t = top.toPx()
            var day = start
            var lastMonth = -1
            while (!day.isAfter(end)) {
                val week = (ChronoUnit.DAYS.between(start, day) / 7).toInt()
                val row = day.dayOfWeek.value - 1
                val x = week * (c + g)
                val y = t + row * (c + g)
                val n = dayCounts[day] ?: 0
                val fill = when {
                    n <= 0 -> empty
                    n == 1 -> color.copy(alpha = 0.45f)
                    n == 2 -> color.copy(alpha = 0.72f)
                    else -> color
                }
                drawRoundRect(color = fill, topLeft = Offset(x, y), size = Size(c, c), cornerRadius = CornerRadius(c * 0.25f))
                if (row == 0 && day.dayOfMonth <= 7 && day.monthValue != lastMonth) {
                    lastMonth = day.monthValue
                    drawText(
                        textMeasurer = textMeasurer,
                        text = Fmt.monthShort(day.monthValue),
                        topLeft = Offset(x, 0f),
                        style = TextStyle(fontSize = 10.sp, color = labelColor),
                    )
                }
                day = day.plusDays(1)
            }
        }
    }
}
