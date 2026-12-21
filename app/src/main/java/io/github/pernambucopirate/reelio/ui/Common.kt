// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.pernambucopirate.reelio.di.AppContainer

sealed interface Async<out T> {
    data object Loading : Async<Nothing>
    data class Success<T>(val data: T) : Async<T>
    data class Failure(val message: String) : Async<Nothing>
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

/** Cria um ViewModel com acesso ao container, com escopo da tela de navegação atual. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM,
): VM {
    val container = LocalAppContainer.current
    return viewModel<VM>(
        key = key,
        factory = viewModelFactory { initializer { create(container) } },
    )
}

fun UriHandler.safeOpen(url: String) {
    try {
        openUri(url)
    } catch (e: Exception) {
        // Nenhum app para abrir o link.
    }
}
