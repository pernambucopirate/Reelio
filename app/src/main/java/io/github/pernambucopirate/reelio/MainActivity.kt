// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.pernambucopirate.reelio.data.settings.AppSettings
import io.github.pernambucopirate.reelio.data.settings.ThemeMode
import io.github.pernambucopirate.reelio.i18n.LocaleHelper
import io.github.pernambucopirate.reelio.ui.ReelioNavHost
import io.github.pernambucopirate.reelio.ui.LocalAppContainer
import io.github.pernambucopirate.reelio.ui.screens.onboarding.ApiKeyScreen
import io.github.pernambucopirate.reelio.ui.theme.ReelioTheme

class MainActivity : ComponentActivity() {

    private val pendingMovieId = mutableStateOf<Int?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Idioma trocado nas Configurações do Android 13+: reinicia para aplicar em tudo.
        if (LocaleHelper.syncFromSystem(this)) {
            LocaleHelper.restart(this)
            return
        }
        enableEdgeToEdge()
        handleIntent(intent)
        val container = (application as ReelioApp).container

        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle<AppSettings?>(initialValue = null)
            val s = settings
            val maxRefresh = s?.maxRefreshRate ?: true
            LaunchedEffect(maxRefresh) { applyRefreshRate(maxRefresh) }
            // Tela acesa enquanto uma importação/atualização roda com o app aberto.
            val operation by container.backup.progress.collectAsStateWithLifecycle()
            val busy = operation != null
            LaunchedEffect(busy) {
                if (busy) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            CompositionLocalProvider(LocalAppContainer provides container) {
                ReelioTheme(
                    themeMode = s?.theme ?: ThemeMode.SYSTEM,
                    dynamicColor = s?.dynamicColor ?: false,
                    amoled = s?.amoled ?: false,
                ) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        when {
                            s == null -> Box(Modifier.fillMaxSize())
                            s.tmdbKey.isBlank() -> ApiKeyScreen()
                            else -> ReelioNavHost(
                                pendingMovieId = pendingMovieId.value,
                                onPendingConsumed = { pendingMovieId.value = null },
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Pede ao sistema o modo de tela com a maior taxa de atualização (120 Hz no Moto G86).
     * Sem isso, o modo "Automático" de alguns aparelhos pode deixar o app em 60 Hz.
     */
    @Suppress("DEPRECATION")
    private fun currentDisplay(): Display? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay

    private fun applyRefreshRate(max: Boolean) {
        // Modos de tela só existem a partir do Android 6.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val screen = currentDisplay() ?: return
        val current = screen.mode
        val best = screen.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate }
        val params = window.attributes
        if (max && best != null) {
            params.preferredDisplayModeId = best.modeId
            params.preferredRefreshRate = best.refreshRate
        } else {
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = 0f
        }
        window.attributes = params
    }

    override fun onResume() {
        super.onResume()
        // Alguns aparelhos voltam para 60 Hz ao trocar de app; reaplica.
        val max = (application as ReelioApp).container.config.maxRefreshRate
        applyRefreshRate(max)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val id = intent?.getIntExtra(EXTRA_MOVIE_ID, 0) ?: 0
        if (id > 0) {
            pendingMovieId.value = id
            intent?.removeExtra(EXTRA_MOVIE_ID)
        }
    }

    companion object {
        const val EXTRA_MOVIE_ID = "movie_id"
    }
}
