package com.example.wishlist.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.wishlist.data.Wish
import com.example.wishlist.ui.theme.Festive
import com.example.wishlist.ui.theme.uah
import java.io.File

/** «Пружне» натискання. */
@Composable
fun Modifier.bouncyClick(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.5f), label = "press")
    return scale(scale).clickable(interactionSource = source, indication = null, onClick = onClick)
}

/** Зображення бажання: фото (файл або посилання) чи емодзі на градієнті. */
@Composable
fun WishImage(imageUri: String?, emoji: String, colorIndex: Int, modifier: Modifier = Modifier, emojiSize: Int = 44) {
    Box(modifier.background(Festive.cover(colorIndex)), contentAlignment = Alignment.Center) {
        if (imageUri.isNullOrBlank()) {
            Text(emoji, fontSize = emojiSize.sp)
        } else {
            val model: Any = if (imageUri.startsWith("/")) File(imageUri) else imageUri
            AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
    }
}

@Composable
fun PriorityStars(priority: Int, size: Dp = 14.dp, onSelect: ((Int) -> Unit)? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        (1..3).forEach { i ->
            val active = i <= priority
            val scale by animateFloatAsState(
                if (active) 1f else 0.85f,
                spring(dampingRatio = Spring.DampingRatioHighBouncy),
                label = "star",
            )
            Icon(
                Icons.Rounded.Star, null,
                tint = if (active) Festive.Gold else Festive.Stroke,
                modifier = Modifier
                    .size(size)
                    .scale(scale)
                    .then(if (onSelect != null) Modifier.clickable { onSelect(i) } else Modifier),
            )
        }
    }
}

/** Картка бажання з кастомною версткою: зображення, назва, опис, вартість, свято, пріоритет. */
@Composable
fun WishCard(wish: Wish, onClick: () -> Unit, onToggleReceived: () -> Unit, modifier: Modifier = Modifier) {
    val contentAlpha by animateFloatAsState(if (wish.received) 0.55f else 1f, label = "alpha")
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Festive.Card)
            .border(1.dp, if (wish.received) Festive.Mint.copy(alpha = 0.4f) else Festive.Stroke, RoundedCornerShape(28.dp))
            .bouncyClick(onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            WishImage(
                wish.imageUri, wish.emoji, wish.colorIndex,
                Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .alpha(contentAlpha),
            )
            Text(
                wish.holiday.emoji, fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color(0x66000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(
            Modifier
                .weight(1f)
                .alpha(contentAlpha),
        ) {
            Text(
                wish.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                textDecoration = if (wish.received) TextDecoration.LineThrough else null,
            )
            if (wish.description.isNotBlank()) {
                Text(
                    wish.description, color = Festive.TextSecondary, fontSize = 13.sp, lineHeight = 17.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    wish.price.uah(), color = Festive.Gold, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                PriorityStars(wish.priority)
            }
        }
        Spacer(Modifier.width(10.dp))
        ReceivedCheck(wish.received, onToggleReceived)
    }
}

@Composable
private fun ReceivedCheck(checked: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (checked) 1.1f else 1f, spring(dampingRatio = Spring.DampingRatioHighBouncy), label = "check")
    val border by animateColorAsState(if (checked) Festive.Mint else Festive.TextMuted, label = "checkBorder")
    Box(
        Modifier
            .size(30.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (checked) SolidColor(Festive.Mint) else SolidColor(Color.Transparent))
            .border(2.dp, border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, "Отримано", tint = Festive.Night, modifier = Modifier.size(18.dp))
    }
}
