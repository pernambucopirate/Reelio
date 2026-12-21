// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.ui.screens.onboarding

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import io.github.pernambucopirate.reelio.i18n.LocaleHelper
import io.github.pernambucopirate.reelio.ui.findActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.pernambucopirate.reelio.ui.LocalAppContainer
import io.github.pernambucopirate.reelio.ui.safeOpen
import kotlinx.coroutines.launch

@Composable
fun ApiKeyScreen() {
    val container = LocalAppContainer.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var key by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var showLanguages by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Em tablets e na horizontal o conteúdo fica numa coluna centralizada e legível.
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        Modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { showLanguages = true }) {
                Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(LocaleHelper.currentName(context, str(R.string.language_system)))
            }
        }
        Icon(Icons.Filled.Theaters, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Text(str(R.string.welcome_reelio), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            str(R.string.movie_diary_detailed_stats_movie),
            style = MaterialTheme.typography.bodyLarge,
        )
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(str(R.string.how_get_key_2_minutes), fontWeight = FontWeight.SemiBold)
                Text(str(R.string.t_1_create_free_account_at))
                Text(str(R.string.t_2_go_settings_api_request))
                Text(str(R.string.t_3_copy_api_key_api))
            }
        }
        OutlinedButton(onClick = { uriHandler.safeOpen("https://www.themoviedb.org/settings/api") }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Link, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(str(R.string.open_tmdb_api_page))
        }
        val err = error
        OutlinedTextField(
            value = key,
            onValueChange = {
                key = it.trim()
                error = null
            },
            label = { Text(str(R.string.api_key_read_access_token)) },
            leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
            singleLine = true,
            isError = err != null,
            supportingText = if (err != null) { { Text(err) } } else null,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                scope.launch {
                    loading = true
                    val result = container.movies.validateKey(key)
                    if (result == null) container.saveTmdbKey(key) else error = result
                    loading = false
                }
            },
            enabled = key.isNotBlank() && !loading,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(str(R.string.validate_start))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                str(R.string.app_uses_tmdb_api_but),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    }

    if (showLanguages) {
        AlertDialog(
            onDismissRequest = { showLanguages = false },
            title = { Text(str(R.string.app_language)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    (listOf("" to str(R.string.language_system)) + LocaleHelper.LANGUAGES.map { it.tag to it.nativeName }).forEach { (tag, name) ->
                        TextButton(
                            onClick = {
                                showLanguages = false
                                if (tag != LocaleHelper.savedTag(context)) context.findActivity()?.let { LocaleHelper.change(it, tag) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(name, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguages = false }) { Text(str(R.string.close)) } },
        )
    }
}
