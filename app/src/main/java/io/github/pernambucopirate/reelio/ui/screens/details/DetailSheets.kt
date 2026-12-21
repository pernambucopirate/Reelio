// SPDX-License-Identifier: GPL-3.0-or-later
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.pernambucopirate.reelio.ui.screens.details

import io.github.pernambucopirate.reelio.i18n.pl

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.pernambucopirate.reelio.data.MovieDetailsUi
import io.github.pernambucopirate.reelio.data.local.UserListEntity
import io.github.pernambucopirate.reelio.data.local.WatchEntity
import io.github.pernambucopirate.reelio.util.Fmt
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
internal fun WatchSheet(
    ui: MovieDetailsUi,
    watches: List<WatchEntity>,
    onDismiss: () -> Unit,
    onAdd: (at: Long, count: Int, dateUnknown: Boolean) -> Unit,
    onRemove: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPicker by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(1) }
    val today = LocalDate.now()
    val release = ui.localReleaseDate ?: ui.releaseDate

    fun add(at: Long, unknown: Boolean = false) {
        onAdd(at, count, unknown)
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(
                if (watches.isEmpty()) str(R.string.when_did_you_watch) else str(R.string.watched_again),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (watches.isEmpty()) ui.title else str(R.string.already_seen, ui.title, watches.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(12.dp))
            // Quantas exibições registrar de uma vez.
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Replay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(str(R.string.how_many_times), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        if (count == 1) str(R.string.one_watch) else pl(R.plurals.watches_same_date, count),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(onClick = { if (count > 1) count-- }, enabled = count > 1) {
                    Icon(Icons.Filled.Remove, contentDescription = str(R.string.fewer))
                }
                Text(
                    "$count",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(40.dp),
                )
                FilledTonalIconButton(onClick = { if (count < 50) count++ }, enabled = count < 50) {
                    Icon(Icons.Filled.Add, contentDescription = str(R.string.more))
                }
            }

            Spacer(Modifier.height(8.dp))
            WatchOption(Icons.Filled.Schedule, str(R.string.now), Fmt.date(today)) { add(System.currentTimeMillis()) }
            WatchOption(Icons.Filled.History, str(R.string.yesterday), Fmt.date(today.minusDays(1))) { add(Fmt.noonEpoch(today.minusDays(1))) }
            if (release != null && !release.isAfter(today)) {
                WatchOption(Icons.Filled.Theaters, str(R.string.release_date), Fmt.date(release)) { add(Fmt.noonEpoch(release)) }
            }
            WatchOption(Icons.Filled.CalendarMonth, str(R.string.pick_date), null) { showPicker = true }
            WatchOption(
                Icons.Filled.EventBusy,
                str(R.string.i_don_t_remember_date),
                str(R.string.counts_toward_totals_rewatches_but),
            ) { add(0L, unknown = true) }

            if (watches.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Text(
                    str(R.string.logged_watches, watches.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                watches.forEachIndexed { index, w ->
                    val d = Fmt.toLocalDate(w.watchedAt)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${str(R.string.fmt_watch_ordinal, Fmt.number(watches.size - index))} · " + if (w.dateUnknown) str(R.string.unknown_date) else "${Fmt.weekdayShort(d)}, ${Fmt.date(d)}",
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onRemove(w.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = str(R.string.remove))
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        val todayUtc = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayUtc,
            yearRange = 1900..today.year,
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = pickerState.selectedDateMillis
                    showPicker = false
                    if (millis != null) {
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        add(Fmt.noonEpoch(date))
                    } else {
                        onDismiss()
                    }
                }) { Text(str(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text(str(R.string.cancel)) } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun WatchOption(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun ListsSheet(
    lists: List<UserListEntity>,
    selected: Set<Long>,
    onDismiss: () -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onCreate: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(str(R.string.lists), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (lists.isEmpty()) {
                Text(str(R.string.you_don_t_have_any), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            lists.forEach { l ->
                val checked = l.id in selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggle(l.id, !checked) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = { onToggle(l.id, it) })
                    Text(l.name, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(str(R.string.new_list)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        onCreate(newName.trim())
                        newName = ""
                    },
                ) { Icon(Icons.Filled.Add, contentDescription = str(R.string.create_list)) }
            }
        }
    }
}
