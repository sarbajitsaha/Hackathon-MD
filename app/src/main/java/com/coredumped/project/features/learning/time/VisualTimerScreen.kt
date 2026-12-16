package com.coredumped.project.features.learning.time

import android.media.Ringtone
import android.media.RingtoneManager
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.features.learning.time.components.ConfettiParticle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import com.coredumped.project.navigation.safePopBackStack

@Composable
fun VisualTimerScreen(navController: NavController) {
    val context = LocalContext.current

    // --- Timer State ---
    var selectedMinutes by remember { mutableIntStateOf(5) }
    var totalSeconds by remember { mutableLongStateOf(selectedMinutes * 60L) }
    var remainingSeconds by remember { mutableLongStateOf(totalSeconds) }
    var isRunning by remember { mutableStateOf(false) }
    var endTime by remember { mutableLongStateOf(0L) }

    // --- Alarm & Celebration State ---
    var alarmRingtone by remember { mutableStateOf<Ringtone?>(null) }
    var showBunnyCelebration by remember { mutableStateOf(false) }

    // --- Animations ---
    val elapsedSeconds = (totalSeconds - remainingSeconds).toFloat()
    val animatedElapsedSeconds by animateFloatAsState(
        targetValue = elapsedSeconds,
        animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
        label = "timer_sweep"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_transition")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRunning) 0.85f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    var showConfetti by remember { mutableStateOf(false) }
    val confettiParticles = remember { List(100) { ConfettiParticle() } }

    fun stopCelebration() {
        showBunnyCelebration = false
    }

    // --- Timer Logic (Accurate) ---
    LaunchedEffect(isRunning) {
        if (isRunning) {
            // Calculate when the timer should end based on current remaining time
            endTime = System.currentTimeMillis() + (remainingSeconds * 1000L)
            
            while (isRunning && remainingSeconds > 0) {
                val now = System.currentTimeMillis()
                val millisLeft = endTime - now
                if (millisLeft <= 0) {
                    remainingSeconds = 0
                } else {
                    // Round up to nearest second for display
                    remainingSeconds = (millisLeft + 999) / 1000
                }
                delay(100) // Update frequently to catch end time accurately
            }
        }
    }

    // Effect to handle completion
    LaunchedEffect(remainingSeconds, isRunning) {
        if (remainingSeconds <= 0L && isRunning) {
            isRunning = false
            showConfetti = true
            showBunnyCelebration = true
            SpeechHelper.speakRes(context, R.string.great_job)
            
             // Play Alarm
            try {
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

                val ringtone = RingtoneManager.getRingtone(context, alarmUri)
                // Starting playback is all we do here. Setting isRunning = false above cancels this
                // effect at its next suspension point, so a delay()+stop() here never ran and the
                // alarm (often a looping tone) rang until the child left the screen. The 3 s
                // auto-stop lives in its own effect below, keyed on the ringtone instance.
                ringtone?.play()
                alarmRingtone = ringtone
            } catch (e: Exception) {
                Log.e("TimerAlarm", "Error: ${e.message}")
            }
        }
    }

    // Auto-stop the alarm after 3 seconds (or immediately if the screen is left / re-keyed).
    LaunchedEffect(alarmRingtone) {
        val ringtone = alarmRingtone ?: return@LaunchedEffect
        try {
            delay(3000)
        } finally {
            try {
                if (ringtone.isPlaying) ringtone.stop()
            } catch (e: Exception) {
                Log.e("TimerAlarm", "Error auto-stopping alarm: ${e.message}")
            }
        }
    }

    // Cleanup alarm and video when component is disposed
    DisposableEffect(Unit) {
        onDispose {
            try {
                alarmRingtone?.let { ringtone ->
                    if (ringtone.isPlaying) {
                        ringtone.stop()
                    }
                }
                stopCelebration()
            } catch (e: Exception) {
                Log.e("TimerCleanup", "Error during cleanup: ${e.message}", e)
            }
        }
    }

    // Function to stop alarm manually (if needed)
    fun stopAlarm() {
        try {
            alarmRingtone?.let { ringtone ->
                if (ringtone.isPlaying) {
                    ringtone.stop()
                    Log.d("TimerAlarm", "Alarm stopped manually")
                }
            }
        } catch (e: Exception) {
            Log.e("TimerAlarm", "Error stopping alarm manually: ${e.message}", e)
        }
    }

    if (showConfetti) {
        LaunchedEffect(Unit) {
            while (true) {
                confettiParticles.forEach { it.update() }
                delay(16)
            }
        }
        LaunchedEffect(Unit) {
            delay(4000)
            showConfetti = false
            confettiParticles.forEach { it.reset() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        TwinkleActivityScaffold(
            onBack = {
                stopAlarm()
                stopCelebration()
                SpeechHelper.stop()
                navController.safePopBackStack()
            },
            centerTitle = stringResource(R.string.time_visual_timer)
        ) {
            // Main Layout
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // --- LEFT SIDE: ANIMATED TIMER ---
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                ) {
                    // Timer Canvas (background layer)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2, size.height / 2)
                        val canvasRadius = size.minDimension / 2

                        // 1. White Background
                        drawCircle(color = Color.White, radius = canvasRadius, center = center)

                        // 2. Red Time Arc (only show if not showing bunny celebration)
                        if (!showBunnyCelebration) {
                            val progressFraction = if (totalSeconds > 0) animatedElapsedSeconds / totalSeconds else 0f
                            val sweepAngle = progressFraction * 360f

                            if (sweepAngle > 0f) {
                                drawArc(
                                    color = Color(0xFFE53935).copy(alpha = pulseAlpha),
                                    startAngle = -90f,
                                    sweepAngle = sweepAngle,
                                    useCenter = true,
                                    topLeft = Offset(center.x - canvasRadius, center.y - canvasRadius),
                                    size = Size(canvasRadius * 2, canvasRadius * 2)
                                )
                            }
                        }

                        // 3. Gray Border
                        drawCircle(
                            color = Color(0xFFDDDDDD),
                            radius = canvasRadius,
                            center = center,
                            style = Stroke(width = 4f)
                        )

                        // 4. Ticks
                        val tickLength = canvasRadius * 0.08f
                        for (i in 0 until 12) {
                            val angle = -90 + (i * 30)
                            val angleRad = Math.toRadians(angle.toDouble())
                            val startX = center.x + (canvasRadius - tickLength) * cos(angleRad).toFloat()
                            val startY = center.y + (canvasRadius - tickLength) * sin(angleRad).toFloat()
                            val endX = center.x + canvasRadius * cos(angleRad).toFloat()
                            val endY = center.y + canvasRadius * sin(angleRad).toFloat()

                            drawLine(
                                color = if (i % 3 == 0) Color(0xFF444444) else Color(0xFFAAAAAA),
                                start = Offset(startX, startY),
                                end = Offset(endX, endY),
                                strokeWidth = if (i % 3 == 0) 6f else 3f
                            )
                        }
                    }


                    // Procedural Happy Bunny Eating Carrot Celebration (replaces 1.2 MB MP4)
                    if (showBunnyCelebration) {
                        HappyBunnyCarrotCanvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .align(Alignment.Center)
                                .clip(CircleShape)
                        )
                    }

                    // --- EMOJI ANIMATIONS (only show when celebration is not playing) ---
                    if (!showBunnyCelebration) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val boxSize = maxWidth
                            val radius = boxSize / 2

                            // 1. The Carrot
                            Text(
                                text = "🥕",
                                fontSize = 32.sp,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(y = -radius + 24.dp)
                            )

                            val progressFraction = if (totalSeconds > 0) animatedElapsedSeconds / totalSeconds else 0f
                            val sweepAngle = progressFraction * 360f
                            val orbitRadius = radius - 24.dp

                            val effectiveAngle = if (remainingSeconds == totalSeconds) -15f else sweepAngle
                            val rabbitAngleRad = Math.toRadians((-90 + effectiveAngle).toDouble())

                            val rabbitX = orbitRadius * cos(rabbitAngleRad).toFloat()
                            val rabbitY = orbitRadius * sin(rabbitAngleRad).toFloat()

                            Text(
                                text = "🐰",
                                fontSize = 32.sp,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(x = rabbitX, y = rabbitY)
                            )
                        }
                    }
                }
            }

            // --- RIGHT SIDE: CONTROLS ---
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                // 1. Time Display
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val minutes = remainingSeconds / 60
                    val seconds = remainingSeconds % 60

                    Text(
                        text = String.format(Locale.US, "%02d:%02d", minutes, seconds),
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF212121)
                    )

                    // Show "Great Job" only when finished
                    if (remainingSeconds == 0L && totalSeconds > 0L) {
                        Text(
                            text = stringResource(R.string.great_job),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }

                // 2. Controls Logic - Dynamic Switching
                if (remainingSeconds == 0L && totalSeconds > 0L) {
                    // --- FINISHED STATE ---
                    Button(
                        onClick = {
                            stopAlarm() // Stop alarm if still playing
                            stopCelebration()
                            isRunning = false
                            remainingSeconds = totalSeconds
                            showConfetti = false
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(72.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(36.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.reset_button), modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.reset_button), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    // --- RUNNING / SETUP STATE ---

                    // Adjustment Controls (Only when NOT running)
                    if (!isRunning) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // +/- Buttons
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (selectedMinutes > 1) {
                                            selectedMinutes--
                                            totalSeconds = selectedMinutes * 60L
                                            remainingSeconds = totalSeconds
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .shadow(2.dp, CircleShape)
                                        .background(Color.White, CircleShape)
                                ) {
                                    Icon(AppIcons.Remove, "Decrease", Modifier.size(24.dp), Color(0xFF424242))
                                }

                                Text(
                                    text = stringResource(R.string.minutes_format, selectedMinutes),
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF212121)
                                )

                                IconButton(
                                    onClick = {
                                        if (selectedMinutes < 60) {
                                            selectedMinutes++
                                            totalSeconds = selectedMinutes * 60L
                                            remainingSeconds = totalSeconds
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .shadow(2.dp, CircleShape)
                                        .background(Color.White, CircleShape)
                                ) {
                                    Icon(Icons.Default.Add, "Increase", Modifier.size(24.dp), Color(0xFF424242))
                                }
                            }

                            // Presets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                listOf(1, 5, 15, 30, 60).forEach { minutes ->
                                    Button(
                                        onClick = {
                                            selectedMinutes = minutes
                                            totalSeconds = minutes * 60L
                                            remainingSeconds = totalSeconds
                                        },
                                        modifier = Modifier.size(44.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (selectedMinutes == minutes) Color(0xFFE53935) else Color.White
                                        ),
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(0.dp),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                                    ) {
                                        Text(
                                            text = "$minutes",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedMinutes == minutes) Color.White else Color(0xFF424242)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Start/Pause Button
                    Button(
                        onClick = { if (remainingSeconds > 0) isRunning = !isRunning },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(58.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) Color(0xFFFFA726) else Color(0xFF43A047),
                            disabledContainerColor = Color(0xFFBDBDBD)
                        ),
                        shape = RoundedCornerShape(32.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        enabled = remainingSeconds > 0
                    ) {
                        Icon(
                            imageVector = if (isRunning) AppIcons.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isRunning) stringResource(R.string.pause_button) else stringResource(R.string.start_button),
                            modifier = Modifier.size(32.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRunning) stringResource(R.string.pause_button) else stringResource(R.string.start_button),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Small Reset Button (Only if running or modified)
                    if (isRunning || remainingSeconds != totalSeconds) {
                        TextButton(
                            onClick = {
                                stopAlarm() // Stop alarm if playing
                                stopCelebration()
                                isRunning = false
                                remainingSeconds = totalSeconds
                                showConfetti = false
                            },
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text(stringResource(R.string.reset_button), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF757575))
                        }
                    } else {
                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }
        }
        }

        // Confetti
        if (showConfetti) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                confettiParticles.forEach { particle ->
                    drawCircle(color = particle.color, radius = particle.size, center = Offset(particle.x, particle.y))
                }
            }
        }
    }
}

