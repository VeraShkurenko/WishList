package com.example.wishlist.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.util.Locale

/** Зимова «святкова» палітра. */
object Festive {
    val Night = Color(0xFF0A0F2C)
    val NightTop = Color(0xFF1B1446)
    val Card = Color(0xFF161B3D)
    val Card2 = Color(0xFF232A57)
    val Stroke = Color(0x26FFFFFF)
    val Pink = Color(0xFFFF6B8B)
    val Magenta = Color(0xFFC026D3)
    val Indigo = Color(0xFF4F46E5)
    val Gold = Color(0xFFFFD166)
    val Mint = Color(0xFF34D399)
    val Danger = Color(0xFFF43F5E)
    val TextSecondary = Color(0xB3FFFFFF)
    val TextMuted = Color(0x73FFFFFF)

    val accent = Brush.linearGradient(listOf(Pink, Magenta, Indigo))
    val gold = Brush.linearGradient(listOf(Gold, Color(0xFFFF9F43)))
    val sky = Brush.verticalGradient(listOf(NightTop, Night, Night))

    /** Фони для «емодзі-обкладинок» бажань. */
    val covers = listOf(
        listOf(Color(0xFFFF6B8B), Color(0xFFC026D3)),
        listOf(Color(0xFFFFB26B), Color(0xFFFF6B8B)),
        listOf(Color(0xFF34D399), Color(0xFF0EA5E9)),
        listOf(Color(0xFF818CF8), Color(0xFFC026D3)),
        listOf(Color(0xFFFFD166), Color(0xFFFF9F43)),
        listOf(Color(0xFFF43F5E), Color(0xFF7C3AED)),
        listOf(Color(0xFF22D3EE), Color(0xFF4F46E5)),
        listOf(Color(0xFF10B981), Color(0xFF065F46)),
    )

    fun cover(index: Int) = Brush.linearGradient(covers[index.mod(covers.size)])
}

@Composable
fun WishTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Festive.Pink,
            onPrimary = Color.White,
            secondary = Festive.Gold,
            tertiary = Festive.Mint,
            background = Festive.Night,
            surface = Festive.Card,
            surfaceContainer = Festive.Card,
            surfaceContainerHigh = Festive.Card2,
            surfaceContainerHighest = Festive.Card2,
            onSurface = Color.White,
            onSurfaceVariant = Festive.TextSecondary,
            outline = Festive.Stroke,
            error = Festive.Danger,
        ),
        content = content,
    )
}

private val money = NumberFormat.getNumberInstance(Locale.forLanguageTag("uk-UA")).apply {
    maximumFractionDigits = 2
}

fun Double.uah(): String = money.format(this) + " ₴"
