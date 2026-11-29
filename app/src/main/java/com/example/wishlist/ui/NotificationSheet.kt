@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.wishlist.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wishlist.WishViewModel
import com.example.wishlist.notify.DailyReminderReceiver
import com.example.wishlist.notify.WishNotifications
import com.example.wishlist.ui.theme.Festive

/** Нижня панель з налаштуваннями сповіщень. */
@Composable
fun NotificationSheet(vm: WishViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(WishNotifications.canPost(context)) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Android 13+: перед першим сповіщенням треба попросити дозвіл
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) pendingAction?.invoke()
        pendingAction = null
    }

    fun withPermission(action: () -> Unit) {
        if (granted) action() else {
            pendingAction = action
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Festive.Card,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("🔔 Сповіщення", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
            if (!granted) {
                Text(
                    "Дозволь сповіщення — і я нагадаю про твої бажання перед святом.",
                    color = Festive.TextSecondary, fontSize = 14.sp,
                )
            }

            OptionRow(
                Icons.Rounded.Timer,
                "Нагадати через 10 секунд",
                "Запускає сервіс. Можеш одразу закрити додаток — сповіщення все одно прийде",
                highlight = true,
            ) {
                withPermission {
                    vm.remindLater()
                    onDismiss()
                }
            }
            OptionRow(
                Icons.Rounded.NotificationsActive,
                "Показати нагадування зараз",
                "Звичайне сповіщення з твоїм списком бажань",
            ) { withPermission { vm.remindNow() } }

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Festive.Card2)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OptionIcon(Icons.Rounded.Alarm)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Щоденне нагадування", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "Щодня о ${DailyReminderReceiver.HOUR}:00 через AlarmManager",
                        color = Festive.TextMuted, fontSize = 13.sp,
                    )
                }
                Switch(
                    checked = vm.dailyReminder,
                    onCheckedChange = { on -> if (on) withPermission { vm.changeDailyReminder(true) } else vm.changeDailyReminder(false) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Festive.Pink,
                        uncheckedTrackColor = Festive.Card,
                        uncheckedBorderColor = Festive.Stroke,
                    ),
                )
            }
        }
    }
}

@Composable
private fun OptionRow(icon: ImageVector, title: String, subtitle: String, highlight: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Festive.Card2)
            .border(1.dp, if (highlight) Festive.Pink else Festive.Stroke, RoundedCornerShape(22.dp))
            .bouncyClick(onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OptionIcon(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Festive.TextMuted, fontSize = 13.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun OptionIcon(icon: ImageVector) {
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Festive.accent),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White) }
}
