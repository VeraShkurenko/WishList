package com.example.wishlist.notify

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground Service для відкладеного нагадування.
 *
 * Сервіс живе окремо від екрана: навіть якщо закрити додаток (змахнути зі списку недавніх),
 * він дорахує до кінця й покаже сповіщення-нагадування. Поки чекає, у шторці видно
 * службову нотифікацію з прогресом і кнопкою «Скасувати».
 */
class ReminderService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var countdown: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            stopNow()
            return START_NOT_STICKY
        }

        val total = intent?.getIntExtra(EXTRA_DELAY, DEFAULT_DELAY) ?: DEFAULT_DELAY
        WishNotifications.createChannels(this)
        ServiceCompat.startForeground(
            this,
            WishNotifications.ID_SERVICE,
            WishNotifications.serviceNotification(this, total, total),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )

        countdown?.cancel()
        countdown = scope.launch {
            for (left in total downTo 1) {
                if (WishNotifications.canPost(this@ReminderService)) {
                    NotificationManagerCompat.from(this@ReminderService).notify(
                        WishNotifications.ID_SERVICE,
                        WishNotifications.serviceNotification(this@ReminderService, left, total),
                    )
                }
                delay(1000)
            }
            WishNotifications.showReminder(this@ReminderService)
            stopNow()
        }
        // Якщо система вб'є процес, сервіс перезапуститься з тим самим intent
        return START_REDELIVER_INTENT
    }

    private fun stopNow() {
        countdown?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_CANCEL = "com.example.wishlist.CANCEL_REMINDER"
        private const val EXTRA_DELAY = "delay_seconds"
        const val DEFAULT_DELAY = 10

        fun start(context: Context, delaySeconds: Int = DEFAULT_DELAY) {
            ContextCompat.startForegroundService(context, startIntent(context, delaySeconds))
        }

        private fun startIntent(context: Context, delaySeconds: Int) =
            Intent(context, ReminderService::class.java).putExtra(EXTRA_DELAY, delaySeconds)

        fun startPendingIntent(context: Context, delaySeconds: Int): PendingIntent = PendingIntent.getForegroundService(
            context, 1, startIntent(context, delaySeconds),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        fun cancelPendingIntent(context: Context): PendingIntent = PendingIntent.getService(
            context, 2, Intent(context, ReminderService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
