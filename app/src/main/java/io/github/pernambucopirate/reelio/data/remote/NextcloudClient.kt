// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.remote

import io.github.pernambucopirate.reelio.R

import io.github.pernambucopirate.reelio.i18n.str

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/** Backup no Nextcloud via WebDAV, na pasta "Reelio" do usuário. */
class NextcloudClient(private val client: OkHttpClient) {

    data class Account(val url: String, val user: String, val password: String) {
        val isSet: Boolean get() = url.isNotBlank() && user.isNotBlank() && password.isNotBlank()
    }

    /** Aceita "cloud.exemplo.com", "https://cloud.exemplo.com/nextcloud" ou o link da interface web. */
    private fun userUrl(a: Account): HttpUrl {
        var base = a.url.trim().trimEnd('/')
        if (!base.startsWith("http://") && !base.startsWith("https://")) base = "https://$base"
        base = base.substringBefore("/index.php").substringBefore("/remote.php").trimEnd('/')
        return base.toHttpUrl().newBuilder()
            .addPathSegments("remote.php/dav/files")
            .addPathSegment(a.user.trim())
            .build()
    }

    private fun folderUrl(a: Account, folder: String = FOLDER): HttpUrl = userUrl(a).newBuilder().addPathSegment(folder).build()

    private fun request(a: Account, url: HttpUrl): Request.Builder =
        Request.Builder().url(url).header("Authorization", Credentials.basic(a.user.trim(), a.password.trim()))

    /** null = conexão ok; senão, a mensagem de erro. */
    suspend fun test(a: Account): String? = withContext(Dispatchers.IO) {
        try {
            val req = request(a, userUrl(a)).header("Depth", "0").method("PROPFIND", null).build()
            client.newCall(req).execute().use { r ->
                when {
                    r.code == 207 || r.isSuccessful -> null
                    r.code == 401 -> str(R.string.wrong_username_app_password)
                    r.code == 404 -> str(R.string.couldn_t_find_webdav_at)
                    else -> str(R.string.server_responded_error, r.code)
                }
            }
        } catch (e: IllegalArgumentException) {
            str(R.string.invalid_server_address)
        } catch (e: IOException) {
            str(R.string.err_cannot_connect, e.message ?: str(R.string.err_check_internet))
        }
    }

    suspend fun upload(a: Account, fileName: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        // Cria a pasta (405 = já existe).
        client.newCall(request(a, folderUrl(a)).method("MKCOL", null).build()).execute().use { r ->
            if (!r.isSuccessful && r.code != 405) throw IOException(httpError(r.code))
        }
        val url = folderUrl(a).newBuilder().addPathSegment(fileName).build()
        val body = bytes.toRequestBody("application/json".toMediaType())
        client.newCall(request(a, url).put(body).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException(httpError(r.code))
        }
    }

    /** null se o arquivo não existe. */
    suspend fun download(a: Account, fileName: String, folder: String = FOLDER): ByteArray? = withContext(Dispatchers.IO) {
        val url = folderUrl(a, folder).newBuilder().addPathSegment(fileName).build()
        client.newCall(request(a, url).get().build()).execute().use { r ->
            when {
                r.code == 404 -> null
                !r.isSuccessful -> throw IOException(httpError(r.code))
                else -> r.body?.bytes()
            }
        }
    }

    private fun httpError(code: Int): String = when (code) {
        401 -> str(R.string.nextcloud_rejected_login_wrong_app)
        507 -> str(R.string.out_space_nextcloud)
        else -> str(R.string.nextcloud_responded_error, code)
    }

    companion object {
        const val FOLDER = "Reelio"
        const val MAIN_FILE = "reelio-backup.json"

        // Nome antigo do app: backups feitos antes da troca de nome continuam restauráveis.
        const val LEGACY_FOLDER = "Claquete"
        const val LEGACY_MAIN_FILE = "claquete-backup.json"
    }
}
