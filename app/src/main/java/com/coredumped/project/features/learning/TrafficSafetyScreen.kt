package com.coredumped.project.features.learning

import androidx.annotation.StringRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.QuizCelebrationDialog
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.utils.ProgressModules
import com.coredumped.project.common.utils.ProgressTracker
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val TRAFFIC_ROUNDS = 8

enum class TrafficLightColor(
    @StringRes val titleRes: Int,
    @StringRes val speakRes: Int,
    val activeColor: Color,
    val safeToCross: Boolean
) {
    RED(R.string.traffic_red_title, R.string.traffic_red_speak, Color(0xFFE53935), safeToCross = false),
    YELLOW(R.string.traffic_yellow_title, R.string.traffic_yellow_speak, Color(0xFFFFB300), safeToCross = false),
    GREEN(R.string.traffic_green_title, R.string.traffic_green_speak, Color(0xFF43A047), safeToCross = true)
}

@Composable
fun TrafficSafetyScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isQuizMode by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                SpeechHelper.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            SpeechHelper.stop()
        }
    }

    TwinkleActivityScaffold(
        onBack = {
            SpeechHelper.stop()
            navController.popBackStack()
        },
        centerContent = {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TrafficTabPill(
                        label = stringResource(R.string.emotions_learn_tab),
                        selected = !isQuizMode,
                        activeColor = Color(0xFF1E88E5),
                        onClick = {
                            SoundEffects.playTap(context)
                            isQuizMode = false
                        }
                    )
                    TrafficTabPill(
                        label = stringResource(R.string.emotions_quiz_tab),
                        selected = isQuizMode,
                        activeColor = Color(0xFF43A047),
                        onClick = {
                            SoundEffects.playTap(context)
                            isQuizMode = true
                        }
                    )
                }
            }
        }
    ) {
        if (!isQuizMode) {
            TrafficLearnMode(modifier = Modifier.fillMaxSize())
        } else {
            TrafficQuizMode(
                modifier = Modifier.fillMaxSize(),
                onExit = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun TrafficTabPill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) activeColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else Color(0xFF455A64)
        )
    }
}

