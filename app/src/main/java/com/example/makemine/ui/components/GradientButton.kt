package com.example.makemine.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.makemine.ui.theme.AccentOrange
import com.example.makemine.ui.theme.AccentOrangeLight
import com.example.makemine.ui.theme.ButtonPurple

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(vertical = 14.dp),
    enabled: Boolean = true,
    gradientColors: List<Color> = listOf(AccentOrange, AccentOrangeLight),
    useGradient: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val gradient = Brush.horizontalGradient(gradientColors)

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    !enabled -> Brush.horizontalGradient(listOf(Color(0xFFBDBDBD), Color(0xFF9E9E9E)))
                    useGradient -> gradient
                    else -> SolidColor(Color.White)
                }
            )
            .clickable(enabled = enabled, interactionSource = interaction, indication = null) { onClick() }
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (useGradient) Color.White else ButtonPurple,
            fontWeight = FontWeight.Bold
        )
    }
}

