package com.coredumped.project.features.iq

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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

private const val MAX_PROBLEMS = 10

enum class ProblemType {
    COUNTING,
    GREATER_THAN,
    LESS_THAN,
    VISUAL_ADDITION
}

data class EasyMathOption(
    val value: String,
    val visualStarCount: Int? = null
)

data class Problem(
    @StringRes val questionRes: Int,
    val options: List<EasyMathOption>,
    val correctAnswerValue: String,
    val problemType: ProblemType,
    val itemsToCount: Int? = null,
    val addendLeft: Int? = null,
    val addendRight: Int? = null
)

class Maths0Game(private val random: Random = Random.Default) {
    private var score = 0
    var currentProblemInternal: Problem? = null
        private set

    fun generateProblem(forcedType: ProblemType? = null): Problem {
        val problemType = forcedType ?: ProblemType.entries[random.nextInt(ProblemType.entries.size)]

        val newProblem = when (problemType) {
            ProblemType.COUNTING -> {
                val count = random.nextInt(1, 7) // 1..6 stars
                val options = buildUniqueNumericOptions(count, minVal = 1, maxVal = 7, optionCount = 3)
                Problem(
                    questionRes = R.string.how_many_stars,
                    options = options.map { EasyMathOption(it.toString()) },
                    correctAnswerValue = count.toString(),
                    problemType = ProblemType.COUNTING,
                    itemsToCount = count
                )
            }

            ProblemType.GREATER_THAN, ProblemType.LESS_THAN -> {
                val num1 = random.nextInt(1, 9) // 1..8
                var num2 = random.nextInt(1, 9)
                while (num2 == num1) {
                    num2 = random.nextInt(1, 9)
                }
                val correct = if (problemType == ProblemType.GREATER_THAN) maxOf(num1, num2) else minOf(num1, num2)
                val pair = listOf(num1, num2).shuffled(random)
                Problem(
                    questionRes = if (problemType == ProblemType.GREATER_THAN) {
                        R.string.which_is_more
                    } else {
                        R.string.which_is_less
                    },
                    // Include visual star counts inside each option so non-numerate learners compare quantities visually
                    options = pair.map { EasyMathOption(it.toString(), visualStarCount = it) },
                    correctAnswerValue = correct.toString(),
                    problemType = problemType
                )
            }

            ProblemType.VISUAL_ADDITION -> {
                val left = random.nextInt(1, 5)  // 1..4
                val right = random.nextInt(1, 5) // 1..4
                val sum = left + right
                val options = buildUniqueNumericOptions(sum, minVal = 2, maxVal = 9, optionCount = 3)
                Problem(
                    questionRes = R.string.add_together_question,
                    options = options.map { EasyMathOption(it.toString()) },
                    correctAnswerValue = sum.toString(),
                    problemType = ProblemType.VISUAL_ADDITION,
                    addendLeft = left,
                    addendRight = right
                )
            }
        }

        currentProblemInternal = newProblem
        return newProblem
    }

    private fun buildUniqueNumericOptions(
        correct: Int,
        minVal: Int,
        maxVal: Int,
        optionCount: Int
    ): List<Int> {
        val set = LinkedHashSet<Int>()
        set.add(correct)
        while (set.size < optionCount) {
            set.add(random.nextInt(minVal, maxVal + 1))
        }
        return set.toList().shuffled(random)
    }

    fun recordFirstTryCorrect() {
        score++
    }

    fun getScore(): Int = score

    fun resetGame() {
        score = 0
        currentProblemInternal = null
    }
}

