// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import io.github.pernambucopirate.reelio.di.AppContainer
import io.github.pernambucopirate.reelio.i18n.L
import io.github.pernambucopirate.reelio.notifications.Notifications
import io.github.pernambucopirate.reelio.notifications.ReleaseCheckWorker

class ReelioApp : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Primeiro de tudo: os textos traduzidos são usados já na criação dos repositórios.
        L.init(this)
        container = AppContainer(this)
        container.start()
        Notifications.createChannel(this)
        ReleaseCheckWorker.schedule(this)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .crossfade(120)
            .respectCacheHeaders(false)
            .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(300L * 1024 * 1024)
                    .build()
            }
            .build()
}
