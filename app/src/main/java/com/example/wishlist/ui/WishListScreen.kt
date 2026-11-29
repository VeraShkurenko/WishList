@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.wishlist.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wishlist.Screen
import com.example.wishlist.WishViewModel
import com.example.wishlist.data.Holiday
import com.example.wishlist.data.Sort
import com.example.wishlist.data.Wish
import com.example.wishlist.data.plural
import com.example.wishlist.ui.theme.Festive
import com.example.wishlist.ui.theme.uah
import java.time.Instant
import java.time.MonthDay
import java.time.ZoneOffset

@Composable
fun WishListScreen(vm: WishViewModel) {
    val snackbar = remember { SnackbarHostState() }
    var pickBirthday by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }

    // Після будь-якого видалення (свайпом чи з екрана редагування) показуємо «Повернути»
    LaunchedEffect(vm.lastDeleted) {
        val wish = vm.lastDeleted ?: return@LaunchedEffect
        snackbar.currentSnackbarData?.dismiss()
        val result = snackbar.showSnackbar(
            "«${wish.title}» видалено", actionLabel = "Повернути", duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) vm.restore(wish)
        vm.lastDeleted = null
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Header { showNotifications = true } }
            item { CountdownCard(vm) { pickBirthday = true } }
            item { StatsCard(vm) }
            item { SearchAndSort(vm) }
            item { HolidayChips(vm) }
            items(vm.wishes, key = { it.id }) { wish ->
                SwipeableWish(
                    wish,
                    onClick = { vm.screen = Screen.Editor(wish) },
                    onToggle = { vm.toggleReceived(wish) },
                    onDelete = { vm.delete(wish) },
                    modifier = Modifier.animateItem(),
                )
            }
            if (vm.loaded && vm.wishes.isEmpty()) item { EmptyList(vm) }
        }

        AddButton(Modifier.align(Alignment.BottomEnd).zIndex(1f)) { vm.screen = Screen.Editor(null) }

        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .zIndex(2f) // над списком, щоб кнопка «Повернути» отримувала дотики
                .navigationBarsPadding()
                .padding(bottom = 96.dp),
        ) { data -> UndoSnackbar(data) }
    }

    if (showNotifications) NotificationSheet(vm) { showNotifications = false }

    if (pickBirthday) BirthdayPicker(onDismiss = { pickBirthday = false }) {
        vm.saveBirthday(it)
        pickBirthday = false
    }
}

@Composable
private fun Header(onBell: () -> Unit) {
    Row(
        Modifier
            .statusBarsPadding()
            .padding(top = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Мій список", color = Festive.TextSecondary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                "бажань ✨",
                style = TextStyle(brush = Festive.accent, fontSize = 40.sp, fontWeight = FontWeight.Black, lineHeight = 44.sp),
            )
        }
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Festive.Card)
                .border(1.dp, Festive.Stroke, CircleShape)
                .bouncyClick(onBell),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Notifications, "Сповіщення", tint = Festive.Gold)
        }
    }
}