@Composable
private fun TrafficLearnMode(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var activeLight by remember { mutableStateOf(TrafficLightColor.RED) }

    fun selectLight(light: TrafficLightColor) {
        activeLight = light
        SoundEffects.playTap(context)
        SpeechHelper.speakRes(context, light.speakRes)
    }

    LaunchedEffect(Unit) {
        SpeechHelper.speakRes(context, activeLight.speakRes)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Interactive Traffic Light Post
        TrafficSignalPost(
            activeLight = activeLight,
            onSelectLight = { selectLight(it) },
            modifier = Modifier
                .weight(0.24f)
                .fillMaxHeight()
        )

        // Center: Live Road & Zebra Crossing Animation
        Column(
            modifier = Modifier
                .weight(0.46f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                RoadCrossingAnimation(
                    lightColor = activeLight,
                    pedestrianCrossing = activeLight == TrafficLightColor.GREEN,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = activeLight.activeColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(activeLight.speakRes),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Right: 3 Large Tactile Signal Cards
        Column(
            modifier = Modifier
                .weight(0.30f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TrafficLightColor.entries.forEach { light ->
                val selected = light == activeLight
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clickable { selectLight(light) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) light.activeColor else Color.White
                    ),
                    border = BorderStroke(3.dp, light.activeColor),
                    elevation = CardDefaults.cardElevation(if (selected) 8.dp else 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color.White else light.activeColor
                                )
                        )
                        Text(
                            text = stringResource(light.titleRes),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) Color.White else light.activeColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrafficQuizMode(
    modifier: Modifier = Modifier,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rounds = remember {
        mutableStateOf(
            listOf(
                TrafficLightColor.RED,
                TrafficLightColor.GREEN,
                TrafficLightColor.YELLOW,
                TrafficLightColor.GREEN,
                TrafficLightColor.RED,
                TrafficLightColor.GREEN,
                TrafficLightColor.YELLOW,
                TrafficLightColor.RED
            ).shuffled(Random.Default)
        )
    }
    var roundIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var hadMistake by remember { mutableStateOf(false) }
    var isSolved by remember { mutableStateOf(false) }
    var messageRes by remember { mutableIntStateOf(R.string.traffic_cross_prompt) }
    var showCelebration by remember { mutableStateOf(false) }

    val currentLight = rounds.value[roundIndex]

    fun restartQuiz() {
        rounds.value = rounds.value.shuffled(Random.Default)
        roundIndex = 0
        score = 0
        hadMistake = false
        isSolved = false
        messageRes = R.string.traffic_cross_prompt
        showCelebration = false
    }

    LaunchedEffect(roundIndex, rounds.value) {
        SpeechHelper.speakRes(context, R.string.traffic_cross_prompt)
    }

    if (showCelebration) {
        QuizCelebrationDialog(
            score = score,
            totalQuestions = TRAFFIC_ROUNDS,
            onPlayAgain = { restartQuiz() },
            onDone = onExit
        )
    }

    fun submitAnswer(choseCross: Boolean) {
        if (isSolved) return
        if (choseCross == currentLight.safeToCross) {
            isSolved = true
            if (!hadMistake) score++
            messageRes = currentLight.speakRes
            SoundEffects.playSuccess(context)
            SpeechHelper.speakRes(context, currentLight.speakRes)
            scope.launch {
                delay(1450)
                if (roundIndex < TRAFFIC_ROUNDS - 1) {
                    roundIndex++
                    hadMistake = false
                    isSolved = false
                    messageRes = R.string.traffic_cross_prompt
                } else {
                    ProgressTracker.recordSession(
                        context,
                        ProgressModules.TRAFFIC_SAFETY,
                        score,
                        TRAFFIC_ROUNDS
                    )
                    showCelebration = true
                }
            }
        } else {
            hadMistake = true
            messageRes = R.string.traffic_wait_gentle
            SoundEffects.playGentleTryAgain(context)
            SpeechHelper.speakRes(context, R.string.traffic_wait_gentle)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrafficSignalPost(
            activeLight = currentLight,
            onSelectLight = null,
            modifier = Modifier
                .weight(0.24f)
                .fillMaxHeight()
        )

        Column(
            modifier = Modifier
                .weight(0.76f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.question_progress_format, roundIndex + 1, TRAFFIC_ROUNDS),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF37474F)
                )
                Text(
                    text = stringResource(R.string.score_format, score),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF57F17)
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                RoadCrossingAnimation(
                    lightColor = currentLight,
                    pedestrianCrossing = isSolved && currentLight.safeToCross,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = stringResource(messageRes),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSolved) Color(0xFF2E7D32) else Color(0xFF1A237E),
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = { submitAnswer(choseCross = false) },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = stringResource(R.string.traffic_stop_btn),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Button(
                    onClick = { submitAnswer(choseCross = true) },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = stringResource(R.string.traffic_cross_btn),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun TrafficSignalPost(
    activeLight: TrafficLightColor,
    onSelectLight: ((TrafficLightColor) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF263238))
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TrafficLightColor.entries.forEach { light ->
            val isLit = light == activeLight
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp)
                    .fillMaxWidth()
                    .let { base ->
                        if (onSelectLight != null) base.clickable { onSelectLight(light) } else base
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension * 0.44f
                    if (isLit) {
                        drawCircle(
                            color = light.activeColor.copy(alpha = 0.35f),
                            radius = radius * 1.24f
                        )
                        drawCircle(
                            color = light.activeColor,
                            radius = radius
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f),
                            radius = radius * 0.25f,
                            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f)
                        )
                    } else {
                        drawCircle(
                            color = light.activeColor.copy(alpha = 0.22f),
                            radius = radius
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadCrossingAnimation(
    lightColor: TrafficLightColor,
    pedestrianCrossing: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "traffic_cars")
    val carPhase by infiniteTransition.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "car_phase"
    )

    val carStoppedProgress by animateFloatAsState(
        targetValue = if (lightColor == TrafficLightColor.GREEN) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "car_stop"
    )
    val childWalkProgress by animateFloatAsState(
        targetValue = if (pedestrianCrossing) 1f else 0f,
        animationSpec = tween(durationMillis = 1200),
        label = "child_walk"
    )

    var cachedMovingX by remember { mutableFloatStateOf(0.2f) }
    if (carStoppedProgress < 0.2f) {
        cachedMovingX = carPhase
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Sky & Grass
        drawRect(color = Color(0xFFB3E5FC), size = Size(w, h * 0.28f))
        drawRect(color = Color(0xFF81C784), topLeft = Offset(0f, h * 0.24f), size = Size(w, h * 0.14f))
        drawRect(color = Color(0xFF81C784), topLeft = Offset(0f, h * 0.78f), size = Size(w, h * 0.22f))

        // Asphalt road
        val roadTop = h * 0.36f
        val roadHeight = h * 0.44f
        drawRect(
            color = Color(0xFF455A64),
            topLeft = Offset(0f, roadTop),
            size = Size(w, roadHeight)
        )

        // Dashed center divider
        var dashX = 16f
        while (dashX < w) {
            if (dashX < w * 0.52f || dashX > w * 0.74f) {
                drawRect(
                    color = Color.White.copy(alpha = 0.75f),
                    topLeft = Offset(dashX, roadTop + roadHeight * 0.48f),
                    size = Size(32f, 5f)
                )
            }
            dashX += 56f
        }

        // White Zebra Crossing stripes
        val zebraX = w * 0.56f
        val zebraWidth = w * 0.14f
        val stripeHeight = roadHeight / 9f
        for (i in 0 until 5) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(zebraX, roadTop + stripeHeight * (i * 1.8f + 0.4f)),
                size = Size(zebraWidth, stripeHeight),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Car x positions (stopped left of zebra crossing when GREEN; staggered cars moving when RED/YELLOW)
        val carW = w * 0.17f
        val carH = roadHeight * 0.34f
        val carY = roadTop + roadHeight * 0.56f
        val carPositions = if (lightColor == TrafficLightColor.GREEN) {
            listOf(w * 0.28f to Color(0xFFEF5350), w * 0.05f to Color(0xFFFFB300))
        } else {
            val secondX = ((cachedMovingX + 0.72f).let { if (it > 1.25f) it - 1.50f else it }) * w
            listOf(w * cachedMovingX to Color(0xFFEF5350), secondX to Color(0xFFFFB300))
        }

        carPositions.forEach { (carX, bodyColor) ->
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(carX, carY),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = bodyColor.copy(alpha = 0.85f),
                topLeft = Offset(carX + carW * 0.18f, carY - carH * 0.45f),
                size = Size(carW * 0.62f, carH * 0.55f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawCircle(color = Color(0xFF263238), radius = carH * 0.28f, center = Offset(carX + carW * 0.24f, carY + carH))
            drawCircle(color = Color(0xFF263238), radius = carH * 0.28f, center = Offset(carX + carW * 0.76f, carY + carH))
        }

        // Child character waiting on top sidewalk or walking safely across zebra crossing!
        val childX = zebraX + zebraWidth * 0.5f
        val childY = (h * 0.24f) + (h * 0.62f) * childWalkProgress
        val headRadius = (w.coerceAtMost(h)) * 0.055f

        drawCircle(color = Color(0xFFFFCC80), radius = headRadius, center = Offset(childX, childY))
        drawRoundRect(
            color = Color(0xFF1E88E5),
            topLeft = Offset(childX - headRadius * 0.75f, childY + headRadius),
            size = Size(headRadius * 1.5f, headRadius * 1.7f),
            cornerRadius = CornerRadius(8f, 8f)
        )
    }
}
