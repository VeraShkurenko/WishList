package com.example.wishlist.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

private const val FRAME_DELAY_MS = 33L

private class Flake(val x: Float, val speed: Float, val radius: Float, val sway: Float, val phase: Float, val alpha: Float)

/** Сніг, що повільно падає на фоні. Позиції рахуються від часу, тож анімація плавна на будь-якому пристрої. */
@Composable
fun Snowfall(modifier: Modifier = Modifier, count: Int = 45) {
    val flakes = remember {
        List(count) {
            Flake(
                x = Random.nextFloat(),
                speed = 0.025f + Random.nextFloat() * 0.05f,
                radius = 1.2f + Random.nextFloat() * 3.2f,
                sway = 6f + Random.nextFloat() * 18f,
                phase = Random.nextFloat() * 6.28f,
                alpha = 0.25f + Random.nextFloat() * 0.6f,
            )
        }
    }
    var time by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { time = it - start }
            delay(FRAME_DELAY_MS) // ~30 кадрів/с — снігу більше не треба, а батарея дякує
        }
    }
    // Окремий графічний шар: перемальовується лише сніг, а не весь екран
    Canvas(modifier.graphicsLayer()) {
        val t = time / 1_000_000_000f
        flakes.forEach { f ->
            val y = ((f.phase / 6.28f + t * f.speed) % 1f) * (size.height + 20f) - 10f
            val x = f.x * size.width + sin(t * 0.8f + f.phase) * f.sway
            drawCircle(Color.White.copy(alpha = f.alpha), radius = f.radius * density / 2f, center = Offset(x, y))
        }
    }
}
