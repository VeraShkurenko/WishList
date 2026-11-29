package com.example.wishlist.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.wishlist.MainActivity
import com.example.wishlist.R
import com.example.wishlist.data.Holiday
import com.example.wishlist.data.Sort
import com.example.wishlist.data.Wish
import com.example.wishlist.data.WishRepository
import com.example.wishlist.data.plural
import com.example.wishlist.ui.theme.uah

/**
 * Усе про сповіщення: канали, вигляд і показ.
 *
 * Канали (Android 8+ вимагає їх):
 *  - [CHANNEL_REMINDERS] — нагадування про список (високий пріоритет, спливають зверху);
 *  - [CHANNEL_EVENTS] — події в додатку («мрія здійснилась»);
 *  - [CHANNEL_SERVICE] — тиха службова нотифікація працюючого сервісу.
 */
object WishNotifications {

    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_EVENTS = "events"
    const val CHANNEL_SERVICE = "service"

    const val ID_REMINDER = 100
    const val ID_SERVICE = 101
    private const val ID_RECEIVED_BASE = 1000

    private const val PINK = 0xFFFF6B8B.toInt()

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_REMINDERS, "Нагадування", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Нагадування про список бажань і свята"
                },
                NotificationChannel(CHANNEL_EVENTS, "Події", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Коли бажання позначено як отримане"
                },
                NotificationChannel(CHANNEL_SERVICE, "Таймер нагадування", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Показується, поки сервіс чекає, щоб нагадати"
                },
            ),
        )
    }

    fun canPost(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Головне нагадування: скільки днів до Нового року + топ бажань зі списку. Дані читаються з SQLite. */
    suspend fun showReminder(context: Context) {
        if (!canPost(context)) return
        val repo = WishRepository(context)
        val stats = repo.stats(null)
        val wishes = repo.query(null, "", Sort.PRIORITY).filterNot { it.received }
        val days = Holiday.NEW_YEAR.daysUntil() ?: 0
        val left = stats.total - stats.received

        val title = "🎄 До Нового року $days ${plural(days, "день", "дні", "днів")}!"
        val text = if (left == 0) {
            "Усі бажання вже здійснились 🎉 Час придумати нові!"
        } else {
            "У списку $left ${plural(left.toLong(), "бажання", "бажання", "бажань")} на ${stats.sumLeft.uah()}. Час натякнути рідним 😉"
        }

        val style = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
            .setSummaryText("Ще потрібно ${stats.sumLeft.uah()}")
        wishes.take(5).forEach { style.addLine("${it.emoji}  ${it.title} — ${it.price.uah()}") }

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(PINK)
            .setLargeIcon(emojiIcon(wishes.firstOrNull()?.emoji ?: "🎄"))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(if (wishes.isEmpty()) NotificationCompat.BigTextStyle().bigText(text) else style)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context))
            .addAction(R.drawable.ic_notification, "Відкрити список", openAppIntent(context))
            .addAction(R.drawable.ic_notification, "Нагадати через 10 с", ReminderService.startPendingIntent(context, 10))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_REMINDER, notification)
    }

    /** Миттєве сповіщення, коли бажання позначили як отримане. */
    fun showReceived(context: Context, wish: Wish, left: Int) {
        if (!canPost(context)) return
        val text = "«${wish.title}» позначено як отримане. " +
            if (left > 0) "Залишилось $left ${plural(left.toLong(), "бажання", "бажання", "бажань")} ✨" else "Список виконано повністю! 🥳"
        val notification = NotificationCompat.Builder(context, CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(PINK)
            .setLargeIcon(emojiIcon(wish.emoji))
            .setContentTitle("🎉 Мрія здійснилась!")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_RECEIVED_BASE + wish.id.toInt(), notification)
    }

    /** Службова нотифікація сервісу з прогресом зворотного відліку. */
    fun serviceNotification(context: Context, secondsLeft: Int, total: Int) =
        NotificationCompat.Builder(context, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(PINK)
            .setContentTitle("⏳ Нагадування через $secondsLeft с")
            .setContentText("Можеш закрити додаток — я все одно нагадаю 😉")
            .setProgress(total, total - secondsLeft, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openAppIntent(context))
            .addAction(R.drawable.ic_notification, "Скасувати", ReminderService.cancelPendingIntent(context))
            .build()

    private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Велика іконка сповіщення: емодзі на святковому градієнті. */
    private fun emojiIcon(emoji: String, size: Int = 192): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), PINK, 0xFF4F46E5.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bg)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size * 0.5f
            textAlign = Paint.Align.CENTER
        }
        val y = size / 2f - (text.descent() + text.ascent()) / 2
        canvas.drawText(emoji, size / 2f, y, text)
        return bitmap
    }
}
