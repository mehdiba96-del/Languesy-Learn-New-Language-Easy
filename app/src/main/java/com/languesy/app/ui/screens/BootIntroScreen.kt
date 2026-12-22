package com.languesy.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.delay

@Composable
fun BootIntroScreen(onFinished: () -> Unit) {
    val colors = LocalLanguesyColors.current
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    var showTagline by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(550))
        logoScale.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        showTagline = true
        delay(1350)
        onFinished()
    }

    LanguesyBackground {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.accentBrass.copy(alpha = 0.28f),
                                    colors.accentTeal.copy(alpha = 0.24f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "L",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentBrass
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "Languesy",
                    modifier = Modifier
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedVisibility(
                    visible = showTagline,
                    enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 2 }
                ) {
                    Text(
                        text = "Learn New Language Easy",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accentTeal,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }
}
