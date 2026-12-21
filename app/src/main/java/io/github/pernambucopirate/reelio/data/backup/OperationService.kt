// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.backup

import io.github.pernambucopirate.reelio.i18n.str

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.pernambucopirate.reelio.ReelioApp
import io.github.pernambucopirate.reelio.MainActivity
import io.github.pernambucopirate.reelio.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Mantém o app em primeiro plano (com notificação de progresso) enquanto uma importação,
 * backup ou atualização roda. Sem isso, o Android corta a rede/encerra o processo quando
 * a tela apaga ou você troca de app, e parte dos filmes não é baixada.
 */
class OperationService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotify = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel(this)
        goForeground(null)
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "reelio:operation")
            .apply {
                setReferenceCounted(false)
                acquire(3 * 60 * 60 * 1000L)
            }
        val backup = (application as ReelioApp).container.backup
        scope.launch {
            backup.progress.collect { p ->
                if (p == null) {
                    stopSelf()
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastNotify > 700 || p.current == p.total) {
                        lastNotify = now
                        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.notify(NOTIFICATION_ID, build(p))
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goForeground((application as ReelioApp).container.backup.progress.value)
        return START_NOT_STICKY
    }

    private fun goForeground(p: OperationProgress?) {
        val notification = build(p)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun build(p: OperationProgress?): android.app.Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(p?.title ?: "Reelio")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        if (p != null && p.total > 0) {
            builder.setProgress(p.total, p.current, false).setContentText(str(R.string.of, p.current, p.total))
        } else {
            builder.setProgress(0, 0, true).setContentText(str(R.string.working))
        }
        return builder.build()
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "operations"
        private const val NOTIFICATION_ID = 4201

        private fun createChannel(context: Context) {
            val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(str(R.string.imports_backup))
                .setDescription(str(R.string.progress_imports_backups_updates))
                .build()
            NotificationManagerCompat.from(context).createNotificationChannel(channel)
        }

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, OperationService::class.java))
            } catch (e: Exception) {
                // Se o sistema não deixar iniciar (app em segundo plano), a operação segue normalmente.
            }
        }
    }
}
