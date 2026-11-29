package com.example.wishlist.data

import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit

/** Свято, до якого прив'язане бажання. */
enum class Holiday(val title: String, val emoji: String, val date: MonthDay?) {
    NEW_YEAR("Новий рік", "🎄", MonthDay.of(1, 1)),
    CHRISTMAS("Різдво", "⭐", MonthDay.of(12, 25)),
    BIRTHDAY("День народження", "🎂", null), // дату задає користувач
    VALENTINE("День закоханих", "💝", MonthDay.of(2, 14)),
    JUST_BECAUSE("Просто так", "🎁", null);

    /** Скільки днів лишилося до найближчого такого свята. */
    fun daysUntil(customDate: MonthDay? = null, today: LocalDate = LocalDate.now()): Long? {
        val day = date ?: customDate ?: return null
        var next = day.atYear(today.year)
        if (next.isBefore(today)) next = day.atYear(today.year + 1)
        return ChronoUnit.DAYS.between(today, next)
    }

    companion object {
        fun fromName(name: String?) = entries.firstOrNull { it.name == name } ?: JUST_BECAUSE
    }
}

/** Варіанти сортування — перетворюються на ORDER BY у SQL-запиті. */
enum class Sort(val title: String, val orderBy: String) {
    NEWEST("Нові", "${WishDbHelper.COL_RECEIVED} ASC, ${WishDbHelper.COL_CREATED} DESC"),
    PRIORITY("Пріоритет", "${WishDbHelper.COL_RECEIVED} ASC, ${WishDbHelper.COL_PRIORITY} DESC, ${WishDbHelper.COL_CREATED} DESC"),
    CHEAP("Дешевші", "${WishDbHelper.COL_RECEIVED} ASC, ${WishDbHelper.COL_PRICE} ASC"),
    EXPENSIVE("Дорожчі", "${WishDbHelper.COL_RECEIVED} ASC, ${WishDbHelper.COL_PRICE} DESC"),
}

/**
 * Один пункт списку бажань.
 * Зображення — або фото (шлях до файлу / посилання в [imageUri]), або емодзі на кольоровому фоні.
 */
data class Wish(
    val id: Long = 0,
    val title: String,
    val description: String,
    val price: Double,
    val imageUri: String? = null,
    val emoji: String = "🎁",
    val colorIndex: Int = 0,
    val holiday: Holiday = Holiday.NEW_YEAR,
    val priority: Int = 2, // 1..3
    val received: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Українська множина: 1 день, 2 дні, 5 днів. */
fun plural(n: Long, one: String, few: String, many: String): String {
    val mod10 = n % 10
    val mod100 = n % 100
    return when {
        mod10 == 1L && mod100 != 11L -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
}
