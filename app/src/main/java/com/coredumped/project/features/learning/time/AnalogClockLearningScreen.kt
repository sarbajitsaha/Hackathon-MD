package com.coredumped.project.features.learning.time

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppBackButton
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.features.learning.time.data.TimePeriod
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.coredumped.project.navigation.safePopBackStack

data class TeachingMoment(
    val hour: Int,
    val minute: Int,
    val period: TimePeriod,
    val voiceKey: String
) {
    fun toMinuteOfDay(): Int = hour * 60 + minute
    fun formatTime(): String {
        if (hour == 24) return "12:00 AM"
        val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
        val amPm = if (hour < 12) "AM" else "PM"
        return if (minute == 0) {
            "$displayHour:00 $amPm"
        } else {
            "$displayHour:%02d $amPm".format(minute)
        }
    }

    fun formatSpokenNumber(): String {
        val displayHour = if (hour == 0 || hour == 24) 12 else if (hour > 12) hour - 12 else hour
        return if (minute == 0) "$displayHour" else "$displayHour:%02d".format(minute)
    }
}

private val teachingMoments = listOf(
    TeachingMoment(7, 0, TimePeriod.Morning, "clock_moment_0"),
    TeachingMoment(9, 0, TimePeriod.Morning, "clock_moment_1"),
    TeachingMoment(12, 0, TimePeriod.Afternoon, "clock_moment_2"),
    TeachingMoment(12, 30, TimePeriod.Afternoon, "clock_moment_3"),
    TeachingMoment(15, 0, TimePeriod.Afternoon, "clock_moment_4"),
    TeachingMoment(18, 0, TimePeriod.Evening, "clock_moment_5"),
    TeachingMoment(20, 0, TimePeriod.Night, "clock_moment_6"),
    TeachingMoment(22, 0, TimePeriod.Night, "clock_moment_7"),
    TeachingMoment(24, 0, TimePeriod.Night, "clock_moment_8")
)

fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val clamped = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * clamped,
        green = start.green + (end.green - start.green) * clamped,
        blue = start.blue + (end.blue - start.blue) * clamped,
        alpha = start.alpha + (end.alpha - start.alpha) * clamped
    )
}

fun lerpGradient(start: List<Color>, end: List<Color>, fraction: Float): List<Color> {
    return start.zip(end) { s, e -> lerpColor(s, e, fraction) }
}

