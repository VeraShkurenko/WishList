package com.example.wishlist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wishlist.ui.Snowfall
import com.example.wishlist.ui.WishEditorScreen
import com.example.wishlist.ui.WishListScreen
import com.example.wishlist.ui.theme.Festive
import com.example.wishlist.ui.theme.WishTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            WishTheme { WishListApp() }
        }
    }
}

@Composable
fun WishListApp(vm: WishViewModel = viewModel()) {
    BackHandler(enabled = vm.screen is Screen.Editor) { vm.screen = Screen.List }

    Box(
        Modifier
            .fillMaxSize()
            .background(Festive.sky),
    ) {
        Snowfall(Modifier.fillMaxSize())
        AnimatedContent(
            targetState = vm.screen,
            transitionSpec = {
                if (targetState is Screen.Editor) {
                    (slideInVertically(tween(350)) { it / 3 } + fadeIn()) togetherWith fadeOut(tween(150))
                } else {
                    fadeIn(tween(250)) togetherWith (slideOutVertically(tween(300)) { it / 3 } + fadeOut())
                }
            },
            label = "screen",
        ) { screen ->
            when (screen) {
                Screen.List -> WishListScreen(vm)
                is Screen.Editor -> WishEditorScreen(vm, screen.wish)
            }
        }
    }
}
