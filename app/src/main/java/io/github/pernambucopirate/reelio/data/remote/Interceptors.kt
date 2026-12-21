// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.remote

import io.github.pernambucopirate.reelio.di.RuntimeConfig
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Aceita tanto a "Chave da API" (v3, 32 caracteres) quanto o "Token de leitura" (v4, JWT que começa com eyJ).
 * Também injeta o idioma configurado quando a requisição não informa um.
 */
class TmdbAuthInterceptor(private val config: RuntimeConfig) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val key = config.tmdbKey.trim()
        val urlBuilder = original.url.newBuilder()
        if (original.url.queryParameter("language") == null) {
            urlBuilder.addQueryParameter("language", config.language)
        }
        val requestBuilder = original.newBuilder()
        if (key.startsWith("eyJ")) {
            requestBuilder.header("Authorization", "Bearer $key")
        } else if (key.isNotEmpty()) {
            urlBuilder.addQueryParameter("api_key", key)
        }
        requestBuilder.header("Accept", "application/json")
        return chain.proceed(requestBuilder.url(urlBuilder.build()).build())
    }
}

/** Tenta de novo quando o TMDB responde 429 (limite de requisições). */
class RetryOn429Interceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        var tries = 0
        while (response.code == 429 && tries < 3) {
            val waitMs = response.header("Retry-After")?.toLongOrNull()?.times(1000) ?: (600L * (tries + 1))
            response.close()
            try {
                Thread.sleep(waitMs.coerceAtMost(5_000))
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                break
            }
            tries++
            response = chain.proceed(chain.request())
        }
        return response
    }
}
