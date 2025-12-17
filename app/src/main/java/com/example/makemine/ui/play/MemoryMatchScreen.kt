package com.example.makemine.ui.play

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.components.GradientButton
import com.example.makemine.ui.theme.*

// Single fixed layout: 3 rows x 3 columns

private data class MemoryCard(
    val uid: Int,           // unique per card instance
    val itemId: Int,        // refers to MemoryItem.id to detect match
    val name: String,
    val image: String,
    val isBonus: Boolean,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

@Composable
fun MemoryMatchScreen(onBack: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    // Fixed single level

    // Game state
    var deck by remember { mutableStateOf(listOf<MemoryCard>()) }
    var firstPick by remember { mutableStateOf<MemoryCard?>(null) }
    var secondPick by remember { mutableStateOf<MemoryCard?>(null) }
    var moves by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var showCongratulations by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    // Timer
    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            elapsed += 1
        }
    }

    fun generateDeck(pairs: Int): List<MemoryCard> {
        val chosen = MemoryAssets.items.shuffled().take(pairs)
        // Duplicate each to form pairs; assign unique uids
        val instances = chosen.flatMap { item ->
            listOf(
                MemoryCard(uid = Random.nextInt(), itemId = item.id, name = item.name, image = item.image, isBonus = item.isBonus),
                MemoryCard(uid = Random.nextInt(), itemId = item.id, name = item.name, image = item.image, isBonus = item.isBonus)
            )
        }
        return instances.shuffled()
    }

    suspend fun flipBackAfterDelay() {
        delay(1000)
        deck = deck.map { c ->
            if (c.uid == firstPick?.uid || c.uid == secondPick?.uid) c.copy(isFaceUp = false) else c
        }
        firstPick = null
        secondPick = null
    }

    fun onCardTap(card: MemoryCard) {
        if (!started || secondPick != null) return
        if (card.isMatched || card.isFaceUp) return

        // Start timer at first user action
        if (!running) running = true

        deck = deck.map { if (it.uid == card.uid) it.copy(isFaceUp = true) else it }

        if (firstPick == null) {
            firstPick = deck.first { it.uid == card.uid }
        } else if (secondPick == null) {
            secondPick = deck.first { it.uid == card.uid }
            moves += 1

            // Evaluate match
            val a = firstPick!!
            val b = secondPick!!
            if (a.itemId == b.itemId) {
                // Match
                val bonus = if (a.isBonus && b.isBonus) 20 else 0
                score += 10 + bonus
                deck = deck.map {
                    if (it.uid == a.uid || it.uid == b.uid) it.copy(isMatched = true) else it
                }
                firstPick = null
                secondPick = null

                // Check win
                val won = deck.all { it.isMatched }
                if (won) {
                    running = false
                    showCongratulations = true
                }
            } else {
                // Not a match -> flip back after delay
                // Use LaunchedEffect keying on current pair uids to avoid race
                scope.launch {
                    flipBackAfterDelay()
                }
            }
        }
    }

    fun startGame() {
        val columns = 3
        val rows = 3
        val pairs = (rows * columns) / 2 // 4 pairs
        deck = generateDeck(pairs)
        started = true
        firstPick = null
        secondPick = null
        moves = 0
        score = 0
        elapsed = 0
        running = false
    }

    fun replay() { 
        showCongratulations = false
        startGame() 
    }

    ScreenGradientBackground(colors = listOf(LightBlueStart, LightBlueEnd)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Top
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ButtonPurple) }
                Text("Memory Match", style = MaterialTheme.typography.titleLarge, color = HeadingPurple)
                Spacer(Modifier.size(48.dp))
            }

            Spacer(Modifier.height(8.dp))

            // Auto-start single level
            LaunchedEffect(Unit) {
                if (!started) startGame()
            }

            if (started) {
                // HUD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatPill(title = "Moves", value = moves.toString())
                    StatPill(title = "Score", value = score.toString())
                    val mm = (elapsed / 60).toString().padStart(2, '0')
                    val ss = (elapsed % 60).toString().padStart(2, '0')
                    StatPill(title = "Time", value = "$mm:$ss")
                }

                Spacer(Modifier.height(12.dp))

                // Grid (fixed 3x3)
                val columns = 3
                val rows = 3
                val totalSlots = rows * columns
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(count = totalSlots, key = { it }) { index ->
                        if (index < deck.size) {
                            val card = deck[index]
                            MemoryCardView(
                                card = card,
                                onClick = { onCardTap(card) }
                            )
                        } else {
                            // empty filler to keep requested rows x columns
                            Box(
                                modifier = Modifier
                                    .aspectRatio(0.75f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Transparent)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GradientButton(text = if (deck.all { it.isMatched }) "Play Again" else "Replay", useGradient = true, modifier = Modifier.weight(1f)) { replay() }
                }
            }
        }
        
        // Congratulations Dialog
        if (showCongratulations) {
            CongratulationsDialog(
                moves = moves,
                time = elapsed,
                score = score,
                onPlayAgain = { replay() },
                onDismiss = { showCongratulations = false }
            )
        }
    }
}

