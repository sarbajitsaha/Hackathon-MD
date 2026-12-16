package com.coredumped.project.features.iq

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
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

const val BASKET_SORT_ROUNDS = 10

enum class SortBasketCategory(
    @StringRes val labelRes: Int,
    @DrawableRes val badgeImageRes: Int,
    val containerColor: Color,
    val accentColor: Color
) {
    FRUITS(R.string.basket_fruits, R.drawable.mango, Color(0xFFE8F5E9), Color(0xFF2E7D32)),
    ANIMALS(R.string.basket_animals, R.drawable.lion, Color(0xFFFFF3E0), Color(0xFFEF6C00)),
    VEHICLES(R.string.basket_vehicles, R.drawable.bus, Color(0xFFE3F2FD), Color(0xFF1565C0)),
    STATIONERY(R.string.basket_stationery, R.drawable.pencil, Color(0xFFF3E5F5), Color(0xFF7B1FA2))
}

private data class SortableItem(
    @DrawableRes val imageRes: Int,
    @StringRes val labelRes: Int,
    val category: SortBasketCategory
)

data class BasketSortQuestion(
    @DrawableRes val itemImageRes: Int,
    @StringRes val itemLabelRes: Int,
    val correctCategory: SortBasketCategory,
    val basketChoices: List<SortBasketCategory>
)

class BasketSortGame(private val random: Random = Random.Default) {
    private val items = listOf(
        SortableItem(R.drawable.apple, R.string.flashcards_apple, SortBasketCategory.FRUITS),
        SortableItem(R.drawable.banana, R.string.flashcards_banana, SortBasketCategory.FRUITS),
        SortableItem(R.drawable.mango, R.string.flashcards_mango, SortBasketCategory.FRUITS),
        SortableItem(R.drawable.orange, R.string.flashcards_orange, SortBasketCategory.FRUITS),

        SortableItem(R.drawable.lion, R.string.flashcards_lion, SortBasketCategory.ANIMALS),
        SortableItem(R.drawable.tiger, R.string.flashcards_tiger, SortBasketCategory.ANIMALS),
        SortableItem(R.drawable.elephant, R.string.flashcards_elephant, SortBasketCategory.ANIMALS),
        SortableItem(R.drawable.dog, R.string.flashcards_dog, SortBasketCategory.ANIMALS),
        SortableItem(R.drawable.cat, R.string.flashcards_cat, SortBasketCategory.ANIMALS),
        SortableItem(R.drawable.parrot, R.string.flashcards_parrot, SortBasketCategory.ANIMALS),

        SortableItem(R.drawable.car, R.string.flashcards_car, SortBasketCategory.VEHICLES),
        SortableItem(R.drawable.bus, R.string.flashcards_bus, SortBasketCategory.VEHICLES),
        SortableItem(R.drawable.cycle, R.string.flashcards_bicycle, SortBasketCategory.VEHICLES),
        SortableItem(R.drawable.bike, R.string.flashcards_bike, SortBasketCategory.VEHICLES),
        SortableItem(R.drawable.train, R.string.flashcards_train, SortBasketCategory.VEHICLES),

        SortableItem(R.drawable.pencil, R.string.flashcards_pencil, SortBasketCategory.STATIONERY),
        SortableItem(R.drawable.eraser, R.string.flashcards_eraser, SortBasketCategory.STATIONERY),
        SortableItem(R.drawable.sharpener, R.string.flashcards_sharpener, SortBasketCategory.STATIONERY),
        SortableItem(R.drawable.notebook, R.string.flashcards_notebook, SortBasketCategory.STATIONERY),
        SortableItem(R.drawable.scissors, R.string.flashcards_scissors, SortBasketCategory.STATIONERY)
    )

    fun generateRounds(count: Int = BASKET_SORT_ROUNDS): List<BasketSortQuestion> {
        val picked = items.shuffled(random).take(count)
        return picked.mapIndexed { idx, item ->
            val basketCount = if (idx < 4) 2 else 3
            val distractors = SortBasketCategory.entries
                .filter { it != item.category }
                .shuffled(random)
                .take(basketCount - 1)
            BasketSortQuestion(
                itemImageRes = item.imageRes,
                itemLabelRes = item.labelRes,
                correctCategory = item.category,
                basketChoices = (listOf(item.category) + distractors).shuffled(random)
            )
        }
    }
}

