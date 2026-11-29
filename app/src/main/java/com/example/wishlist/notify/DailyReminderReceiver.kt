package com.example.wishlist.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Щоденне нагадування. AlarmManager будить цей приймач у заданий час,
 * навіть коли додаток повністю закритий, — і він показує сповіщення.
 */
class DailyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync() // даємо приймачу час прочитати базу у фоні
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WishNotifications.createChannels(context)
                WishNotifications.showReminder(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val HOUR = 10

        fun schedule(context: Context) {
            val now = ZonedDateTime.now(ZoneId.systemDefault())
            var next = LocalDate.now().atTime(LocalTime.of(HOUR, 0)).atZone(ZoneId.systemDefault())
            if (!next.isAfter(now)) next = next.plusDays(1)
            alarmManager(context).setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                next.toInstant().toEpochMilli(),
                AlarmManager.INTERVAL_DAY,
                pendingIntent(context),
            )
        }

        fun cancel(context: Context) = alarmManager(context).cancel(pendingIntent(context))

        private fun alarmManager(context: Context) = context.getSystemService(AlarmManager::class.java)

        private fun pendingIntent(context: Context) = PendingIntent.getBroadcast(
            context, 0, Intent(context, DailyReminderReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
