package com.example.makemine.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.makemine.ui.components.GradientButton
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.theme.*

@Composable
fun QuizScreen(
    onBack: () -> Unit,
    onSubmit: (selectedIndex: Int?) -> Unit = {}
) {
    // Prepare a balanced set of 7 questions from the pool
    val questions = remember { QuizRepository.pickBalanced7() }
    var index by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    // Track eliminated options for 50/50 per question
    var eliminated by remember(index) { mutableStateOf<Set<Int>>(emptySet()) }

    val current = questions[index]
    val options = current.options
    val progress = (index + 1f) / questions.size.toFloat()

    ScreenGradientBackground(colors = listOf(LightBlueStart, LightBlueEnd)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Top
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ButtonPurple)
                }
                Text(
                    text = "Question ${index + 1}/${questions.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = HeadingPurple
                )
                Spacer(Modifier.size(48.dp)) // balance layout
            }

            Spacer(Modifier.height(8.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x33FFFFFF)),
                color = AccentOrange,
                trackColor = Color(0x22FFFFFF)
            )

            Spacer(Modifier.height(16.dp))

            // Question Card
            Card(
                colors = CardDefaults.cardColors(containerColor = CardLavender),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = current.question,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                    color = HeadingPurple,
                    modifier = Modifier.padding(20.dp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(16.dp))

            // Options (skip eliminated ones if 50/50 used)
            options.forEachIndexed { optIndex, text ->
                if (optIndex in eliminated) return@forEachIndexed
                val isSelected = selected == optIndex
                val strokeColor = if (isSelected) AccentOrange else Color(0x33000000)
                val bg = if (isSelected) Brush.horizontalGradient(listOf(AccentOrange, AccentOrangeLight)) else null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (bg != null) Modifier.background(bg) else Modifier.background(Color.White)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Color.Transparent else Color(0x22000000),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { selected = optIndex }
                        .padding(vertical = 14.dp, horizontal = 16.dp)
                ) {
                    Text(
                        text = "${'A' + optIndex}.  $text",
                        color = if (isSelected) Color.White else BodyGray,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Bottom actions
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GradientButton(text = "50/50", useGradient = true, modifier = Modifier.weight(1f)) {
                    // Eliminate two options (randomly) to help user decide; since no correct answer, we just reduce choice
                    val available = options.indices.filter { it != selected && it !in eliminated }
                    val removeCount = (available.size - 2).coerceAtMost(2).coerceAtLeast(0)
                    if (removeCount > 0) {
                        eliminated = eliminated + available.shuffled().take(removeCount).toSet()
                    }
                }
                GradientButton(text = "Skip", useGradient = true, modifier = Modifier.weight(1f)) {
                    if (index < questions.lastIndex) {
                        index += 1
                        selected = null
                        eliminated = emptySet()
                    } else {
                        onSubmit(null)
                    }
                }
                GradientButton(text = if (index == questions.lastIndex) "Finish" else "Next", useGradient = true, modifier = Modifier.weight(1.2f)) {
                    if (index < questions.lastIndex) {
                        index += 1
                        selected = null
                        eliminated = emptySet()
                    } else {
                        onSubmit(selected)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
