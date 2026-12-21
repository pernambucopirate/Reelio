// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.util

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

fun Throwable.toUserMessage(): String = when (this) {
    is HttpException -> when (code()) {
        401 -> str(R.string.invalid_expired_tmdb_api_key)
        404 -> str(R.string.not_found_tmdb)
        429 -> str(R.string.too_many_requests_tmdb_try)
        in 500..599 -> str(R.string.tmdb_having_trouble_right_now, code())
        else -> str(R.string.server_error, code())
    }
    is UnknownHostException, is ConnectException -> str(R.string.no_internet_connection)
    is SocketTimeoutException -> str(R.string.connection_took_too_long_try)
    is IOException -> str(R.string.err_network, message ?: str(R.string.err_unknown_reason))
    is SerializationException -> str(R.string.unexpected_response_from_server)
    else -> message ?: str(R.string.unexpected_error)
}