@Composable
fun BasketSortScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val game = remember { BasketSortGame() }

    var rounds by remember { mutableStateOf(game.generateRounds(BASKET_SORT_ROUNDS)) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var hadMistake by remember { mutableStateOf(false) }
    var solvedCategory by remember { mutableStateOf<SortBasketCategory?>(null) }
    var showCelebration by remember { mutableStateOf(false) }

    val question = rounds.getOrNull(roundIndex)

    fun restart() {
        rounds = game.generateRounds(BASKET_SORT_ROUNDS)
        roundIndex = 0
        score = 0
        hadMistake = false
        solvedCategory = null
        showCelebration = false
    }

    LaunchedEffect(roundIndex, rounds) {
        SpeechHelper.speakRes(context, R.string.basket_sort_prompt)
    }

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    if (showCelebration) {
        QuizCelebrationDialog(
            score = score,
            totalQuestions = BASKET_SORT_ROUNDS,
            onPlayAgain = { restart() },
            onDone = { navController.popBackStack() }
        )
    }

    if (question == null) return

    TwinkleActivityScaffold(
        onBack = {
            SpeechHelper.stop()
            navController.popBackStack()
        },
        centerContent = {
            TwinkleQuizProgressPill(
                progressText = stringResource(R.string.question_progress_format, roundIndex + 1, BASKET_SORT_ROUNDS),
                scoreText = stringResource(R.string.score_format, score)
            )
        },
        endContent = {
            TwinkleSpeakerButton(onClick = { SpeechHelper.speakRes(context, R.string.basket_sort_prompt) })
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Item to sort
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.basket_sort_prompt),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A237E),
                    textAlign = TextAlign.Center
                )
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(6.dp),
                    modifier = Modifier
                        .size(138.dp)
                        .clickable { SpeechHelper.speakRes(context, question.itemLabelRes) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = question.itemImageRes),
                            contentDescription = stringResource(question.itemLabelRes),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentScale = ContentScale.Fit
                        )
                        Text(
                            text = stringResource(question.itemLabelRes),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF263238)
                        )
                    }
                }
            }

            // Choice Baskets
            Row(
                modifier = Modifier
                    .fillMaxWidth(if (question.basketChoices.size == 2) 0.78f else 0.94f)
                    .height(106.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                question.basketChoices.forEach { category ->
                    val scale = remember(category, roundIndex) { Animatable(1f) }
                    val isMatched = solvedCategory == category
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .scale(scale.value)
                            .clickable(enabled = solvedCategory == null) {
                                if (category == question.correctCategory) {
                                    solvedCategory = category
                                    if (!hadMistake) score++
                                    SoundEffects.playSuccess(context)
                                    SpeechHelper.speakRes(context, question.itemLabelRes)
                                    scope.launch {
                                        scale.snapTo(1.07f)
                                        scale.animateTo(
                                            1f,
                                            spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                        delay(850)
                                        if (roundIndex < BASKET_SORT_ROUNDS - 1) {
                                            roundIndex++
                                            hadMistake = false
                                            solvedCategory = null
                                        } else {
                                            ProgressTracker.recordSession(
                                                context,
                                                ProgressModules.BASKET_SORT,
                                                score,
                                                BASKET_SORT_ROUNDS
                                            )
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
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMatched) Color(0xFFC8E6C9) else category.containerColor
                        ),
                        border = BorderStroke(
                            width = if (isMatched) 4.dp else 3.dp,
                            color = if (isMatched) Color(0xFF2E7D32) else category.accentColor
                        ),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
                        ) {
                            Image(
                                painter = painterResource(id = category.badgeImageRes),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Fit
                            )
                            Text(
                                text = stringResource(category.labelRes),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = category.accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}
