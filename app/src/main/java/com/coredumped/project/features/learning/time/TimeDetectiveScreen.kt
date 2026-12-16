package com.coredumped.project.features.learning.time

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.QuizCelebrationDialog
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.components.TwinkleQuizProgressPill
import com.coredumped.project.common.components.TwinkleSpeakerButton
import com.coredumped.project.common.components.TwinkleTitlePill
import com.coredumped.project.common.utils.ProgressModules
import com.coredumped.project.common.utils.ProgressTracker
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.features.learning.time.data.TimeLearningData
import com.coredumped.project.features.learning.time.data.TimePeriod
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TimeDetectiveScreen(navController: NavController) {
    val context = LocalContext.current
    var allItems by remember { mutableStateOf(TimeLearningData.items.shuffled()) }
    var index by remember { mutableIntStateOf(0) }
    var firstTryScore by remember { mutableIntStateOf(0) }
    var showCorrect by remember { mutableStateOf(false) }
    var wrongPeriods by remember { mutableStateOf(emptySet<TimePeriod>()) }
    val scope = rememberCoroutineScope()

    val current = allItems.getOrNull(index)

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    LaunchedEffect(index, allItems) {
        wrongPeriods = emptySet()
        showCorrect = false
        if (allItems.isNotEmpty() && index >= allItems.size) {
            ProgressTracker.recordSession(
                context,
                ProgressModules.TIME_DETECTIVE,
                firstTryScore,
                allItems.size
            )
            SpeechHelper.speakRes(context, R.string.well_done_title)
        } else {
            current?.let { item ->
                val prompt = context.getString(R.string.when_do_we_format, context.getString(item.nameRes))
                SpeechHelper.speak(context, prompt)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        TwinkleActivityScaffold(
            onBack = {
                SpeechHelper.stop()
                navController.popBackStack()
            },
            centerContent = {
                if (current != null) {
                    TwinkleQuizProgressPill(
                        progressText = stringResource(R.string.question_progress_format, index + 1, allItems.size),
                        scoreText = stringResource(R.string.score_format, firstTryScore)
                    )
                } else {
                    TwinkleTitlePill(title = stringResource(R.string.time_detective))
                }
            },
            endContent = if (current != null) {
                {
                    val questionPrompt = stringResource(R.string.when_do_we_format, stringResource(current.nameRes))
                    TwinkleSpeakerButton(onClick = { SpeechHelper.speak(context, questionPrompt) })
                }
            } else null
        ) {
            if (current != null) {
                val activityName = stringResource(current.nameRes)
                val questionPrompt = stringResource(R.string.when_do_we_format, activityName)

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Side: Clue Activity Card
                    Card(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = current.activityImageRes),
                                contentDescription = activityName,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { SpeechHelper.speak(context, questionPrompt) },
                                contentScale = ContentScale.Fit
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = questionPrompt,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Right Side: 2x2 Time Period Options with gentle errorless retry
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        val options = TimePeriod.entries
                        for (row in 0 until 2) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                for (col in 0 until 2) {
                                    val period = options[row * 2 + col]
                                    val isCorrect = period == current.period
                                    val isWrong = period in wrongPeriods
                                    val scale by animateFloatAsState(
                                        targetValue = if (showCorrect && isCorrect) 1.07f else 1f,
                                        animationSpec = tween(260),
                                        label = "scale"
                                    )

                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .scale(scale)
                                            .clickable(enabled = !showCorrect && !isWrong) {
                                                if (isCorrect) {
                                                    if (wrongPeriods.isEmpty()) {
                                                        firstTryScore++
                                                    }
                                                    showCorrect = true
                                                    SoundEffects.playCorrect(context)
                                                    scope.launch {
                                                        delay(900)
                                                        index++
                                                    }
                                                } else {
                                                    wrongPeriods = wrongPeriods + period
                                                    SoundEffects.playGentleTryAgain(context)
                                                }
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = when {
                                                isCorrect && showCorrect -> Color(0xFFC8E6C9)
                                                isWrong -> Color(0xFFECEFF1)
                                                else -> Color.White
                                            }
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = period.iconRes),
                                                contentDescription = stringResource(period.labelRes),
                                                alpha = if (isWrong) 0.35f else 1f,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = stringResource(period.labelRes),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isWrong) Color(0xFF90A4AE) else Color(0xFF212121),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                            if (row == 0) Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        if (current == null) {
            QuizCelebrationDialog(
                score = firstTryScore,
                totalQuestions = allItems.size,
                onPlayAgain = {
                    allItems = TimeLearningData.items.shuffled()
                    index = 0
                    firstTryScore = 0
                },
                onDone = { navController.popBackStack() }
            )
        }
    }
}
