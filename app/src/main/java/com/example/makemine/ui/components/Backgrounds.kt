package com.example.makemine.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset

@Composable
fun ScreenGradientBackground(
    colors: List<Color>,
    start: Offset = Offset(0f, 0f),
    end: Offset = Offset(0f, 1f), // default vertical
    content: @Composable () -> Unit
) {
    val brush = Brush.linearGradient(colors = colors, start = start, end = end)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush)
    ) {
        content()
    }
}
