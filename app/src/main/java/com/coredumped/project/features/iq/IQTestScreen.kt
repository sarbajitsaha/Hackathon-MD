package com.coredumped.project.features.iq

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import com.coredumped.project.common.utils.ProgressModules
import com.coredumped.project.common.utils.ProgressTracker
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val VISUAL_IQ_ROUNDS = 10

enum class VisualIQType {
    PATTERN,
    ODD_ONE_OUT,
    SAME_COUNT
}

data class VisualOption(
    @DrawableRes val imageRes: Int,
    val count: Int = 1
)

data class VisualIQProblem(
    val type: VisualIQType,
    @StringRes val promptRes: Int,
    val promptImages: List<Int>,
    val options: List<VisualOption>,
    val correctOptionIndex: Int
)

/**
 * 100% visual cognitive game designed for non-literate students (5-13 yrs, 5-7 yr cognitive age).
 * Reuses existing app drawables (0 KB added APK size) across 3 puzzle types:
 * - ABAB / AABB Picture Pattern Completion
 * - Category Odd-One-Out
 * - Concrete 1-to-1 Quantity Matching
 */
class VisualIQGame(private val random: Random = Random.Default) {
    private val categories: List<List<Int>> = listOf(
        listOf(R.drawable.apple, R.drawable.banana, R.drawable.mango, R.drawable.orange),
        listOf(R.drawable.lion, R.drawable.tiger, R.drawable.elephant, R.drawable.dog, R.drawable.cat),
        listOf(R.drawable.car, R.drawable.bus, R.drawable.train, R.drawable.bike, R.drawable.auto),
        listOf(R.drawable.pencil, R.drawable.eraser, R.drawable.notebook, R.drawable.scissors),
        listOf(R.drawable.circle, R.drawable.square, R.drawable.rectangle, R.drawable.triangle)
    )
    private val allItems: List<Int> = categories.flatten()
    private val countableObjectItems: List<Int> = categories.take(4).flatten()

    private var score = 0

    fun generateProblem(forcedType: VisualIQType? = null): VisualIQProblem {
        val type = forcedType ?: VisualIQType.entries[random.nextInt(VisualIQType.entries.size)]
        return when (type) {
            VisualIQType.PATTERN -> generatePatternProblem()
            VisualIQType.ODD_ONE_OUT -> generateOddOneOutProblem()
            VisualIQType.SAME_COUNT -> generateSameCountProblem()
        }
    }

    private fun generatePatternProblem(): VisualIQProblem {
        val picked = allItems.shuffled(random).take(3)
        val itemA = picked[0]
        val itemB = picked[1]
        val distractor = picked[2]

        val isABAB = random.nextBoolean()
        val sequence = if (isABAB) {
            listOf(itemA, itemB, itemA, itemB)
        } else {
            listOf(itemA, itemA, itemB, itemB)
        }
        val expectedNext = itemA

        val optionImages = listOf(expectedNext, itemB, distractor).shuffled(random)
        val correctIndex = optionImages.indexOf(expectedNext)

        return VisualIQProblem(
            type = VisualIQType.PATTERN,
            promptRes = R.string.iq_pattern_prompt,
            promptImages = sequence,
            options = optionImages.map { VisualOption(it) },
            correctOptionIndex = correctIndex
        )
    }

    private fun generateOddOneOutProblem(): VisualIQProblem {
        val catIndices = categories.indices.shuffled(random)
        val majorityCat = categories[catIndices[0]].shuffled(random).take(3)
        val oddItem = categories[catIndices[1]].random(random)

        val combined = (majorityCat + oddItem).shuffled(random)
        val correctIndex = combined.indexOf(oddItem)

        return VisualIQProblem(
            type = VisualIQType.ODD_ONE_OUT,
            promptRes = R.string.iq_odd_one_out_prompt,
            promptImages = emptyList(),
            options = combined.map { VisualOption(it) },
            correctOptionIndex = correctIndex
        )
    }

    private fun generateSameCountProblem(): VisualIQProblem {
        val targetCount = random.nextInt(2, 6) // 2..5
        val countPool = (1..6).filter { it != targetCount }.shuffled(random).take(2)
        val optionCounts = (listOf(targetCount) + countPool).shuffled(random)
        val correctIndex = optionCounts.indexOf(targetCount)

        val pickedImages = countableObjectItems.shuffled(random).take(2)
        val promptItem = pickedImages[0]
        val optionItem = pickedImages[1]

        return VisualIQProblem(
            type = VisualIQType.SAME_COUNT,
            promptRes = R.string.iq_same_count_prompt,
            promptImages = List(targetCount) { promptItem },
            options = optionCounts.map { VisualOption(optionItem, count = it) },
            correctOptionIndex = correctIndex
        )
    }

    fun recordFirstTryCorrect() {
        score++
    }

    fun getScore(): Int = score

    fun reset() {
        score = 0
    }
}

