// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ListenableWorker.Result
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.pernambucopirate.reelio.ReelioApp
import io.github.pernambucopirate.reelio.data.RatingSyncStatus
import io.github.pernambucopirate.reelio.data.effectiveReleaseDate
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Roda 2x por dia: atualiza datas de estreia da lista "Para assistir" e notifica estreias do dia.
 */
class ReleaseCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as ReelioApp).container
        val settings = container.settings.settings.first()
        if (settings.tmdbKey.isBlank()) return Result.success()

        // Backup automático diário no Nextcloud.
        if (settings.nextcloudAuto && settings.nextcloudPassword.isNotBlank() &&
            System.currentTimeMillis() - settings.nextcloudLastBackup > 20L * 60 * 60 * 1000
        ) {
            runCatching { container.backup.uploadToCloud() }
        }

        val today = LocalDate.now()
        val candidates = container.dao.getAll().filter { m ->
            m.inWatchlist && (m.effectiveReleaseDate()?.let { !it.isBefore(today.minusDays(3)) } ?: true)
        }
        candidates.take(60).forEach { m ->
            runCatching { container.library.ensureStored(m.id, forceRefresh = true) }
        }

        // Aos poucos, completa as notas do IMDb/Metacritic da biblioteca (sem estourar a cota do OMDb).
        if (container.ratings.hasKey) {
            val known = container.dao.getAllRatings().map { it.movieId }.toHashSet()
            val watchedIds = container.dao.getAllWatches().map { it.movieId }.toHashSet()
            val missing = container.dao.getAll()
                .filter { !it.imdbId.isNullOrBlank() && it.id !in known && (it.id in watchedIds || it.inWatchlist || it.favorite) }
                .take(60)
            for (m in missing) {
                if (container.ratings.refreshIfNeeded(m.id, m.imdbId) is RatingSyncStatus.Blocked) break
            }
        }

        if (!settings.notifications || !Notifications.canNotify(applicationContext)) return Result.success()

        val sent = settings.notifiedReleases
        val newKeys = mutableListOf<String>()
        container.dao.getAll().filter { it.inWatchlist }.forEach { m ->
            val date = m.effectiveReleaseDate() ?: return@forEach
            val key = "${m.id}:$date"
            if (!date.isAfter(today) && !date.isBefore(today.minusDays(2)) && key !in sent) {
                Notifications.showRelease(applicationContext, m)
                newKeys += key
            }
        }
        if (newKeys.isNotEmpty()) container.settings.addNotified(newKeys)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "release_check"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReleaseCheckWorker>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