@Composable
private fun StatPill(title: String, value: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = ButtonPurple, fontWeight = FontWeight.SemiBold)
            Text(value, color = AccentOrange, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MemoryCardView(card: MemoryCard, onClick: () -> Unit, corner: Dp = 16.dp) {
    val shape = RoundedCornerShape(corner)
    // Face background is now plain white (no orange gradient)
    val faceGradient = Brush.verticalGradient(listOf(Color.White, Color.White))
    val backGradient = Brush.verticalGradient(listOf(Color(0xFFBBDEFB), Color(0xFF90CAF9)))

    val containerColor = when {
        card.isMatched -> Color(0xFFB2DFDB)
        card.isFaceUp -> Color.White
        else -> Color.Transparent
    }

    // Flip animation
    val rotation by animateFloatAsState(
        targetValue = if (card.isFaceUp || card.isMatched) 180f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "flip"
    )
    val density = LocalDensity.current
    val cameraDistance = 16 * density.density

    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .graphicsLayer {
                this.cameraDistance = cameraDistance
                rotationY = rotation
            }
            .clickable(enabled = !card.isMatched) { onClick() },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (rotation >= 90f) {
                // Face-up (rotate inner content back to readable)
                val context = LocalContext.current
                val resId = remember(card.image) {
                    val base = card.image.substringBeforeLast('.')
                    context.resources.getIdentifier(base, "drawable", context.packageName)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .background(faceGradient)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (resId != 0) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(0.98f)
                        )
                    } else {
                        Spacer(Modifier)
                    }
                }
            } else {
                // Back side
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(backGradient),
                    contentAlignment = Alignment.Center
                ) {
                    // No text on back side to satisfy image-only requirement
                    Spacer(Modifier)
                }
            }
        }
    }
}

@Composable
private fun CongratulationsDialog(
    moves: Int,
    time: Int,
    score: Int,
    onPlayAgain: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Trophy Icon
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Trophy",
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(64.dp)
                )

                Text(
                    text = "Congratulations!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = HeadingPurple,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "You matched all pairs",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ButtonPurple,
                    textAlign = TextAlign.Center
                )

                // Stats
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardLavender),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Moves:", fontWeight = FontWeight.SemiBold, color = ButtonPurple)
                            Text(moves.toString(), fontWeight = FontWeight.Bold, color = AccentOrange)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            val mm = (time / 60).toString().padStart(2, '0')
                            val ss = (time % 60).toString().padStart(2, '0')
                            Text("Time:", fontWeight = FontWeight.SemiBold, color = ButtonPurple)
                            Text("$mm:$ss", fontWeight = FontWeight.Bold, color = AccentOrange)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Score:", fontWeight = FontWeight.SemiBold, color = ButtonPurple)
                            Text(score.toString(), fontWeight = FontWeight.Bold, color = AccentOrange)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GradientButton(text = "Play Again", useGradient = true, modifier = Modifier.weight(1f)) { onPlayAgain() }
                }
            }
        }
    }
}