@Composable
fun IQTestScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val game = remember { VisualIQGame() }

    var currentProblem by remember { mutableStateOf(game.generateProblem()) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var wrongIndices by remember { mutableStateOf(emptySet<Int>()) }
    var solved by remember { mutableStateOf(false) }
    var showCelebration by remember { mutableStateOf(false) }

    val promptText = stringResource(currentProblem.promptRes)

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    LaunchedEffect(roundIndex, showCelebration) {
        if (!showCelebration) {
            SpeechHelper.speak(context, context.getString(currentProblem.promptRes))
        }
    }

    fun restart() {
        game.reset()
        score = 0
        roundIndex = 0
        wrongIndices = emptySet()
        solved = false
        showCelebration = false
        currentProblem = game.generateProblem()
    }

    fun onOptionSelected(optionIndex: Int) {
        if (solved || optionIndex in wrongIndices) return
        if (optionIndex == currentProblem.correctOptionIndex) {
            if (wrongIndices.isEmpty()) {
                game.recordFirstTryCorrect()
                score = game.getScore()
            }
            solved = true
            SoundEffects.playCorrect(context)
            scope.launch {
                delay(900)
                if (roundIndex + 1 < VISUAL_IQ_ROUNDS) {
                    roundIndex++
                    wrongIndices = emptySet()
                    solved = false
                    currentProblem = game.generateProblem()
                } else {
                    ProgressTracker.recordSession(
                        context,
                        ProgressModules.VISUAL_IQ,
                        score,
                        VISUAL_IQ_ROUNDS
                    )
                    showCelebration = true
                    SpeechHelper.speak(context, context.getString(R.string.well_done_title))
                }
            }
        } else {
            wrongIndices = wrongIndices + optionIndex
            SoundEffects.playGentleTryAgain(context)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        TwinkleActivityScaffold(
            onBack = {
                SpeechHelper.stop()
                navController.popBackStack()
            },
            centerContent = {
                TwinkleQuizProgressPill(
                    progressText = stringResource(R.string.question_progress_format, roundIndex + 1, VISUAL_IQ_ROUNDS),
                    scoreText = stringResource(R.string.score_format, score)
                )
            },
            endContent = {
                TwinkleSpeakerButton(onClick = { SpeechHelper.speak(context, promptText) })
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = if (wrongIndices.isNotEmpty() && !solved) {
                        "$promptText  •  ${stringResource(R.string.try_again_gentle)}"
                    } else {
                        promptText
                    },
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A237E),
                    textAlign = TextAlign.Center
                )

                // Prompt strip for PATTERN & SAME_COUNT
                if (currentProblem.promptImages.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            currentProblem.promptImages.forEach { imgRes ->
                                Image(
                                    painter = painterResource(id = imgRes),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            if (currentProblem.type == VisualIQType.PATTERN) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFFFECB3)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "?",
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFE65100)
                                    )
                                }
                            }
                        }
                    }
                }

                // Visual Options Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    currentProblem.options.forEachIndexed { idx, option ->
                        val isWrong = idx in wrongIndices
                        val isCorrect = solved && idx == currentProblem.correctOptionIndex
                        val borderColor = when {
                            isCorrect -> Color(0xFF2E7D32)
                            isWrong -> Color(0xFFBDBDBD)
                            else -> Color(0xFFBA68C8)
                        }
                        val cardBg = when {
                            isCorrect -> Color(0xFFC8E6C9)
                            isWrong -> Color(0xFFECEFF1)
                            else -> Color.White
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (currentProblem.type == VisualIQType.ODD_ONE_OUT) 152.dp else 128.dp)
                                .clickable(enabled = !solved && !isWrong) {
                                    onOptionSelected(idx)
                                },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(if (isCorrect) 4.dp else 2.dp, borderColor),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            elevation = CardDefaults.cardElevation(if (isWrong) 0.dp else 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                                    .alpha(if (isWrong) 0.3f else 1f),
                                contentAlignment = Alignment.Center
                            ) {
                                if (option.count == 1) {
                                    Image(
                                        painter = painterResource(id = option.imageRes),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .fillMaxSize(0.85f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    // Show grid of `option.count` items for visual 1-to-1 quantity matching
                                    val firstRow = minOf(option.count, 3)
                                    val secondRow = (option.count - 3).coerceAtLeast(0)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            repeat(firstRow) {
                                                Image(
                                                    painter = painterResource(id = option.imageRes),
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(8.dp)),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        }
                                        if (secondRow > 0) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                repeat(secondRow) {
                                                    Image(
                                                        painter = painterResource(id = option.imageRes),
                                                        contentDescription = null,
                                                        modifier = Modifier
                                                            .size(42.dp)
                                                            .clip(RoundedCornerShape(8.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCelebration) {
            QuizCelebrationDialog(
                score = score,
                totalQuestions = VISUAL_IQ_ROUNDS,
                onPlayAgain = { restart() },
                onDone = { navController.popBackStack() }
            )
        }
    }
}
