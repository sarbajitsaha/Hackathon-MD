package com.coredumped.project.features.iq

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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

private val LightGreen = Color(0xFF66BB6A)
private val DarkGreen = Color(0xFF2E7D32)
private val LightRed = Color(0xFFEF5350)
private val DarkRed = Color(0xFFC62828)
private val SoftDimGray = Color(0xFFBDBDBD)

private const val MAX_PROBLEMS_HARD = 10

class Maths1Game(private val random: Random = Random.Default) {
    private var score = 0
    private var currentProblemInternal: Problem? = null

    val currentProblem: Problem?
        get() = currentProblemInternal

    data class Problem(
        val num1: Int,
        val num2: Int,
        val operationSymbol: String,
        val displayedResult: Int,
        val actualAnswer: Int,
        val equation: String,
        val isEquationCorrect: Boolean,
        val correctAnswerString: String
    )

    fun generateProblem(): Problem {
        val isAddition = random.nextBoolean()
        val num1: Int
        val num2: Int
        val actualAnswer: Int
        val operationSymbol: String

        if (isAddition) {
            num1 = random.nextInt(1, 11) // 1..10
            num2 = random.nextInt(1, 11) // 1..10
            actualAnswer = num1 + num2
            operationSymbol = "+"
        } else {
            // Always guarantee num1 >= num2 so subtraction never produces confusing negative results
            num1 = random.nextInt(2, 16)       // 2..15
            num2 = random.nextInt(1, num1 + 1) // 1..num1
            actualAnswer = num1 - num2
            operationSymbol = "-"
        }

        val displayEquationCorrectly = random.nextBoolean()
        val displayedResult: Int
        val expectedUserResponse: String

        if (displayEquationCorrectly) {
            displayedResult = actualAnswer
            expectedUserResponse = "Correct"
        } else {
            var offset = random.nextInt(-3, 4)
            while (offset == 0 || actualAnswer + offset < 0) {
                offset = random.nextInt(-3, 4)
                if (actualAnswer == 0 && offset <= 0) {
                    offset = random.nextInt(1, 4)
                }
            }
            displayedResult = actualAnswer + offset
            expectedUserResponse = "Incorrect"
        }

        val equationStr = "$num1 $operationSymbol $num2 = $displayedResult"
        val created = Problem(
            num1 = num1,
            num2 = num2,
            operationSymbol = operationSymbol,
            displayedResult = displayedResult,
            actualAnswer = actualAnswer,
            equation = equationStr,
            isEquationCorrect = displayEquationCorrectly,
            correctAnswerString = expectedUserResponse
        )
        currentProblemInternal = created
        return created
    }

    fun checkAnswer(userResponse: String): Boolean {
        val isCorrect = userResponse == currentProblemInternal?.correctAnswerString
        if (isCorrect) {
            score++
        }
        return isCorrect
    }

    fun getScore(): Int = score

    fun resetGame() {
        score = 0
        currentProblemInternal = null
    }
}