@Composable
fun Maths0Screen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val game = remember { Maths0Game() }

    var currentProblem by remember { mutableStateOf(game.generateProblem()) }
    var problemIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var wrongOptions by remember { mutableStateOf(emptySet<String>()) }
    var solvedCorrectly by remember { mutableStateOf(false) }
    var showCelebration by remember { mutableStateOf(false) }

    val questionText = stringResource(currentProblem.questionRes)

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    LaunchedEffect(problemIndex, showCelebration) {
        if (!showCelebration) {
            SpeechHelper.speak(context, context.getString(currentProblem.questionRes))
        }
    }

    fun resetRound() {
        game.resetGame()
        score = 0
        problemIndex = 0
        wrongOptions = emptySet()
        solvedCorrectly = false
        showCelebration = false
        currentProblem = game.generateProblem()
    }

    fun onOptionTapped(optionValue: String) {
        if (solvedCorrectly || optionValue in wrongOptions) return

        if (optionValue == currentProblem.correctAnswerValue) {
            if (wrongOptions.isEmpty()) {
                game.recordFirstTryCorrect()
                score = game.getScore()
            }
            solvedCorrectly = true
            SoundEffects.playCorrect(context)
            scope.launch {
                delay(900)
                if (problemIndex + 1 < MAX_PROBLEMS) {
                    problemIndex++
                    wrongOptions = emptySet()
                    solvedCorrectly = false
                    currentProblem = game.generateProblem()
                } else {
                    ProgressTracker.recordSession(
                        context,
                        ProgressModules.EASY_MATHS,
                        score,
                        MAX_PROBLEMS
                    )
                    showCelebration = true
                    SpeechHelper.speak(context, context.getString(R.string.well_done_title))
                }
            }
        } else {
            // Errorless / guided retry: softly dim the wrong option so child can succeed
            wrongOptions = wrongOptions + optionValue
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
                    progressText = stringResource(R.string.question_progress_format, problemIndex + 1, MAX_PROBLEMS),
                    scoreText = stringResource(R.string.score_format, score)
                )
            },
            endContent = {
                TwinkleSpeakerButton(onClick = { SpeechHelper.speak(context, questionText) })
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = if (wrongOptions.isNotEmpty() && !solvedCorrectly) {
                        "$questionText  •  ${stringResource(R.string.try_again_gentle)}"
                    } else {
                        questionText
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A237E),
                    textAlign = TextAlign.Center
                )

                // Visual prompt area (Counting stars OR Visual Addition groups)
                when (currentProblem.problemType) {
                    ProblemType.COUNTING -> {
                        val count = currentProblem.itemsToCount ?: 0
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(4.dp)
                        ) {
                            StarCluster(
                                count = count,
                                starSizeDp = 42,
                                tint = Color(0xFFFFA000),
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                            )
                        }
                    }

                    ProblemType.VISUAL_ADDITION -> {
                        val left = currentProblem.addendLeft ?: 1
                        val right = currentProblem.addendRight ?: 1
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                            ) {
                                StarCluster(
                                    count = left,
                                    starSizeDp = 34,
                                    tint = Color(0xFF1976D2),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "+",
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(34.dp)
                            )
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                            ) {
                                StarCluster(
                                    count = right,
                                    starSizeDp = 34,
                                    tint = Color(0xFFEF6C00),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    ProblemType.GREATER_THAN, ProblemType.LESS_THAN -> Unit
                }

                // Options Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    currentProblem.options.forEach { option ->
                        val isWrong = option.value in wrongOptions
                        val isCorrectHighlighted = solvedCorrectly && option.value == currentProblem.correctAnswerValue

                        val containerColor = when {
                            isCorrectHighlighted -> Color(0xFF4CAF50)
                            isWrong -> Color(0xFFE0E0E0)
                            else -> Color.White
                        }
                        val borderColor = when {
                            isCorrectHighlighted -> Color(0xFF2E7D32)
                            isWrong -> Color(0xFFBDBDBD)
                            else -> Color(0xFF90CAF9)
                        }
                        val textColor = when {
                            isCorrectHighlighted -> Color.White
                            isWrong -> Color(0xFF9E9E9E)
                            else -> Color(0xFF0D47A1)
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (option.visualStarCount != null) 144.dp else 90.dp)
                                .clickable(enabled = !solvedCorrectly && !isWrong) {
                                    onOptionTapped(option.value)
                                },
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(3.dp, borderColor),
                            colors = CardDefaults.cardColors(containerColor = containerColor),
                            elevation = CardDefaults.cardElevation(if (isWrong) 0.dp else 4.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (option.visualStarCount != null) {
                                    StarCluster(
                                        count = option.visualStarCount,
                                        starSizeDp = 24,
                                        tint = if (isCorrectHighlighted) {
                                            Color(0xFFFFEB3B)
                                        } else if (isWrong) {
                                            Color(0xFFBDBDBD)
                                        } else {
                                            Color(0xFFFFA000)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                Text(
                                    text = option.value,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showCelebration) {
            QuizCelebrationDialog(
                score = score,
                totalQuestions = MAX_PROBLEMS,
                onPlayAgain = { resetRound() },
                onDone = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun StarCluster(
    count: Int,
    starSizeDp: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val firstRow = minOf(count, 4)
    val secondRow = (count - 4).coerceAtLeast(0)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(firstRow) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(starSizeDp.dp)
                )
            }
        }
        if (secondRow > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(secondRow) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(starSizeDp.dp)
                    )
                }
            }
        }
    }
}