/** Великий лічильник днів до вибраного свята (за замовчуванням — до Нового року). */
@Composable
private fun CountdownCard(vm: WishViewModel, onPickBirthday: () -> Unit) {
    val holiday = vm.holiday?.takeIf { it != Holiday.JUST_BECAUSE } ?: Holiday.NEW_YEAR
    val days = holiday.daysUntil(vm.birthday)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(24.dp, RoundedCornerShape(30.dp), spotColor = Festive.Magenta)
            .clip(RoundedCornerShape(30.dp))
            .background(Festive.accent)
            .clickable(enabled = holiday == Holiday.BIRTHDAY, onClick = onPickBirthday)
            .padding(22.dp),
    ) {
        Text(
            holiday.emoji, fontSize = 72.sp,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        Column {
            Text("До свята «${holiday.title}»", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
            AnimatedContent(
                targetState = days,
                transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) },
                label = "days",
            ) { value ->
                if (value == null) {
                    Text("Вкажи дату 🎂", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            if (value == 0L) "Сьогодні!" else "$value",
                            color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Black, lineHeight = 56.sp,
                        )
                        if (value > 0) {
                            Text(
                                " " + plural(value, "день", "дні", "днів"), color = Color.White, fontSize = 20.sp,
                                fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 9.dp),
                            )
                        }
                    }
                }
            }
            if (holiday == Holiday.BIRTHDAY) {
                Text("Натисни, щоб змінити дату", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun StatsCard(vm: WishViewModel) {
    val stats = vm.stats
    val progress by animateFloatAsState(
        if (stats.total == 0) 0f else stats.received.toFloat() / stats.total,
        tween(700), label = "progress",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Festive.Card)
            .border(1.dp, Festive.Stroke, RoundedCornerShape(26.dp))
            .padding(18.dp),
    ) {
        Row {
            StatItem("${stats.total}", "бажань", Modifier.weight(1f))
            StatItem("${stats.received}", "отримано", Modifier.weight(1f))
            StatItem(stats.sumLeft.uah(), "ще потрібно", Modifier.weight(1.6f), gold = true)
        }
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = Festive.Mint,
            trackColor = Festive.Card2,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun StatItem(value: String, label: String, modifier: Modifier = Modifier, gold: Boolean = false) {
    Column(modifier) {
        Text(
            value,
            style = TextStyle(
                brush = if (gold) Festive.gold else SolidColor(Color.White),
                fontSize = 22.sp, fontWeight = FontWeight.Black,
            ),
            maxLines = 1,
        )
        Text(label, color = Festive.TextMuted, fontSize = 12.sp)
    }
}

@Composable
private fun SearchAndSort(vm: WishViewModel) {
    var menu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Festive.Card)
                .border(1.dp, Festive.Stroke, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = Festive.TextMuted)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (vm.search.isEmpty()) Text("Пошук бажань…", color = Festive.TextMuted, fontSize = 15.sp)
                BasicTextField(
                    vm.search, vm::updateSearch,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = SolidColor(Festive.Pink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(vm.search.isNotEmpty(), enter = scaleIn(), exit = scaleOut()) {
                Icon(
                    Icons.Rounded.Close, "Очистити", tint = Festive.TextSecondary,
                    modifier = Modifier.clickable { vm.updateSearch("") },
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box {
            Row(
                Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Festive.Card2)
                    .clickable { menu = true }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Rounded.Sort, null, tint = Festive.Gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(vm.sort.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            DropdownMenu(menu, onDismissRequest = { menu = false }, containerColor = Festive.Card2) {
                Sort.entries.forEach { s ->
                    DropdownMenuItem(
                        text = { Text(s.title, fontWeight = if (s == vm.sort) FontWeight.Bold else FontWeight.Normal) },
                        onClick = {
                            vm.selectSort(s)
                            menu = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HolidayChips(vm: WishViewModel) {
    val options = listOf<Holiday?>(null) + Holiday.entries
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { h ->
            val selected = vm.holiday == h
            Text(
                if (h == null) "✨ Усі" else "${h.emoji} ${h.title}",
                color = if (selected) Color.White else Festive.TextSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) Festive.accent else SolidColor(Festive.Card))
                    .border(1.dp, if (selected) Color.Transparent else Festive.Stroke, CircleShape)
                    .bouncyClick { vm.selectHoliday(h) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun SwipeableWish(wish: Wish, onClick: () -> Unit, onToggle: () -> Unit, onDelete: () -> Unit, modifier: Modifier) {
    val state = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { direction -> if (direction == SwipeToDismissBoxValue.EndToStart) onDelete() },
        backgroundContent = {
            Row(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Festive.Danger)
                    .padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                Text("Видалити", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.Delete, null, tint = Color.White)
            }
        },
    ) {
        WishCard(wish, onClick, onToggle)
    }
}

@Composable
private fun EmptyList(vm: WishViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🎅", fontSize = 72.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            if (vm.search.isNotBlank()) "Нічого не знайдено" else "Тут поки порожньо",
            color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
        )
        Text("Додай перше бажання — Дід Мороз уже чекає!", color = Festive.TextSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun AddButton(modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .navigationBarsPadding()
            .padding(20.dp)
            .height(60.dp)
            .shadow(24.dp, CircleShape, spotColor = Festive.Pink, ambientColor = Festive.Pink)
            .clip(CircleShape)
            .background(Festive.accent)
            .bouncyClick(onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text("Додати бажання", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun BirthdayPicker(onDismiss: () -> Unit, onPicked: (MonthDay) -> Unit) {
    val state = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    val date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    onPicked(MonthDay.from(date))
                } ?: onDismiss()
            }) { Text("Готово") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } },
    ) {
        DatePicker(state, title = { Text("Коли твій день народження?", Modifier.padding(start = 24.dp, top = 16.dp)) })
    }
}

/** Плашка «Видалено · Повернути» у стилі застосунку. */
@Composable
private fun UndoSnackbar(data: SnackbarData) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Festive.Card2)
            .border(1.dp, Festive.Stroke, RoundedCornerShape(20.dp))
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🗑", fontSize = 18.sp)
        Spacer(Modifier.width(10.dp))
        Text(data.visuals.message, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        data.visuals.actionLabel?.let { label ->
            Text(
                label,
                color = Festive.Gold,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { data.performAction() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}
