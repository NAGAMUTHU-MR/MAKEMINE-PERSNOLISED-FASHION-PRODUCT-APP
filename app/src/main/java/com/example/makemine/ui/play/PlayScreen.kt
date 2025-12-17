package com.example.makemine.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.example.makemine.ui.components.GradientButton
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.theme.LightBlueEnd
import com.example.makemine.ui.theme.LightBlueStart

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(
    onQuiz: () -> Unit,
    onGame1: () -> Unit = {},
    onWheel: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    ScreenGradientBackground(colors = listOf(LightBlueStart, LightBlueEnd)) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            TopAppBar(
                title = { Text("Play") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider()

                // Primary quiz entry
                GradientButton(text = "Style Preference Quiz", useGradient = true, modifier = Modifier.fillMaxWidth()) {
                    onQuiz()
                }

                // More games can be added here
                GradientButton(text = "Fashion Memory Match", modifier = Modifier.fillMaxWidth()) { onGame1() }
                GradientButton(text = "Spin Wheel", modifier = Modifier.fillMaxWidth()) { onWheel() }
            }
        }
    }
}
