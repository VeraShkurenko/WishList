package com.example.wishlist.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wishlist.Screen
import com.example.wishlist.WishViewModel
import com.example.wishlist.data.Holiday
import com.example.wishlist.data.Wish
import com.example.wishlist.ui.theme.Festive
import kotlinx.coroutines.launch

private val emojis = listOf("🎁", "🎧", "📱", "💻", "🎮", "📸", "⌚", "👟", "🧸", "📚", "🎨", "🧶", "💐", "💍", "🍫", "✈️", "🎸", "🛹", "🌟", "🐶")
private val priorityLabels = listOf("Було б непогано", "Дуже хочу", "Мрія всього життя!")

/** Екран додавання та редагування бажання. */
@Composable
fun WishEditorScreen(vm: WishViewModel, original: Wish?) {
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(original?.title ?: "") }
    var description by remember { mutableStateOf(original?.description ?: "") }
    var price by remember { mutableStateOf(original?.price?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "") }
    var imageUri by remember { mutableStateOf(original?.imageUri) }
    var emoji by remember { mutableStateOf(original?.emoji ?: "🎁") }
    var colorIndex by remember { mutableIntStateOf(original?.colorIndex ?: 0) }
    var holiday by remember { mutableStateOf(original?.holiday ?: vm.holiday ?: Holiday.NEW_YEAR) }
    var priority by remember { mutableIntStateOf(original?.priority ?: 2) }
    var importing by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var triedToSave by remember { mutableStateOf(false) }

    val priceValue = price.replace(',', '.').toDoubleOrNull()
    val titleError = title.isBlank()
    val priceError = priceValue == null || priceValue < 0

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            importing = true
            imageUri = runCatching { vm.importImage(uri) }.getOrNull() ?: imageUri
            importing = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 120.dp),
        ) {
            Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Icons.AutoMirrored.Rounded.ArrowBack) { vm.screen = Screen.List }
                Spacer(Modifier.width(14.dp))
                Text(
                    if (original == null) "Нове бажання" else "Редагування",
                    color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f),
                )
                if (original != null) RoundIcon(Icons.Rounded.DeleteOutline, tint = Festive.Danger) { confirmDelete = true }
            }

            // ---------- Зображення ----------
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .shadow(26.dp, RoundedCornerShape(32.dp), spotColor = Festive.covers[colorIndex][0])
                    .clip(RoundedCornerShape(32.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = Triple(imageUri, emoji, colorIndex),
                    transitionSpec = { (scaleIn(initialScale = 0.85f) + fadeIn()) togetherWith fadeOut() },
                    label = "cover",
                ) { (uri, e, c) ->
                    WishImage(uri, e, c, Modifier.fillMaxSize(), emojiSize = 96)
                }
                if (importing) CircularProgressIndicator(color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SourceButton(Icons.Rounded.PhotoLibrary, "Галерея", Modifier.weight(1f)) {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                SourceButton(Icons.Rounded.Link, "Посилання", Modifier.weight(1f)) { showUrlDialog = true }
                SourceButton(Icons.Rounded.EmojiEmotions, "Емодзі", Modifier.weight(1f), selected = imageUri == null) { imageUri = null }
            }
            if (imageUri == null) {
                Spacer(Modifier.height(14.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(emojis) { e ->
                        val selected = e == emoji
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Festive.cover(colorIndex) else SolidColor(Festive.Card))
                                .border(1.dp, Festive.Stroke, RoundedCornerShape(14.dp))
                                .bouncyClick { emoji = e },
                            contentAlignment = Alignment.Center,
                        ) { Text(e, fontSize = 24.sp) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Festive.covers.indices.forEach { i ->
                        val ring by animateDpAsState(if (i == colorIndex) 3.dp else 0.dp, label = "ring")
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(ring, Color.White, CircleShape)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Festive.cover(i))
                                .clickable { colorIndex = i },
                        )
                    }
                }
            }

            // ---------- Текстові поля ----------
            Spacer(Modifier.height(22.dp))
            FestiveField(
                title, { title = it }, "Назва", "Наприклад, «Навушники»",
                isError = triedToSave && titleError, errorText = "Вкажи, чого ти бажаєш",
            )
            Spacer(Modifier.height(12.dp))
            FestiveField(description, { description = it }, "Опис", "Колір, модель, розмір…", singleLine = false)
            Spacer(Modifier.height(12.dp))
            FestiveField(
                price, { price = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, "Вартість", "0",
                keyboardType = KeyboardType.Decimal, suffix = "₴",
                isError = triedToSave && priceError, errorText = "Вкажи ціну числом",
            )

            // ---------- Свято ----------
            SectionLabel("Свято")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Holiday.entries.forEach { h ->
                    val selected = h == holiday
                    Text(
                        "${h.emoji} ${h.title}",
                        color = if (selected) Color.White else Festive.TextSecondary,
                        fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) Festive.accent else SolidColor(Festive.Card))
                            .border(1.dp, if (selected) Color.Transparent else Festive.Stroke, CircleShape)
                            .clickable { holiday = h }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }

            // ---------- Пріоритет ----------
            SectionLabel("Наскільки хочеться?")
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Festive.Card)
                    .border(1.dp, Festive.Stroke, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PriorityStars(priority, size = 34.dp) { priority = it }
                Spacer(Modifier.width(14.dp))
                AnimatedContent(priority, label = "priorityLabel") { p ->
                    Text(priorityLabels[p - 1], color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }

        // ---------- Кнопка збереження ----------
        val canSave = !titleError && !priceError
        val saveAlpha by animateFloatAsState(if (canSave) 1f else 0.6f, label = "saveAlpha")
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Festive.Night)))
                .navigationBarsPadding()
                .padding(20.dp)
                .height(58.dp)
                .graphicsLayer { alpha = saveAlpha }
                .shadow(24.dp, CircleShape, spotColor = Festive.Pink)
                .clip(CircleShape)
                .background(Festive.accent)
                .bouncyClick {
                    triedToSave = true
                    if (canSave) {
                        vm.save(
                            Wish(
                                id = original?.id ?: 0,
                                title = title.trim(),
                                description = description.trim(),
                                price = priceValue,
                                imageUri = imageUri,
                                emoji = emoji,
                                colorIndex = colorIndex,
                                holiday = holiday,
                                priority = priority,
                                received = original?.received ?: false,
                                createdAt = original?.createdAt ?: System.currentTimeMillis(),
                            ),
                        )
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Check, null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text(
                if (original == null) "Додати до списку" else "Зберегти зміни",
                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp,
            )
        }
    }

    if (showUrlDialog) UrlDialog(onDismiss = { showUrlDialog = false }) {
        imageUri = it
        showUrlDialog = false
    }

    if (confirmDelete && original != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Festive.Card,
            title = { Text("Видалити бажання?") },
            text = { Text("«${original.title}» зникне зі списку.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(original)
                    vm.screen = Screen.List
                }) { Text("Видалити", color = Festive.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Скасувати") } },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text, color = Festive.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp),
    )
}

@Composable
private fun RoundIcon(icon: ImageVector, tint: Color = Color.White, onClick: () -> Unit) {
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Festive.Card)
            .border(1.dp, Festive.Stroke, CircleShape)
            .bouncyClick(onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint) }
}

