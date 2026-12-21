// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.notifications

import io.github.pernambucopirate.reelio.i18n.str

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import io.github.pernambucopirate.reelio.MainActivity
import io.github.pernambucopirate.reelio.R
import io.github.pernambucopirate.reelio.data.local.MovieEntity
import io.github.pernambucopirate.reelio.util.TmdbImages

object Notifications {
    const val CHANNEL_RELEASES = "releases"

    fun createChannel(context: Context) {
        // Canais só existem no Android 8+; a versão compat ignora a chamada nas versões antigas.
        val channel = NotificationChannelCompat.Builder(CHANNEL_RELEASES, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(str(R.string.releases))
            .setDescription(str(R.string.lets_you_know_when_movie))
            .build()
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun showRelease(context: Context, movie: MovieEntity) {
        if (!canNotify(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_MOVIE_ID, movie.id)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            movie.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_RELEASES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(str(R.string.out_today, movie.title))
            .setContentText(str(R.string.s_watchlist_tap_see_where))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
        val poster = loadBitmap(context, TmdbImages.url(movie.posterPath, "w342"))
        if (poster != null) builder.setLargeIcon(poster)
        NotificationManagerCompat.from(context).notify(movie.id, builder.build())
    }

    private suspend fun loadBitmap(context: Context, url: String?): Bitmap? {
        if (url == null) return null
        return runCatching {
            val request = ImageRequest.Builder(context).data(url).allowHardware(false).build()
            val result = context.imageLoader.execute(request)
            (result as? SuccessResult)?.drawable?.toBitmap()
        }.getOrNull()
    }
}
