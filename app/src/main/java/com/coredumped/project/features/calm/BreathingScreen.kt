package com.coredumped.project.features.calm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppBackButton
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.coredumped.project.navigation.safePopBackStack

private enum class BreathPhase(val resId: Int) {
    INHALE(R.string.breathing_inhale),
    HOLD(R.string.breathing_hold),
    EXHALE(R.string.breathing_exhale)
}

/**
 * Calming co-regulation screen guiding a slow 4s-2s-4s breathing cycle
 * with a blooming lotus visual and gentle spoken voice cues.
 */
@Composable
fun BreathingScreen(navController: NavController) {
    val context = LocalContext.current
    var phase by remember { mutableStateOf(BreathPhase.INHALE) }
    var cycleCount by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0.35f) }

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    LaunchedEffect(Unit) {
        while (true) {
            phase = BreathPhase.INHALE
            SpeechHelper.speakRes(context, R.string.breathing_inhale)
            progress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 4000, easing = FastOutSlowInEasing)
            )

            phase = BreathPhase.HOLD
            SpeechHelper.speakRes(context, R.string.breathing_hold)
            delay(2000)

            phase = BreathPhase.EXHALE
            SpeechHelper.speakRes(context, R.string.breathing_exhale)
            progress.animateTo(
                targetValue = 0.35f,
                animationSpec = tween(durationMillis = 4000, easing = FastOutSlowInEasing)
            )

            cycleCount++
            delay(400)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D47A1), Color(0xFF1565C0), Color(0xFF4DD0E1))
                )
            )
    ) {
        // Soft breathing lotus & ripple canvas
        Canvas(
            modifier = Modifier
                .size(340.dp)
                .align(Alignment.Center)
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension * 0.45f
            val currentRadius = maxRadius * progress.value

            // Outer gentle ripples
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = currentRadius * 1.35f,
                center = center
            )
            drawCircle(
                color = Color(0xFF80DEEA).copy(alpha = 0.25f),
                radius = currentRadius * 1.15f,
                center = center
            )

            // 8 glowing lotus petals expanding radially with breath
            val petalCount = 8
            val petalRadius = currentRadius * 0.42f
            val orbit = currentRadius * 0.52f
            for (i in 0 until petalCount) {
                val angle = (i * (2.0 * PI / petalCount)).toFloat()
                val px = center.x + orbit * cos(angle)
                val py = center.y + orbit * sin(angle)
                drawCircle(
                    color = Color(0xFFF48FB1).copy(alpha = 0.8f),
                    radius = petalRadius,
                    center = Offset(px, py)
                )
            }

            // Warm golden flower center
            drawCircle(
                color = Color(0xFFFFF59D),
                radius = currentRadius * 0.42f,
                center = center
            )
        }

        // Top breath counter pill
        Card(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(18.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.22f))
        ) {
            Text(
                text = stringResource(R.string.breathing_cycles_format, cycleCount),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Bottom guidance banner
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.35f))
            ) {
                Text(
                    text = stringResource(phase.resId),
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        AppBackButton(
            onClick = {
                SpeechHelper.stop()
                navController.safePopBackStack()
            },
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}
