package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BossGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MaxAiCoreOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    liveRmsDb: Float,
    bossName: String = "Boss",
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "OrbRotation")
    
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val waveScale = remember { Animatable(1f) }
    LaunchedEffect(liveRmsDb, isListening) {
        if (isListening) {
            val target = 1f + (liveRmsDb / 15f).coerceIn(0f, 0.4f)
            waveScale.animateTo(target, tween(80))
        } else {
            waveScale.animateTo(1f, tween(300))
        }
    }

    val statusText = when {
        isListening -> "Listening to $bossName..."
        isSpeaking -> "Max Speaking..."
        else -> "Tap to give command"
    }

    val statusColor = when {
        isListening -> NeonCyan
        isSpeaking -> BossGold
        else -> TextSecondary
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(160.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
        ) {
            // Background Canvas Orb
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = (size.minDimension / 2f) * 0.72f * pulseScale * waveScale.value

                // Outer Glowing Halo
                val glowBrush = Brush.radialGradient(
                    colors = if (isListening) {
                        listOf(NeonCyan.copy(alpha = 0.45f), ElectricBlue.copy(alpha = 0.2f), Color.Transparent)
                    } else if (isSpeaking) {
                        listOf(BossGold.copy(alpha = 0.45f), ElectricBlue.copy(alpha = 0.2f), Color.Transparent)
                    } else {
                        listOf(NeonCyan.copy(alpha = 0.25f), Color.Transparent)
                    },
                    center = center,
                    radius = baseRadius * 1.35f
                )
                drawCircle(brush = glowBrush, radius = baseRadius * 1.35f, center = center)

                // Outer Ring 1
                drawCircle(
                    color = if (isListening) NeonCyan.copy(alpha = 0.7f) else if (isSpeaking) BossGold.copy(alpha = 0.7f) else NeonCyan.copy(alpha = 0.35f),
                    radius = baseRadius * 1.05f,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // Orbiting satellite dots
                for (i in 0 until 4) {
                    val angle = Math.toRadians((rotation + (i * 90.0)).toDouble())
                    val dotX = center.x + (baseRadius * 1.05f) * cos(angle).toFloat()
                    val dotY = center.y + (baseRadius * 1.05f) * sin(angle).toFloat()
                    drawCircle(
                        color = if (isListening) NeonCyan else if (isSpeaking) BossGold else ElectricBlue,
                        radius = 3.5.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                }

                // Inner Core Gradient
                val coreBrush = Brush.radialGradient(
                    colors = if (isListening) {
                        listOf(Color(0xFF80FAFF), NeonCyan, Color(0xFF005566))
                    } else if (isSpeaking) {
                        listOf(Color(0xFFFFE599), BossGold, Color(0xFF553A00))
                    } else {
                        listOf(Color(0xFF5CE1E6), ElectricBlue, Color(0xFF0D1B2A))
                    },
                    center = center,
                    radius = baseRadius
                )
                drawCircle(brush = coreBrush, radius = baseRadius, center = center)

                // Inner Tech Rings
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f),
                    radius = baseRadius * 0.55f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Central MAX Monogram
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "MAX",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp,
                        color = Color.White
                    )
                )
                Text(
                    text = "AI",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = if (isListening) NeonCyan else if (isSpeaking) BossGold else ElectricBlue
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = statusColor
            )
        )
    }
}
