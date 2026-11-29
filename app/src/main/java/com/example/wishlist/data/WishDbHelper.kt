package com.example.wishlist.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Локальна база даних SQLite.
 *
 * Таблиця `wishes` зберігає всі бажання. При першому запуску база
 * заповнюється кількома прикладами, щоб список не був порожнім.
 */
class WishDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                $COL_ID          INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITLE       TEXT    NOT NULL,
                $COL_DESCRIPTION TEXT    NOT NULL DEFAULT '',
                $COL_PRICE       REAL    NOT NULL DEFAULT 0,
                $COL_IMAGE       TEXT,
                $COL_EMOJI       TEXT    NOT NULL DEFAULT '🎁',
                $COL_COLOR       INTEGER NOT NULL DEFAULT 0,
                $COL_HOLIDAY     TEXT    NOT NULL,
                $COL_PRIORITY    INTEGER NOT NULL DEFAULT 2 CHECK ($COL_PRIORITY BETWEEN 1 AND 3),
                $COL_RECEIVED    INTEGER NOT NULL DEFAULT 0,
                $COL_CREATED     INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_wishes_holiday ON $TABLE($COL_HOLIDAY)")
        seed(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Для навчального проєкту просто перестворюємо таблицю.
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    private fun seed(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        listOf(
            Wish(title = "Навушники з шумозаглушенням", description = "Бездротові, щоб слухати музику в метро без шуму. Бажано білі або сріблясті.",
                price = 8999.0, emoji = "🎧", colorIndex = 0, holiday = Holiday.NEW_YEAR, priority = 3),
            Wish(title = "Плюшевий ведмедик", description = "Великий і мʼякий, щоб обіймати холодними зимовими вечорами.",
                price = 1200.0, emoji = "🧸", colorIndex = 1, holiday = Holiday.NEW_YEAR, priority = 2),
            Wish(title = "Набір для малювання", description = "Акварель, пензлики й скетчбук з цупким папером.",
                price = 1650.0, emoji = "🎨", colorIndex = 2, holiday = Holiday.BIRTHDAY, priority = 2),
            Wish(title = "Фотоапарат миттєвого друку", description = "Instax mini + 2 касети плівки, щоб друкувати фото одразу.",
                price = 4300.0, emoji = "📸", colorIndex = 3, holiday = Holiday.BIRTHDAY, priority = 3),
            Wish(title = "Книга «Маленький принц»", description = "Подарункове видання з ілюстраціями автора.",
                price = 450.0, emoji = "📚", colorIndex = 4, holiday = Holiday.CHRISTMAS, priority = 1, received = true),
            Wish(title = "Теплий светр з оленями", description = "Новорічний, обовʼязково з оленями та сніжинками 🦌",
                price = 1890.0, emoji = "🧶", colorIndex = 5, holiday = Holiday.CHRISTMAS, priority = 2),
            Wish(title = "Квіти", description = "Букет тюльпанів, можна й без приводу.",
                price = 700.0, emoji = "💐", colorIndex = 1, holiday = Holiday.VALENTINE, priority = 1),
        ).forEachIndexed { i, wish ->
            db.insert(TABLE, null, wish.copy(createdAt = now - i * 60_000L).toContentValues())
        }
    }

    companion object {
        const val DB_NAME = "wishlist.db"
        const val DB_VERSION = 1

        const val TABLE = "wishes"
        const val COL_ID = "_id"
        const val COL_TITLE = "title"
        const val COL_DESCRIPTION = "description"
        const val COL_PRICE = "price"
        const val COL_IMAGE = "image_uri"
        const val COL_EMOJI = "emoji"
        const val COL_COLOR = "color_index"
        const val COL_HOLIDAY = "holiday"
        const val COL_PRIORITY = "priority"
        const val COL_RECEIVED = "received"
        const val COL_CREATED = "created_at"
    }
}

/** Перетворення моделі в рядок таблиці. */
fun Wish.toContentValues(includeId: Boolean = false) = ContentValues().apply {
    if (includeId) put(WishDbHelper.COL_ID, id)
    put(WishDbHelper.COL_TITLE, title)
    put(WishDbHelper.COL_DESCRIPTION, description)
    put(WishDbHelper.COL_PRICE, price)
    put(WishDbHelper.COL_IMAGE, imageUri)
    put(WishDbHelper.COL_EMOJI, emoji)
    put(WishDbHelper.COL_COLOR, colorIndex)
    put(WishDbHelper.COL_HOLIDAY, holiday.name)
    put(WishDbHelper.COL_PRIORITY, priority)
    put(WishDbHelper.COL_RECEIVED, if (received) 1 else 0)
    put(WishDbHelper.COL_CREATED, createdAt)
}
