package com.example.wishlist

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wishlist.data.Holiday
import com.example.wishlist.data.Sort
import com.example.wishlist.data.Wish
import com.example.wishlist.data.WishRepository
import com.example.wishlist.data.WishStats
import com.example.wishlist.notify.DailyReminderReceiver
import com.example.wishlist.notify.ReminderService
import com.example.wishlist.notify.WishNotifications
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.MonthDay

/** Що зараз показано на екрані. */
sealed interface Screen {
    data object List : Screen
    data class Editor(val wish: Wish?) : Screen // null — нове бажання
}

/**
 * Посередник між базою та інтерфейсом. Зберігає фільтри, пошук і сортування,
 * а після кожної зміни заново читає дані з SQLite.
 */
class WishViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = WishRepository(app)
    // Дрібні налаштування (дата дня народження) — у SharedPreferences, а не в базі
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var wishes by mutableStateOf<List<Wish>>(emptyList())
        private set
    var stats by mutableStateOf(WishStats())
        private set
    var loaded by mutableStateOf(false)
        private set

    var holiday by mutableStateOf<Holiday?>(null)
        private set
    var search by mutableStateOf("")
        private set
    var sort by mutableStateOf(Sort.NEWEST)
        private set

    var screen by mutableStateOf<Screen>(Screen.List)

    /** Щойно видалене бажання — список покаже плашку «Повернути». */
    var lastDeleted by mutableStateOf<Wish?>(null)

    var birthday by mutableStateOf(
        prefs.getString(KEY_BIRTHDAY, null)?.let { MonthDay.parse(it) },
    )
        private set

    private var loadJob: Job? = null

    init {
        WishNotifications.createChannels(app)
        reload()
    }

    fun selectHoliday(h: Holiday?) {
        holiday = h
        reload()
    }

    fun updateSearch(text: String) {
        search = text
        reload()
    }

    fun selectSort(s: Sort) {
        sort = s
        reload()
    }

    fun saveBirthday(day: MonthDay) {
        birthday = day
        prefs.edit().putString(KEY_BIRTHDAY, day.toString()).apply()
    }

    fun toggleReceived(wish: Wish) = viewModelScope.launch {
        repo.setReceived(wish.id, !wish.received)
        reload()
        if (!wish.received) {
            val all = repo.stats(null)
            WishNotifications.showReceived(getApplication(), wish, all.total - all.received)
        }
    }

    // ---------------- Сповіщення ----------------

    var dailyReminder by mutableStateOf(prefs.getBoolean(KEY_DAILY, false))
        private set

    fun changeDailyReminder(enabled: Boolean) {
        dailyReminder = enabled
        prefs.edit().putBoolean(KEY_DAILY, enabled).apply()
        if (enabled) DailyReminderReceiver.schedule(getApplication()) else DailyReminderReceiver.cancel(getApplication())
    }

    /** Запускає сервіс: нагадування прийде через [seconds] с, навіть якщо закрити додаток. */
    fun remindLater(seconds: Int = ReminderService.DEFAULT_DELAY) = ReminderService.start(getApplication(), seconds)

    fun remindNow() = viewModelScope.launch { WishNotifications.showReminder(getApplication()) }

    fun save(wish: Wish) = viewModelScope.launch {
        repo.save(wish)
        screen = Screen.List
        reload()
    }

    fun delete(wish: Wish) = viewModelScope.launch {
        repo.delete(wish.id)
        lastDeleted = wish
        reload()
    }

    fun restore(wish: Wish) = viewModelScope.launch {
        repo.restore(wish)
        reload()
    }

    suspend fun importImage(uri: Uri): String = repo.importImage(uri)

    private fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            wishes = repo.query(holiday, search, sort)
            stats = repo.stats(holiday)
            loaded = true
        }
    }

    private companion object {
        const val KEY_BIRTHDAY = "birthday"
        const val KEY_DAILY = "daily_reminder"
    }
}
