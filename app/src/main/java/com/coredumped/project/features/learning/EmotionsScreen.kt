package com.coredumped.project.features.learning

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import com.coredumped.project.navigation.safePopBackStack
import com.coredumped.project.navigation.safeNavigate

enum class EmotionType(
    @StringRes val labelRes: Int,
    val faceBg: Color,
    val accentColor: Color,
    val suggestBreathing: Boolean = false
) {
    HAPPY(R.string.emotion_happy, Color(0xFFFFF59D), Color(0xFFF57F17)),
    SAD(R.string.emotion_sad, Color(0xFFBBDEFB), Color(0xFF1565C0), suggestBreathing = true),
    ANGRY(R.string.emotion_angry, Color(0xFFFFCDD2), Color(0xFFC62828), suggestBreathing = true),
    SCARED(R.string.emotion_scared, Color(0xFFE1BEE7), Color(0xFF6A1B9A), suggestBreathing = true),
    TIRED(R.string.emotion_tired, Color(0xFFC8E6C9), Color(0xFF2E7D32)),
    CALM(R.string.emotion_calm, Color(0xFFB2DFDB), Color(0xFF00695C))
}

@Composable
fun EmotionsScreen(navController: NavController) {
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
            navController.safePopBackStack()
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
                    EmotionTabButton(
                        label = stringResource(R.string.emotions_learn_tab),
                        selected = !isQuizMode,
                        activeColor = Color(0xFFE91E63),
                        onClick = {
                            SoundEffects.playTap(context)
                            isQuizMode = false
                        }
                    )
                    EmotionTabButton(
                        label = stringResource(R.string.emotions_quiz_tab),
                        selected = isQuizMode,
                        activeColor = Color(0xFF7B1FA2),
                        onClick = {
                            SoundEffects.playTap(context)
                            isQuizMode = true
                        }
                    )
                }
            }
        }
    ) {
        // TODO(post-freeze): switching to the Learn tab and back restarts the game and drops score/progress,
        //  because the game state is `remember`ed inside this child composable, which leaves composition on
        //  tab switch. Fix: hoist the game state above the tab switch (or use rememberSaveable/a ViewModel).
        //  Deferred by decision during the v1.2 feature freeze. Same issue in IndianMoneyScreen and TrafficSafetyScreen.
        if (!isQuizMode) {
            EmotionsLearnContent(
                modifier = Modifier.fillMaxSize(),
                onOpenBreathing = { navController.safeNavigate("calm_breathing") }
            )
        } else {
            EmotionsQuizContent(
                modifier = Modifier.fillMaxSize(),
                onExit = { navController.safePopBackStack() }
            )
        }
    }
}

