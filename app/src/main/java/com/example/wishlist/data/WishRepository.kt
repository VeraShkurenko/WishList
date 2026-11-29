package com.example.wishlist.data

import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import com.example.wishlist.data.WishDbHelper.Companion.COL_COLOR
import com.example.wishlist.data.WishDbHelper.Companion.COL_CREATED
import com.example.wishlist.data.WishDbHelper.Companion.COL_DESCRIPTION
import com.example.wishlist.data.WishDbHelper.Companion.COL_EMOJI
import com.example.wishlist.data.WishDbHelper.Companion.COL_HOLIDAY
import com.example.wishlist.data.WishDbHelper.Companion.COL_ID
import com.example.wishlist.data.WishDbHelper.Companion.COL_IMAGE
import com.example.wishlist.data.WishDbHelper.Companion.COL_PRICE
import com.example.wishlist.data.WishDbHelper.Companion.COL_PRIORITY
import com.example.wishlist.data.WishDbHelper.Companion.COL_RECEIVED
import com.example.wishlist.data.WishDbHelper.Companion.COL_TITLE
import com.example.wishlist.data.WishDbHelper.Companion.TABLE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Підсумки для шапки — рахуються одним SQL-запитом з агрегатними функціями. */
data class WishStats(val total: Int = 0, val received: Int = 0, val sumLeft: Double = 0.0)

/**
 * Усі операції з базою. Кожна функція виконується у фоновому потоці (Dispatchers.IO),
 * щоб інтерфейс не «підвисав».
 */
class WishRepository(private val context: Context) {

    private val db = WishDbHelper(context)

    /** SELECT з фільтром за святом, пошуком і сортуванням. */
    suspend fun query(holiday: Holiday?, search: String, sort: Sort): List<Wish> = withContext(Dispatchers.IO) {
        val where = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (holiday != null) {
            where += "$COL_HOLIDAY = ?"
            args += holiday.name
        }
        if (search.isNotBlank()) {
            where += "($COL_TITLE LIKE ? OR $COL_DESCRIPTION LIKE ?)"
            args += "%${search.trim()}%"
            args += "%${search.trim()}%"
        }
        db.readableDatabase.query(
            TABLE, null,
            where.joinToString(" AND ").ifEmpty { null },
            args.toTypedArray(),
            null, null, sort.orderBy,
        ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.toWish()) } }
    }

    suspend fun stats(holiday: Holiday?): WishStats = withContext(Dispatchers.IO) {
        val where = if (holiday != null) "WHERE $COL_HOLIDAY = ?" else ""
        val args = if (holiday != null) arrayOf(holiday.name) else emptyArray()
        db.readableDatabase.rawQuery(
            "SELECT COUNT(*), SUM($COL_RECEIVED), " +
                "TOTAL(CASE WHEN $COL_RECEIVED = 0 THEN $COL_PRICE ELSE 0 END) FROM $TABLE $where",
            args,
        ).use { c ->
            if (c.moveToFirst()) WishStats(c.getInt(0), c.getInt(1), c.getDouble(2)) else WishStats()
        }
    }

    suspend fun get(id: Long): Wish? = withContext(Dispatchers.IO) {
        db.readableDatabase.query(TABLE, null, "$COL_ID = ?", arrayOf(id.toString()), null, null, null)
            .use { if (it.moveToFirst()) it.toWish() else null }
    }

    suspend fun save(wish: Wish): Long = withContext(Dispatchers.IO) {
        if (wish.id == 0L) {
            db.writableDatabase.insert(TABLE, null, wish.toContentValues())
        } else {
            db.writableDatabase.update(TABLE, wish.toContentValues(), "$COL_ID = ?", arrayOf(wish.id.toString()))
            wish.id
        }
    }

    /** Повертає видалений пункт (наприклад, після «Скасувати») з тим самим id. */
    suspend fun restore(wish: Wish) = withContext(Dispatchers.IO) {
        db.writableDatabase.insert(TABLE, null, wish.toContentValues(includeId = true))
    }

    suspend fun setReceived(id: Long, received: Boolean) = withContext(Dispatchers.IO) {
        db.writableDatabase.execSQL(
            "UPDATE $TABLE SET $COL_RECEIVED = ? WHERE $COL_ID = ?",
            arrayOf<Any>(if (received) 1 else 0, id),
        )
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        db.writableDatabase.delete(TABLE, "$COL_ID = ?", arrayOf(id.toString()))
    }

    /**
     * Фото з галереї копіюється у внутрішню памʼять застосунку (зменшене до 1080 px),
     * а в базу записується лише шлях до файлу. Так фото не зникне, навіть якщо оригінал видалять.
     */
    suspend fun importImage(uri: Uri): String = withContext(Dispatchers.IO) {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val max = maxOf(info.size.width, info.size.height)
            if (max > 1080) {
                val k = 1080f / max
                decoder.setTargetSize((info.size.width * k).toInt(), (info.size.height * k).toInt())
            }
        }
        val dir = File(context.filesDir, "wish_images").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        file.absolutePath
    }

    private fun Cursor.toWish() = Wish(
        id = getLong(getColumnIndexOrThrow(COL_ID)),
        title = getString(getColumnIndexOrThrow(COL_TITLE)),
        description = getString(getColumnIndexOrThrow(COL_DESCRIPTION)),
        price = getDouble(getColumnIndexOrThrow(COL_PRICE)),
        imageUri = getString(getColumnIndexOrThrow(COL_IMAGE)),
        emoji = getString(getColumnIndexOrThrow(COL_EMOJI)),
        colorIndex = getInt(getColumnIndexOrThrow(COL_COLOR)),
        holiday = Holiday.fromName(getString(getColumnIndexOrThrow(COL_HOLIDAY))),
        priority = getInt(getColumnIndexOrThrow(COL_PRIORITY)),
        received = getInt(getColumnIndexOrThrow(COL_RECEIVED)) == 1,
        createdAt = getLong(getColumnIndexOrThrow(COL_CREATED)),
    )
}