@Composable
fun AnalogClockLearningScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentMinuteOfDay by remember { mutableFloatStateOf(7 * 60f) }
    var isAnimating by remember { mutableStateOf(true) }
    var isPaused by remember { mutableStateOf(false) }
    var currentTeachingIndex by remember { mutableIntStateOf(0) }

    val currentHourFloat = currentMinuteOfDay / 60f

    val minuteRotation by animateFloatAsState(
        targetValue = (currentMinuteOfDay % 60f * 6f),
        animationSpec = tween(durationMillis = 0),
        label = "minute_rotation"
    )
    val hourRotation by animateFloatAsState(
        targetValue = (currentMinuteOfDay * 0.5f) % 360f,
        animationSpec = tween(durationMillis = 0),
        label = "hour_rotation"
    )

    val nightColors = remember { listOf(Color(0xFF1A237E), Color(0xFF303F9F), Color(0xFF512DA8)) }
    val dawnColors = remember { listOf(Color(0xFFFF6F61), Color(0xFFFFB74D), Color(0xFF81D4FA)) }
    val dayColors = remember { listOf(Color(0xFF4FC3F7), Color(0xFF81D4FA), Color(0xFFB3E5FC)) }
    val duskColors = remember { listOf(Color(0xFFFF6F61), Color(0xFFBA68C8), Color(0xFF5E35B1)) }

    val cycleHour = currentHourFloat % 24f
    val backgroundGradient = remember(cycleHour) {
        when {
            cycleHour < 5f -> nightColors
            cycleHour < 6f -> lerpGradient(nightColors, dawnColors, cycleHour - 5f)
            cycleHour < 7f -> lerpGradient(dawnColors, dayColors, cycleHour - 6f)
            cycleHour < 17f -> dayColors
            cycleHour < 18.5f -> lerpGradient(dayColors, duskColors, (cycleHour - 17f) / 1.5f)
            cycleHour < 20f -> lerpGradient(duskColors, nightColors, (cycleHour - 18.5f) / 1.5f)
            else -> nightColors
        }
    }

    val sunMoonAngle = when {
        cycleHour in 6f..18f -> ((cycleHour - 6f) / 12f) * 180f
        else -> {
            val hoursSinceSunset = if (cycleHour >= 18f) (cycleHour - 18f) else (cycleHour + 6f)
            (hoursSinceSunset / 12f) * 180f
        }
    }
    val isSunVisible = cycleHour in 6f..18f

    fun speakMoment(moment: TeachingMoment) {
        val periodText = context.getString(moment.period.labelRes)
        val spoken = context.getString(R.string.clock_speak_format, moment.formatSpokenNumber(), periodText)
        SpeechHelper.speak(context, spoken, voiceKey = moment.voiceKey)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    isAnimating = false
                    SpeechHelper.stop()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!isPaused) {
                        isAnimating = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            SpeechHelper.stop()
        }
    }

    LaunchedEffect(isAnimating, currentTeachingIndex) {
        if (isAnimating) {
            while (isActive) {
                val moment = teachingMoments[currentTeachingIndex]
                val targetTime = moment.toMinuteOfDay().toFloat()

                if (currentMinuteOfDay >= targetTime - 0.5f && currentMinuteOfDay <= targetTime + 0.5f) {
                    currentMinuteOfDay = targetTime
                    isAnimating = false
                    isPaused = true
                    speakMoment(moment)
                } else {
                    currentMinuteOfDay += 0.5f
                    if (currentMinuteOfDay >= 1440f) {
                        if (targetTime == 1440f) {
                            currentMinuteOfDay = 1440f
                            isAnimating = false
                            isPaused = true
                            speakMoment(moment)
                        } else {
                            currentMinuteOfDay = 0f
                        }
                    }
                }
                delay(16)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(backgroundGradient))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val centerX = canvasWidth / 2f
            val arcRadius = (canvasWidth * 0.45f).coerceAtMost(canvasHeight * 0.5f)
            val horizonY = canvasHeight * 0.65f
            val angleRad = ((180f - sunMoonAngle) * (PI / 180f)).toFloat()
            val celestialX = centerX + arcRadius * cos(angleRad)
            val celestialY = horizonY - (arcRadius * sin(angleRad) * 0.8f)

            if (isSunVisible) {
                drawCircle(
                    color = Color(0xFFFFEB3B).copy(alpha = 0.3f),
                    radius = 80f,
                    center = Offset(celestialX, celestialY)
                )
                drawCircle(
                    color = Color(0xFFFFEB3B),
                    radius = 50f,
                    center = Offset(celestialX, celestialY)
                )
                val rayRotationOffset = (currentMinuteOfDay % 90f) * 4f
                for (i in 0..7) {
                    val rayAngle = (i * 45f + rayRotationOffset) * (PI / 180f).toFloat()
                    drawLine(
                        color = Color(0xFFFFEB3B),
                        start = Offset(celestialX + 60f * cos(rayAngle), celestialY + 60f * sin(rayAngle)),
                        end = Offset(celestialX + 85f * cos(rayAngle), celestialY + 85f * sin(rayAngle)),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }
            } else {
                drawCircle(
                    color = Color(0xFFF5F5F5).copy(alpha = 0.9f),
                    radius = 50f,
                    center = Offset(celestialX, celestialY)
                )
                drawCircle(
                    color = Color(0xFF1A237E).copy(alpha = 0.3f),
                    radius = 45f,
                    center = Offset(celestialX + 20f, celestialY - 5f)
                )
                val starPositions = listOf(
                    Offset(canvasWidth * 0.15f, canvasHeight * 0.15f),
                    Offset(canvasWidth * 0.85f, canvasHeight * 0.2f),
                    Offset(canvasWidth * 0.25f, canvasHeight * 0.35f),
                    Offset(canvasWidth * 0.75f, canvasHeight * 0.4f),
                    Offset(canvasWidth * 0.1f, canvasHeight * 0.5f),
                    Offset(canvasWidth * 0.9f, canvasHeight * 0.55f)
                )
                for (star in starPositions) {
                    drawCircle(
                        color = Color.White,
                        radius = 4f + (currentMinuteOfDay % 10f) * 0.3f,
                        center = star
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(max = 300.dp)
                        .fillMaxHeight(0.9f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    ClockCanvas(hourRotation, minuteRotation)
                }

                if (isPaused) {
                    val currentMoment = teachingMoments[currentTeachingIndex]
                    Spacer(modifier = Modifier.width(32.dp))
                    ControlsColumn(
                        timeText = currentMoment.formatTime(),
                        periodText = stringResource(currentMoment.period.labelRes),
                        onPlayAudio = { speakMoment(currentMoment) },
                        onNext = {
                            if (currentTeachingIndex < teachingMoments.size - 1) {
                                currentTeachingIndex++
                                isPaused = false
                                isAnimating = true
                            } else {
                                navController.safePopBackStack()
                            }
                        }
                    )
                }
            }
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

@Composable
fun ClockCanvas(hourRotation: Float, minuteRotation: Float) {
    val numberPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 48f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            isAntiAlias = true
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val radius = (size.width.coerceAtMost(size.height) / 2f) * 0.8f

        drawCircle(color = Color.White, radius = radius, center = Offset(centerX, centerY))
        drawCircle(
            color = Color.Black,
            radius = radius,
            center = Offset(centerX, centerY),
            style = Stroke(width = 8f)
        )

        for (i in 1..12) {
            val angle = (i * 30 - 90) * (PI / 180f).toFloat()
            val x = centerX + (radius * 0.75f) * cos(angle)
            val y = centerY + (radius * 0.75f) * sin(angle)
            drawContext.canvas.nativeCanvas.drawText(i.toString(), x, y + 15f, numberPaint)
        }

        for (i in 0..59) {
            val angle = (i * 6 - 90) * (PI / 180f).toFloat()
            val isHourMark = i % 5 == 0
            val startR = if (isHourMark) radius * 0.85f else radius * 0.9f
            val endR = radius * 0.95f
            drawLine(
                color = Color.Black,
                start = Offset(centerX + startR * cos(angle), centerY + startR * sin(angle)),
                end = Offset(centerX + endR * cos(angle), centerY + endR * sin(angle)),
                strokeWidth = if (isHourMark) 6f else 2f
            )
        }

        val hourAngle = (hourRotation - 90) * (PI / 180f).toFloat()
        val hourLen = radius * 0.5f
        drawLine(
            color = Color(0xFF1976D2),
            start = Offset(centerX - cos(hourAngle) * 10f, centerY - sin(hourAngle) * 10f),
            end = Offset(centerX + hourLen * cos(hourAngle), centerY + hourLen * sin(hourAngle)),
            strokeWidth = 16f,
            cap = StrokeCap.Round
        )

        val minuteAngle = (minuteRotation - 90) * (PI / 180f).toFloat()
        val minuteLen = radius * 0.7f
        drawLine(
            color = Color(0xFFD32F2F),
            start = Offset(centerX - cos(minuteAngle) * 10f, centerY - sin(minuteAngle) * 10f),
            end = Offset(centerX + minuteLen * cos(minuteAngle), centerY + minuteLen * sin(minuteAngle)),
            strokeWidth = 12f,
            cap = StrokeCap.Round
        )

        drawCircle(color = Color.Black, radius = 20f, center = Offset(centerX, centerY))
    }
}

@Composable
fun ControlsColumn(
    timeText: String,
    periodText: String,
    onPlayAudio: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = timeText,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = periodText,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFFFE082)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onPlayAudio,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
            modifier = Modifier
                .height(56.dp)
                .width(190.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Icon(
                imageVector = AppIcons.VolumeUp,
                contentDescription = stringResource(R.string.play_audio_button),
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.play_audio_button),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onNext,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
            modifier = Modifier
                .height(56.dp)
                .width(190.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                text = stringResource(R.string.next_button),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