@Composable
private fun SourceButton(icon: ImageVector, text: String, modifier: Modifier, selected: Boolean = false, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Festive.Card2 else Festive.Card)
            .border(1.dp, if (selected) Festive.Pink else Festive.Stroke, RoundedCornerShape(18.dp))
            .bouncyClick(onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = Festive.Gold)
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun FestiveField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    placeholder: String,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    suffix: String? = null,
    isError: Boolean = false,
    errorText: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = Festive.TextMuted) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        isError = isError,
        supportingText = if (isError && errorText != null) ({ Text(errorText) }) else null,
        suffix = suffix?.let { { Text(it, color = Festive.Gold, fontWeight = FontWeight.Bold) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Festive.Pink,
            unfocusedBorderColor = Festive.Stroke,
            focusedLabelColor = Festive.Pink,
            unfocusedLabelColor = Festive.TextSecondary,
            focusedContainerColor = Festive.Card,
            unfocusedContainerColor = Festive.Card,
            cursorColor = Festive.Pink,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun UrlDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var url by remember { mutableStateOf("https://") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Festive.Card,
        title = { Text("Посилання на картинку") },
        text = { FestiveField(url, { url = it }, "URL", "https://…", keyboardType = KeyboardType.Uri) },
        confirmButton = {
            TextButton(onClick = { if (url.startsWith("http")) onConfirm(url.trim()) }) { Text("Додати") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } },
    )
}
