package com.example.makemine.ui.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.makemine.ui.components.ScreenGradientBackground
import kotlinx.coroutines.launch
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.nativeCanvas

private data class WheelSlice(val label: String, val value: Int?, val color: Color)

@Composable
fun SpinWheelScreen(onBack: () -> Unit = {}) {
    // Coins and spins (simple in-memory for now)
    var coins by remember { mutableIntStateOf(0) }
    var spinsLeft by remember { mutableIntStateOf(3) }
    val scope = rememberCoroutineScope()

    val slices = remember {
        listOf(
            WheelSlice("5", 5, Color(0xFFFFC107)),
            WheelSlice("10", 10, Color(0xFFFF80AB)),
            WheelSlice("20", 20, Color(0xFF7E57C2)),
            WheelSlice("50", 50, Color(0xFF42A5F5)),
            WheelSlice("100", 100, Color(0xFF66BB6A)),
            WheelSlice("JACKPOT\n200", 200, Color(0xFFFF7043)),
            WheelSlice("BONUS\nSPIN", null, Color(0xFFFFD54F)),
            WheelSlice("TRY\nAGAIN", 0, Color(0xFFB0BEC5))
        )
    }

    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var showResult by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf("") }
    var resultDeltaCoins by remember { mutableIntStateOf(0) }
    var bonusSpin by remember { mutableStateOf(false) }

    suspend fun spin() {
        if (isSpinning || spinsLeft <= 0) return
        isSpinning = true
        showResult = false
        resultText = ""
        resultDeltaCoins = 0
        bonusSpin = false

        // Choose random target slice
        val sliceCount = slices.size
        val targetIndex = (0 until sliceCount).random()
        val degreesPerSlice = 360f / sliceCount
        val targetAngleCenter = targetIndex * degreesPerSlice + degreesPerSlice / 2f

        // Canvas angles start at 0° at 3 o'clock. Our pointer is at TOP (12 o'clock) = 270°.
        // Rotate wheel so that the chosen slice center lands at 270°.
        val extraSpins = 5 * 360f
        val alignToTop = (270f - targetAngleCenter + 360f) % 360f
        val targetRotation = extraSpins + alignToTop

        rotation.stop()
        rotation.snapTo(rotation.value % 360f)
        rotation.animateTo(
            targetRotation,
            animationSpec = tween(durationMillis = 2800, easing = LinearEasing)
        )

        // Determine result
        val landed = slices[targetIndex]
        when (landed.label) {
            "BONUS\nSPIN" -> {
                bonusSpin = true
                resultText = "\uD83D\uDD04 Bonus Spin! Try again for free."
            }
            "TRY\nAGAIN" -> {
                resultDeltaCoins = 0
                resultText = "\uD83D\uDE22 Oops… Try Again!"
            }
            else -> {
                val won = landed.value ?: 0
                resultDeltaCoins = won
                resultText = if (won == 200) {
                    "\uD83D\uDC8E Jackpot! You won 200 Coins!"
                } else {
                    "\uD83C\uDF89 You won $won Coins!"
                }
            }
        }

        // Update spins
        if (!bonusSpin) spinsLeft = (spinsLeft - 1).coerceAtLeast(0)
        showResult = true
        isSpinning = false
    }

    fun claimReward() {
        if (resultDeltaCoins > 0) coins += resultDeltaCoins
        // If bonus spin, do not modify spins (already handled)
        showResult = false
    }

    ScreenGradientBackground(colors = listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back") }
                Text("Spin Wheel", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(48.dp))
            }

            // Balance and spins
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("\uD83D\uDCB0 Coins: $coins", fontWeight = FontWeight.Bold)
                Text("Spins Left: $spinsLeft/3", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(8.dp))

            // Wheel
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.size(280.dp)) {
                    WheelCanvas(rotation = rotation.value, slices = slices)
                    // Center Spin button
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = {
                                if (!isSpinning && (spinsLeft > 0 || bonusSpin)) {
                                    if (bonusSpin) bonusSpin = false
                                    scope.launch { spin() }
                                }
                            },
                            enabled = !isSpinning && (spinsLeft > 0 || bonusSpin)
                        ) { Text("Spin") }
                    }
                }
                // Pointer at top
                Canvas(modifier = Modifier.size(300.dp)) {
                    val w = size.width
                    val centerX = w / 2f
                    drawLine(
                        color = Color.Red,
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, 24f),
                        strokeWidth = 6f
                    )
                }
            }

            // Actual Spin Now button (large)
            Button(
                onClick = {
                    if (!isSpinning && (spinsLeft > 0 || bonusSpin)) {
                        if (bonusSpin) bonusSpin = false
                        scope.launch { spin() }
                    }
                },
                enabled = !isSpinning && (spinsLeft > 0 || bonusSpin),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("Spin Now", fontSize = 18.sp, fontWeight = FontWeight.Bold) }

            Spacer(Modifier.height(8.dp))
        }

        // no-op
    }

    // Result dialog
    if (showResult) {
        AlertDialog(
            onDismissRequest = { showResult = false },
            title = { Text("Result") },
            text = { Text(resultText, textAlign = TextAlign.Center) },
            confirmButton = {
                Button(onClick = { claimReward() }) { Text("Claim Reward") }
            },
            dismissButton = {
                if (spinsLeft > 0 || bonusSpin) {
                    TextButton(onClick = { showResult = false }) { Text("Spin Again") }
                }
            }
        )
    }
}

@Composable
private fun WheelCanvas(rotation: Float, slices: List<WheelSlice>) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val sliceCount = slices.size
        val sweep = 360f / sliceCount
        val inset = 8.dp.toPx()
        val radiusSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)
        val center = Offset(size.width / 2f, size.height / 2f)
        val textRadius = (radiusSize.width.coerceAtMost(radiusSize.height) / 2f) * 0.62f

        rotate(rotation) {
            slices.forEachIndexed { index, slice ->
                drawArc(
                    color = slice.color,
                    startAngle = index * sweep,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = radiusSize
                )

                // Draw label for this slice
                val midAngleDeg = index * sweep + sweep / 2f
                val rad = Math.toRadians(midAngleDeg.toDouble()).toFloat()
                val labelPos = Offset(
                    x = center.x + textRadius * kotlin.math.cos(rad),
                    y = center.y + textRadius * kotlin.math.sin(rad)
                )

                val labelText = when (slice.label) {
                    "5", "10", "20", "50", "100" -> "\uD83D\uDCB0 ${slice.label}"
                    else -> slice.label
                }

                val paint = Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.WHITE
                    textSize = 32f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                // Shadow stroke for readability
                val stroke = Paint(paint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    color = android.graphics.Color.BLACK
                }
                // Multi-line support for labels with \n
                val lines = labelText.split("\n")
                val lineHeight = paint.fontMetrics.bottom - paint.fontMetrics.top
                val totalHeight = lineHeight * lines.size
                val nc = drawContext.canvas.nativeCanvas
                lines.forEachIndexed { li, line ->
                    val y = labelPos.y - totalHeight / 2f + (li + 1) * lineHeight - paint.fontMetrics.bottom
                    nc.drawText(line, labelPos.x, y, stroke)
                    nc.drawText(line, labelPos.x, y, paint)
                }
            }
            // Border dotted ring
            drawArc(
                color = Color.White.copy(alpha = 0.6f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = radiusSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 12f), 0f)
                )
            )
        }
    }
}