@Composable
private fun EmotionTabButton(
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
private fun EmotionsLearnContent(
    modifier: Modifier = Modifier,
    onOpenBreathing: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lastSelectedEmotion by remember { mutableStateOf<EmotionType?>(null) }
    val emotions = remember { EmotionType.entries }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val rows = remember { emotions.chunked(3) }
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                rowItems.forEach { emotion ->
                    val scale = remember(emotion) { Animatable(1f) }
                    val isSelected = lastSelectedEmotion == emotion
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .scale(scale.value)
                            .clickable {
                                lastSelectedEmotion = emotion
                                SpeechHelper.speakRes(context, emotion.labelRes)
                                scope.launch {
                                    scale.snapTo(1.06f)
                                    scale.animateTo(
                                        1f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            },
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = emotion.faceBg),
                        border = if (isSelected) BorderStroke(4.dp, emotion.accentColor) else null,
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            EmotionFaceCanvas(
                                emotion = emotion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(4.dp)
                            )
                            Text(
                                text = stringResource(emotion.labelRes),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = emotion.accentColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = lastSelectedEmotion?.suggestBreathing == true) {
            Button(
                onClick = {
                    SoundEffects.playTap(context)
                    onOpenBreathing()
                },
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = stringResource(R.string.emotions_calm_helper),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EmotionsQuizContent(
    modifier: Modifier = Modifier,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var targets by remember { mutableStateOf(EmotionType.entries.shuffled(Random.Default)) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var hadMistake by remember { mutableStateOf(false) }
    var isSolved by remember { mutableStateOf(false) }
    var showCelebration by remember { mutableStateOf(false) }

    val targetEmotion = targets[roundIndex]
    val options = remember(roundIndex, targets) {
        val distractors = EmotionType.entries.filter { it != targetEmotion }.shuffled(Random.Default).take(2)
        (listOf(targetEmotion) + distractors).shuffled(Random.Default)
    }

    fun restart() {
        targets = EmotionType.entries.shuffled(Random.Default)
        roundIndex = 0
        score = 0
        hadMistake = false
        isSolved = false
        showCelebration = false
    }

    LaunchedEffect(roundIndex, targets) {
        SpeechHelper.speakRes(context, R.string.emotions_quiz_prompt)
    }

    if (showCelebration) {
        QuizCelebrationDialog(
            score = score,
            totalQuestions = EmotionType.entries.size,
            onPlayAgain = { restart() },
            onDone = onExit
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.question_progress_format, roundIndex + 1, EmotionType.entries.size),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF455A64)
            )
            Text(
                text = stringResource(R.string.score_format, score),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFF57F17)
            )
        }

        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = targetEmotion.faceBg),
            elevation = CardDefaults.cardElevation(6.dp),
            modifier = Modifier
                .size(140.dp)
                .clickable { SpeechHelper.speakRes(context, R.string.emotions_quiz_prompt) }
        ) {
            EmotionFaceCanvas(
                emotion = targetEmotion,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            )
        }

        Text(
            text = stringResource(R.string.emotions_quiz_prompt),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF263238)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            options.forEach { option ->
                Button(
                    onClick = {
                        if (isSolved) return@Button
                        if (option == targetEmotion) {
                            isSolved = true
                            if (!hadMistake) score++
                            SoundEffects.playSuccess(context)
                            SpeechHelper.speakRes(context, targetEmotion.labelRes)
                            scope.launch {
                                delay(1000)
                                if (roundIndex < EmotionType.entries.lastIndex) {
                                    roundIndex++
                                    hadMistake = false
                                    isSolved = false
                                } else {
                                    showCelebration = true
                                }
                            }
                        } else {
                            hadMistake = true
                            SoundEffects.playGentleTryAgain(context)
                            SpeechHelper.speakRes(context, R.string.try_again_gentle)
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSolved && option == targetEmotion) Color(0xFF2E7D32) else option.accentColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = stringResource(option.labelRes),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun EmotionFaceCanvas(
    emotion: EmotionType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.44f
        val cx = size.width / 2f
        val cy = size.height / 2f

        // Base head
        drawCircle(color = Color(0xFFFFE082), radius = radius, center = Offset(cx, cy))
        drawCircle(
            color = Color(0xFFFFB300),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 5f)
        )

        val eyeY = cy - radius * 0.18f
        val eyeOffset = radius * 0.34f
        val eyeColor = Color(0xFF263238)

        when (emotion) {
            EmotionType.TIRED -> {
                // Closed sleepy curved eyes
                drawArc(
                    color = eyeColor,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - eyeOffset - radius * 0.14f, eyeY - radius * 0.06f),
                    size = Size(radius * 0.28f, radius * 0.16f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = eyeColor,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx + eyeOffset - radius * 0.14f, eyeY - radius * 0.06f),
                    size = Size(radius * 0.28f, radius * 0.16f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }
            EmotionType.CALM -> {
                // Gentle peaceful closed happy arcs
                drawArc(
                    color = eyeColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - eyeOffset - radius * 0.14f, eyeY - radius * 0.04f),
                    size = Size(radius * 0.28f, radius * 0.16f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = eyeColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx + eyeOffset - radius * 0.14f, eyeY - radius * 0.04f),
                    size = Size(radius * 0.28f, radius * 0.16f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }
            else -> {
                val eyeRadius = if (emotion == EmotionType.SCARED) radius * 0.13f else radius * 0.095f
                drawCircle(color = eyeColor, radius = eyeRadius, center = Offset(cx - eyeOffset, eyeY))
                drawCircle(color = eyeColor, radius = eyeRadius, center = Offset(cx + eyeOffset, eyeY))
                drawCircle(color = Color.White, radius = eyeRadius * 0.35f, center = Offset(cx - eyeOffset - eyeRadius * 0.25f, eyeY - eyeRadius * 0.25f))
                drawCircle(color = Color.White, radius = eyeRadius * 0.35f, center = Offset(cx + eyeOffset - eyeRadius * 0.25f, eyeY - eyeRadius * 0.25f))
            }
        }

        // Eyebrows & Special details
        when (emotion) {
            EmotionType.HAPPY -> {
                // Rosy cheeks
                drawCircle(color = Color(0xFFFF8A80).copy(alpha = 0.6f), radius = radius * 0.14f, center = Offset(cx - radius * 0.52f, cy + radius * 0.1f))
                drawCircle(color = Color(0xFFFF8A80).copy(alpha = 0.6f), radius = radius * 0.14f, center = Offset(cx + radius * 0.52f, cy + radius * 0.1f))
            }
            EmotionType.SAD -> {
                // Blue teardrop
                drawCircle(color = Color(0xFF42A5F5), radius = radius * 0.08f, center = Offset(cx - eyeOffset * 1.15f, eyeY + radius * 0.28f))
            }
            EmotionType.ANGRY -> {
                // Furrowed V brows
                drawLine(color = eyeColor, start = Offset(cx - eyeOffset - radius * 0.16f, eyeY - radius * 0.24f), end = Offset(cx - eyeOffset + radius * 0.16f, eyeY - radius * 0.10f), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(color = eyeColor, start = Offset(cx + eyeOffset + radius * 0.16f, eyeY - radius * 0.24f), end = Offset(cx + eyeOffset - radius * 0.16f, eyeY - radius * 0.10f), strokeWidth = 7f, cap = StrokeCap.Round)
            }
            EmotionType.SCARED -> {
                // Raised worried brows
                drawArc(color = eyeColor, startAngle = 200f, sweepAngle = 140f, useCenter = false, topLeft = Offset(cx - eyeOffset - radius * 0.16f, eyeY - radius * 0.32f), size = Size(radius * 0.32f, radius * 0.14f), style = Stroke(width = 5f, cap = StrokeCap.Round))
                drawArc(color = eyeColor, startAngle = 200f, sweepAngle = 140f, useCenter = false, topLeft = Offset(cx + eyeOffset - radius * 0.16f, eyeY - radius * 0.32f), size = Size(radius * 0.32f, radius * 0.14f), style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
            EmotionType.TIRED, EmotionType.CALM -> Unit
        }

        // Mouth
        val mouthW = radius * 0.65f
        val mouthH = radius * 0.36f
        val mouthTop = cy + radius * 0.16f
        when (emotion) {
            EmotionType.HAPPY -> {
                val smile = Path().apply {
                    moveTo(cx - mouthW * 0.55f, mouthTop)
                    quadraticTo(cx, mouthTop + mouthH * 1.25f, cx + mouthW * 0.55f, mouthTop)
                }
                drawPath(smile, color = eyeColor, style = Stroke(width = 7f, cap = StrokeCap.Round))
            }
            EmotionType.SAD -> {
                val frown = Path().apply {
                    moveTo(cx - mouthW * 0.45f, mouthTop + mouthH * 0.5f)
                    quadraticTo(cx, mouthTop - mouthH * 0.35f, cx + mouthW * 0.45f, mouthTop + mouthH * 0.5f)
                }
                drawPath(frown, color = eyeColor, style = Stroke(width = 7f, cap = StrokeCap.Round))
            }
            EmotionType.ANGRY -> {
                val tight = Path().apply {
                    moveTo(cx - mouthW * 0.45f, mouthTop + mouthH * 0.42f)
                    quadraticTo(cx, mouthTop - mouthH * 0.25f, cx + mouthW * 0.45f, mouthTop + mouthH * 0.42f)
                }
                drawPath(tight, color = Color(0xFFB71C1C), style = Stroke(width = 8f, cap = StrokeCap.Round))
            }
            EmotionType.SCARED -> {
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(cx - radius * 0.14f, mouthTop),
                    size = Size(radius * 0.28f, radius * 0.36f)
                )
            }
            EmotionType.TIRED -> {
                drawOval(
                    color = Color(0xFFD84315),
                    topLeft = Offset(cx - radius * 0.10f, mouthTop + radius * 0.04f),
                    size = Size(radius * 0.20f, radius * 0.24f)
                )
            }
            EmotionType.CALM -> {
                val calmSmile = Path().apply {
                    moveTo(cx - mouthW * 0.38f, mouthTop + radius * 0.05f)
                    quadraticTo(cx, mouthTop + mouthH * 0.65f, cx + mouthW * 0.38f, mouthTop + radius * 0.05f)
                }
                drawPath(calmSmile, color = eyeColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
            }
        }
    }
}
