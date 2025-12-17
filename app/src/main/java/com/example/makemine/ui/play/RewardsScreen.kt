package com.example.makemine.ui.play

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.makemine.ui.theme.AccentOrange
import com.example.makemine.ui.theme.AccentOrangeLight
import com.example.makemine.ui.theme.HeadingPurple
import com.example.makemine.ui.theme.BodyGray
import com.example.makemine.data.FakeAuthRepository

@Composable
private fun showToast(message: String, showToast: Boolean, onToastShown: () -> Unit) {
    if (showToast) {
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            onToastShown()
        }
    }
}

@Composable
fun RewardsScreen(
    onBack: () -> Unit = {},
    onPlay: () -> Unit = {}
) {
    var showPointsToast by remember { mutableStateOf(false) }
    var showRewardsToast by remember { mutableStateOf(false) }
    val user = FakeAuthRepository.getCurrentUser()
    val points = user?.coins ?: 0
    
    showToast("Refreshing points...", showPointsToast) {
        showPointsToast = false
    }
    
    showToast("Refreshing rewards...", showRewardsToast) {
        showRewardsToast = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
    ) {
        // Header with back button and total gems
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = HeadingPurple
                )
            }
            Text(
                "🎉 Your Rewards",
                style = MaterialTheme.typography.headlineLarge,
                color = HeadingPurple,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        
        Text(
            "Track your points, unlock gifts, and enjoy your benefits!",
            style = MaterialTheme.typography.bodyMedium,
            color = BodyGray,
            modifier = Modifier.padding(top = 4.dp, start = 56.dp)
        )
        
        // Points Display
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(AccentOrange, AccentOrangeLight)
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "⭐ Current Points",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Diamond,
                            contentDescription = "Gems",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            points.toString(),
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "Earn more points by completing actions, playing games, or making purchases!",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
        
        // Get More Coins Button
        Button(
            onClick = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentOrange
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Get More Coins",
                fontWeight = FontWeight.Bold
            )
        }
        
        // Redeem Now Button
        Button(
            onClick = { /* TODO: Implement redeem functionality */ },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = HeadingPurple
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Redeem Now",
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}