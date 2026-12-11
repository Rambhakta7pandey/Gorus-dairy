package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.LocalStrings
import com.example.util.SplashSoundPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun GorusSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val strings = LocalStrings.current

    val logoScale = remember { Animatable(0.45f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }
    val textProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (!isPreview) {
            launch { SplashSoundPlayer.playOpeningChime(context) }
        }
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            ringProgress.animateTo(1f, animationSpec = tween(1250, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180L)
            textProgress.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }
        delay(1650L)
        onFinished()
    }

    val topNavy = Color(0xFF0A244D)
    val midBlue = Color(0xFF164178)
    val meadowGreen = Color(0xFF1F5B48)
    val warmGold = Color(0xFFFFD57E)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topNavy, midBlue, meadowGreen)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("gorus_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Animated expanding sunrise & milk-ripple rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.44f)
            val baseRadius = size.minDimension * 0.16f
            val p = ringProgress.value

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        warmGold.copy(alpha = (0.28f * (1f - p * 0.35f)).coerceIn(0f, 1f)),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * (1.8f + p * 1.4f)
                ),
                radius = baseRadius * (1.8f + p * 1.4f),
                center = center
            )

            val outerRadius = baseRadius * (0.9f + p * 1.35f)
            drawCircle(
                color = Color.White.copy(alpha = ((1f - p) * 0.35f).coerceIn(0f, 1f)),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

            val innerP = ((p - 0.18f) / 0.82f).coerceIn(0f, 1f)
            if (innerP > 0f) {
                drawCircle(
                    color = warmGold.copy(alpha = ((1f - innerP) * 0.40f).coerceIn(0f, 1f)),
                    radius = baseRadius * (0.85f + innerP * 1.15f),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 14.dp,
                color = Color.White,
                modifier = Modifier
                    .size(116.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.gorus_app_icon_1796976558153),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp))
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            val slideOffsetY = ((1f - textProgress.value) * 24f).roundToInt()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(0, slideOffsetY) }
                    .alpha(textProgress.value)
            ) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