@Composable
private fun HappyBunnyCarrotCanvas(modifier: Modifier = Modifier) {
    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNanos = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            timeSec += dt
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.56f
        val r = size.minDimension * 0.5f

        // Sunny pastel meadow circle backdrop
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFB3E5FC), Color(0xFFE1F5FE), Color(0xFFA5D6A7))
            )
        )
        drawOval(
            color = Color(0xFF66BB6A),
            topLeft = Offset(-w * 0.1f, h * 0.68f),
            size = Size(w * 1.2f, h * 0.45f)
        )

        val earWiggle = sin(timeSec * 5.2f) * 8f
        val chewScale = 1f + sin(timeSec * 12f) * 0.045f
        val headBob = sin(timeSec * 6f) * (r * 0.025f)

        // Bunny Body
        drawOval(
            color = Color(0xFFFFFBF5),
            topLeft = Offset(cx - r * 0.36f, cy + r * 0.06f),
            size = Size(r * 0.72f, r * 0.62f)
        )

        // Floppy Ears
        rotate(degrees = -12f + earWiggle, pivot = Offset(cx - r * 0.18f, cy - r * 0.25f + headBob)) {
            drawOval(Color(0xFFFFFBF5), Offset(cx - r * 0.28f, cy - r * 0.74f + headBob), Size(r * 0.20f, r * 0.52f))
            drawOval(Color(0xFFF8BBD0), Offset(cx - r * 0.24f, cy - r * 0.67f + headBob), Size(r * 0.12f, r * 0.38f))
        }
        rotate(degrees = 12f - earWiggle, pivot = Offset(cx + r * 0.18f, cy - r * 0.25f + headBob)) {
            drawOval(Color(0xFFFFFBF5), Offset(cx + r * 0.08f, cy - r * 0.74f + headBob), Size(r * 0.20f, r * 0.52f))
            drawOval(Color(0xFFF8BBD0), Offset(cx + r * 0.12f, cy - r * 0.67f + headBob), Size(r * 0.12f, r * 0.38f))
        }

        // Bunny Head
        val headY = cy - r * 0.10f + headBob
        drawOval(
            color = Color(0xFFFFFBF5),
            topLeft = Offset(cx - r * 0.36f * chewScale, headY - r * 0.30f),
            size = Size(r * 0.72f * chewScale, r * 0.58f)
        )

        // Rosy cheeks
        drawCircle(Color(0xFFFFAB91).copy(alpha = 0.65f), radius = r * 0.085f, center = Offset(cx - r * 0.22f, headY + r * 0.06f))
        drawCircle(Color(0xFFFFAB91).copy(alpha = 0.65f), radius = r * 0.085f, center = Offset(cx + r * 0.22f, headY + r * 0.06f))

        // Happy curved smiling eyes
        val eyeY = headY - r * 0.07f
        drawArc(
            color = Color(0xFF3E2723),
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.22f, eyeY - r * 0.05f),
            size = Size(r * 0.14f, r * 0.10f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFF3E2723),
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx + r * 0.08f, eyeY - r * 0.05f),
            size = Size(r * 0.14f, r * 0.10f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )

        // Cute pink nose & chewing mouth
        drawCircle(Color(0xFFF06292), radius = r * 0.045f, center = Offset(cx, headY + r * 0.03f))
        drawCircle(
            color = Color(0xFFE91E63),
            radius = r * (0.03f + 0.02f * kotlin.math.abs(sin(timeSec * 12f))),
            center = Offset(cx, headY + r * 0.12f)
        )

        // Bright Orange Carrot held by bunny paws (gently nibbling)
        val nibbleShift = sin(timeSec * 12f) * r * 0.025f
        val carrotX = cx + r * 0.02f + nibbleShift
        val carrotY = headY + r * 0.20f
        rotate(degrees = -18f + sin(timeSec * 6f) * 4f, pivot = Offset(carrotX, carrotY)) {
            val carrotPath = Path().apply {
                moveTo(carrotX - r * 0.08f, carrotY - r * 0.06f)
                lineTo(carrotX + r * 0.28f, carrotY - r * 0.12f)
                lineTo(carrotX + r * 0.26f, carrotY + r * 0.12f)
                lineTo(carrotX - r * 0.08f, carrotY + r * 0.06f)
                close()
            }
            drawPath(carrotPath, color = Color(0xFFFF7043))
            // Leafy carrot green top
            drawOval(Color(0xFF43A047), Offset(carrotX + r * 0.24f, carrotY - r * 0.14f), Size(r * 0.16f, r * 0.09f))
            drawOval(Color(0xFF2E7D32), Offset(carrotX + r * 0.25f, carrotY - r * 0.04f), Size(r * 0.18f, r * 0.09f))
            drawOval(Color(0xFF66BB6A), Offset(carrotX + r * 0.24f, carrotY + r * 0.04f), Size(r * 0.15f, r * 0.08f))
        }

        // Little bunny paws holding the carrot
        drawCircle(Color(0xFFFFFBF5), radius = r * 0.085f, center = Offset(cx - r * 0.12f, headY + r * 0.24f))
        drawCircle(Color(0xFFFFFBF5), radius = r * 0.085f, center = Offset(cx + r * 0.12f, headY + r * 0.24f))

        // Flying joyful sparkles & crumbs
        for (i in 0 until 5) {
            val phase = (timeSec * 1.1f + i * 0.2f) % 1f
            val sx = cx + cos(i * 1.3f) * r * (0.28f + phase * 0.35f)
            val sy = headY - phase * r * 0.45f
            val alpha = 1f - phase
            drawCircle(
                color = if (i % 2 == 0) Color(0xFFFFD54F).copy(alpha = alpha) else Color(0xFFF48FB1).copy(alpha = alpha),
                radius = r * (0.032f + (1f - phase) * 0.015f),
                center = Offset(sx, sy)
            )
        }
    }
}