@Composable
fun Maths1Screen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val game = remember { Maths1Game() }

    var currentProblem by remember { mutableStateOf(game.generateProblem()) }
    var problemIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var isAnswerSubmitted by remember { mutableStateOf(false) }
    var selectedResponse by remember { mutableStateOf<String?>(null) }
    var showCelebration by remember { mutableStateOf(false) }

    val promptText = stringResource(R.string.is_it_correct)

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    LaunchedEffect(problemIndex, showCelebration) {
        if (!showCelebration) {
            SpeechHelper.speak(context, context.getString(R.string.is_it_correct))
        }
    }

    fun resetRound() {
        game.resetGame()
        score = 0
        problemIndex = 0
        isAnswerSubmitted = false
        selectedResponse = null
        showCelebration = false
        currentProblem = game.generateProblem()
    }

    fun submit(choice: String) {
        if (isAnswerSubmitted) return
        selectedResponse = choice
        val isCorrect = game.checkAnswer(choice)
        score = game.getScore()
        isAnswerSubmitted = true
        if (isCorrect) {
            SoundEffects.playCorrect(context)
        } else {
            SoundEffects.playGentleTryAgain(context)
        }

        scope.launch {
            delay(1000)
            if (problemIndex + 1 < MAX_PROBLEMS_HARD) {
                problemIndex++
                isAnswerSubmitted = false
                selectedResponse = null
                currentProblem = game.generateProblem()
            } else {
                ProgressTracker.recordSession(
                    context,
                    ProgressModules.HARD_MATHS,
                    score,
                    MAX_PROBLEMS_HARD
                )
                showCelebration = true
                SpeechHelper.speak(context, context.getString(R.string.well_done_title))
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
                TwinkleQuizProgressPill(
                    progressText = stringResource(R.string.question_progress_format, problemIndex + 1, MAX_PROBLEMS_HARD),
                    scoreText = stringResource(R.string.score_format, score)
                )
            },
            endContent = {
                TwinkleSpeakerButton(onClick = { SpeechHelper.speak(context, promptText) })
            }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = promptText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A237E),
                    textAlign = TextAlign.Center
                )

                // Equation card + concrete visual dots aid
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(5.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 36.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = currentProblem.equation,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1A237E),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        VisualDotAid(
                            num1 = currentProblem.num1,
                            num2 = currentProblem.num2,
                            isAddition = currentProblem.operationSymbol == "+"
                        )
                    }
                }

                // Yes / No circular buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChoiceIconButton(
                        onClick = { submit("Correct") },
                        icon = Icons.Filled.Check,
                        contentDescription = "Correct",
                        isSelected = selectedResponse == "Correct",
                        isCorrectChoice = currentProblem.correctAnswerString == "Correct",
                        isAnswerSubmitted = isAnswerSubmitted,
                        baseColorLight = LightGreen,
                        baseColorDark = DarkGreen,
                        errorColorDark = SoftDimGray
                    )

                    Spacer(modifier = Modifier.width(56.dp))

                    ChoiceIconButton(
                        onClick = { submit("Incorrect") },
                        icon = Icons.Filled.Close,
                        contentDescription = "Incorrect",
                        isSelected = selectedResponse == "Incorrect",
                        isCorrectChoice = currentProblem.correctAnswerString == "Incorrect",
                        isAnswerSubmitted = isAnswerSubmitted,
                        baseColorLight = LightRed,
                        baseColorDark = DarkRed,
                        errorColorDark = SoftDimGray
                    )
                }
            }
        }

        if (showCelebration) {
            QuizCelebrationDialog(
                score = score,
                totalQuestions = MAX_PROBLEMS_HARD,
                onPlayAgain = { resetRound() },
                onDone = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun VisualDotAid(
    num1: Int,
    num2: Int,
    isAddition: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isAddition) {
            DotRow(count = num1, dotColor = Color(0xFF1976D2))
            Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF455A64))
            DotRow(count = num2, dotColor = Color(0xFFEF6C00))
        } else {
            // Show num1 dots with the last num2 dimmed to visualize subtraction concretely
            val remaining = (num1 - num2).coerceAtLeast(0)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(remaining) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1976D2))
                    )
                }
                repeat(num2) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF9A9A))
                    )
                }
            }
        }
    }
}

@Composable
private fun DotRow(count: Int, dotColor: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(count) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@Composable
fun ChoiceIconButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    isCorrectChoice: Boolean,
    isAnswerSubmitted: Boolean,
    baseColorLight: Color,
    baseColorDark: Color,
    errorColorDark: Color,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        isAnswerSubmitted && isCorrectChoice -> baseColorDark
        isAnswerSubmitted && !isCorrectChoice -> errorColorDark
        else -> baseColorLight
    }

    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(84.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(containerColor),
        enabled = !isAnswerSubmitted,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = Color.White.copy(alpha = if (isAnswerSubmitted && isSelected) 1f else 0.7f)
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(48.dp)
        )
    }
}
