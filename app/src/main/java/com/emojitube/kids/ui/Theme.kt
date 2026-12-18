package com.emojitube.kids.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val bg = Color(0xFFFFF8E1)
    val accent = Color(0xFFE53935)
    val blue = Color(0xFF1E88E5)
    val chip = Color(0xFFFFE082)
    val muted = Color(0xFF8D6E63)
}

@Composable
fun EmojiTubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = AppColors.accent,
            onPrimary = Color.White,
            secondary = AppColors.blue,
            background = AppColors.bg,
            surface = Color.White,
        ),
        content = content,
    )
}
