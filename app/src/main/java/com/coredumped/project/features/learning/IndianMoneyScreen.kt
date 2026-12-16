package com.coredumped.project.features.learning

import android.content.Context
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.QuizCelebrationDialog
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.components.TwinkleAutoFitText
import com.coredumped.project.common.components.TwinkleSpeakerButton
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import com.coredumped.project.navigation.safePopBackStack

const val INDIAN_MONEY_ROUNDS = 8

data class RupeeDenomination(
    val value: Int,
    val isCoin: Boolean,
    @DrawableRes val imageRes: Int,
    @StringRes val labelRes: Int,
    val rimColor: Color
)

enum class ShopQuestionType {
    PAY_SINGLE,
    BUY_TWO,
    GET_CHANGE
}

data class ShopItemQuestion(
    val type: ShopQuestionType = ShopQuestionType.PAY_SINGLE,
    @StringRes val itemNameRes: Int,
    @DrawableRes val itemImageRes: Int,
    val priceRupees: Int,
    val voiceKey: String,
    val targetRupees: Int = priceRupees,
    val givenRupees: Int = 0,
    @DrawableRes val givenNoteImageRes: Int? = null,
    @StringRes val secondItemNameRes: Int? = null,
    @DrawableRes val secondItemImageRes: Int? = null,
    val secondPriceRupees: Int = 0
)

class IndianMoneyShopGame(private val random: Random = Random.Default) {
    private val paySingleCatalog = listOf(
        ShopItemQuestion(itemNameRes = R.string.flashcards_eraser, itemImageRes = R.drawable.eraser, priceRupees = 5, voiceKey = "money_q_pay_eraser_5"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_pencil, itemImageRes = R.drawable.pencil, priceRupees = 7, voiceKey = "money_q_pay_pencil_7"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_banana, itemImageRes = R.drawable.banana, priceRupees = 10, voiceKey = "money_q_pay_banana_10"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_orange, itemImageRes = R.drawable.orange, priceRupees = 12, voiceKey = "money_q_pay_orange_12"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_mango, itemImageRes = R.drawable.mango, priceRupees = 15, voiceKey = "money_q_pay_mango_15"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_apple, itemImageRes = R.drawable.apple, priceRupees = 20, voiceKey = "money_q_pay_apple_20"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_sharpener, itemImageRes = R.drawable.sharpener, priceRupees = 25, voiceKey = "money_q_pay_sharpener_25"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_carrot, itemImageRes = R.drawable.carrot, priceRupees = 30, voiceKey = "money_q_pay_carrot_30"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_notebook, itemImageRes = R.drawable.notebook, priceRupees = 50, voiceKey = "money_q_pay_notebook_50"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_scissors, itemImageRes = R.drawable.scissors, priceRupees = 60, voiceKey = "money_q_pay_scissors_60"),
        ShopItemQuestion(itemNameRes = R.string.flashcards_scale, itemImageRes = R.drawable.scale, priceRupees = 15, voiceKey = "money_q_pay_scale_15")
    )

    private val getChangeCatalog = listOf(
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_eraser,
            itemImageRes = R.drawable.eraser,
            priceRupees = 5,
            voiceKey = "money_q_change_eraser_5_10",
            targetRupees = 5,
            givenRupees = 10,
            givenNoteImageRes = R.drawable.rupee_note_10
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_pencil,
            itemImageRes = R.drawable.pencil,
            priceRupees = 10,
            voiceKey = "money_q_change_pencil_10_20",
            targetRupees = 10,
            givenRupees = 20,
            givenNoteImageRes = R.drawable.rupee_note_20
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_mango,
            itemImageRes = R.drawable.mango,
            priceRupees = 15,
            voiceKey = "money_q_change_mango_15_20",
            targetRupees = 5,
            givenRupees = 20,
            givenNoteImageRes = R.drawable.rupee_note_20
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_banana,
            itemImageRes = R.drawable.banana,
            priceRupees = 10,
            voiceKey = "money_q_change_banana_10_50",
            targetRupees = 40,
            givenRupees = 50,
            givenNoteImageRes = R.drawable.rupee_note_50
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_apple,
            itemImageRes = R.drawable.apple,
            priceRupees = 20,
            voiceKey = "money_q_change_apple_20_50",
            targetRupees = 30,
            givenRupees = 50,
            givenNoteImageRes = R.drawable.rupee_note_50
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_sharpener,
            itemImageRes = R.drawable.sharpener,
            priceRupees = 25,
            voiceKey = "money_q_change_sharpener_25_50",
            targetRupees = 25,
            givenRupees = 50,
            givenNoteImageRes = R.drawable.rupee_note_50
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_carrot,
            itemImageRes = R.drawable.carrot,
            priceRupees = 30,
            voiceKey = "money_q_change_carrot_30_50",
            targetRupees = 20,
            givenRupees = 50,
            givenNoteImageRes = R.drawable.rupee_note_50
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_notebook,
            itemImageRes = R.drawable.notebook,
            priceRupees = 50,
            voiceKey = "money_q_change_notebook_50_100",
            targetRupees = 50,
            givenRupees = 100,
            givenNoteImageRes = R.drawable.rupee_note_100
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_scissors,
            itemImageRes = R.drawable.scissors,
            priceRupees = 60,
            voiceKey = "money_q_change_scissors_60_100",
            targetRupees = 40,
            givenRupees = 100,
            givenNoteImageRes = R.drawable.rupee_note_100
        ),
        ShopItemQuestion(
            type = ShopQuestionType.GET_CHANGE,
            itemNameRes = R.string.flashcards_scale,
            itemImageRes = R.drawable.scale,
            priceRupees = 80,
            voiceKey = "money_q_change_scale_80_100",
            targetRupees = 20,
            givenRupees = 100,
            givenNoteImageRes = R.drawable.rupee_note_100
        )
    )

    private val buyTwoCatalog = listOf(
        ShopItemQuestion(
            type = ShopQuestionType.BUY_TWO,
            itemNameRes = R.string.flashcards_eraser,
            itemImageRes = R.drawable.eraser,
            priceRupees = 5,
            voiceKey = "money_q_two_eraser_5_pencil_5",
            targetRupees = 10,
            secondItemNameRes = R.string.flashcards_pencil,
            secondItemImageRes = R.drawable.pencil,
            secondPriceRupees = 5
        ),
        ShopItemQuestion(
            type = ShopQuestionType.BUY_TWO,
            itemNameRes = R.string.flashcards_eraser,
            itemImageRes = R.drawable.eraser,
            priceRupees = 5,
            voiceKey = "money_q_two_eraser_5_banana_10",
            targetRupees = 15,
            secondItemNameRes = R.string.flashcards_banana,
            secondItemImageRes = R.drawable.banana,
            secondPriceRupees = 10
        ),
        ShopItemQuestion(
            type = ShopQuestionType.BUY_TWO,
            itemNameRes = R.string.flashcards_pencil,
            itemImageRes = R.drawable.pencil,
            priceRupees = 10,
            voiceKey = "money_q_two_pencil_10_orange_10",
            targetRupees = 20,
            secondItemNameRes = R.string.flashcards_orange,
            secondItemImageRes = R.drawable.orange,
            secondPriceRupees = 10
        ),
        ShopItemQuestion(
            type = ShopQuestionType.BUY_TWO,
            itemNameRes = R.string.flashcards_eraser,
            itemImageRes = R.drawable.eraser,
            priceRupees = 5,
            voiceKey = "money_q_two_eraser_5_apple_20",
            targetRupees = 25,
            secondItemNameRes = R.string.flashcards_apple,
            secondItemImageRes = R.drawable.apple,
            secondPriceRupees = 20
        ),
        ShopItemQuestion(
            type = ShopQuestionType.BUY_TWO,
            itemNameRes = R.string.flashcards_banana,
            itemImageRes = R.drawable.banana,
            priceRupees = 10,
            voiceKey = "money_q_two_banana_10_apple_20",
            targetRupees = 30,
            secondItemNameRes = R.string.flashcards_apple,
            secondItemImageRes = R.drawable.apple,
            secondPriceRupees = 20
        ),
        ShopItemQuestion(
            type = ShopQuestionType.BUY_TWO,
            itemNameRes = R.string.flashcards_mango,
            itemImageRes = R.drawable.mango,
            priceRupees = 20,
            voiceKey = "money_q_two_mango_20_apple_20",
            targetRupees = 40,
            secondItemNameRes = R.string.flashcards_apple,
            secondItemImageRes = R.drawable.apple,
            secondPriceRupees = 20
        ),
        ShopItemQuestion(
            type = ShopQuestionType.BUY_TWO,
            itemNameRes = R.string.flashcards_apple,
            itemImageRes = R.drawable.apple,
            priceRupees = 20,
            voiceKey = "money_q_two_apple_20_carrot_30",
            targetRupees = 50,
            secondItemNameRes = R.string.flashcards_carrot,
            secondItemImageRes = R.drawable.carrot,
            secondPriceRupees = 30
        )
    )

    internal fun allCatalogQuestions(): List<ShopItemQuestion> =
        paySingleCatalog + getChangeCatalog + buyTwoCatalog

    fun generateRounds(count: Int = INDIAN_MONEY_ROUNDS): List<ShopItemQuestion> {
        if (count <= 0) return emptyList()
        val payShuffled = paySingleCatalog.shuffled(random)
        val changeShuffled = getChangeCatalog.shuffled(random)
        val twoShuffled = buyTwoCatalog.shuffled(random)

        if (count < 3) {
            return buildList {
                add(payShuffled[0])
                if (count == 2) add(changeShuffled[0])
            }
        }

        val changeCount = ((count * 3) / 8).coerceAtLeast(1)
        val twoCount = ((count - changeCount) / 3).coerceAtLeast(1)
        val payCount = (count - changeCount - twoCount).coerceAtLeast(1)

        val firstRound = payShuffled[0]
        val remaining = buildList {
            for (i in 1 until payCount) add(payShuffled[i % payShuffled.size])
            for (i in 0 until changeCount) add(changeShuffled[i % changeShuffled.size])
            for (i in 0 until twoCount) add(twoShuffled[i % twoShuffled.size])
        }.shuffled(random)

        return listOf(firstRound) + remaining
    }
}

private val rupeeDenominations = listOf(
    RupeeDenomination(1, isCoin = true, imageRes = R.drawable.rupee_coin_1, labelRes = R.string.money_coin_1, rimColor = Color(0xFF78909C)),
    RupeeDenomination(2, isCoin = true, imageRes = R.drawable.rupee_coin_2, labelRes = R.string.money_coin_2, rimColor = Color(0xFF78909C)),
    RupeeDenomination(5, isCoin = true, imageRes = R.drawable.rupee_coin_5, labelRes = R.string.money_coin_5, rimColor = Color(0xFFF9A825)),
    RupeeDenomination(10, isCoin = true, imageRes = R.drawable.rupee_coin_10, labelRes = R.string.money_coin_10, rimColor = Color(0xFFD4A017)),
    RupeeDenomination(10, isCoin = false, imageRes = R.drawable.rupee_note_10, labelRes = R.string.money_note_10, rimColor = Color(0xFF6D4C41)),
    RupeeDenomination(20, isCoin = false, imageRes = R.drawable.rupee_note_20, labelRes = R.string.money_note_20, rimColor = Color(0xFF9E9D24)),
    RupeeDenomination(50, isCoin = false, imageRes = R.drawable.rupee_note_50, labelRes = R.string.money_note_50, rimColor = Color(0xFF0288D1)),
    RupeeDenomination(100, isCoin = false, imageRes = R.drawable.rupee_note_100, labelRes = R.string.money_note_100, rimColor = Color(0xFF7E57C2))
)

@Composable
fun IndianMoneyScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isShopMode by remember { mutableStateOf(false) }
    var replayShopSpeech by remember { mutableStateOf<(() -> Unit)?>(null) }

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
                    ModeTabPill(
                        label = stringResource(R.string.money_learn_tab),
                        selected = !isShopMode,
                        activeColor = Color(0xFF2E7D32),
                        onClick = {
                            SoundEffects.playTap(context)
                            isShopMode = false
                        }
                    )
                    ModeTabPill(
                        label = stringResource(R.string.money_shop_tab),
                        selected = isShopMode,
                        activeColor = Color(0xFFEF6C00),
                        onClick = {
                            SoundEffects.playTap(context)
                            isShopMode = true
                        }
                    )
                }
            }
        },
        endContent = {
            if (isShopMode) {
                TwinkleSpeakerButton(
                    onClick = {
                        SoundEffects.playTap(context)
                        replayShopSpeech?.invoke()
                    }
                )
            }
        }
    ) {
        // TODO(post-freeze): switching to the Learn tab and back restarts the game and drops score/progress,
        //  because the game state is `remember`ed inside this child composable, which leaves composition on
        //  tab switch. Fix: hoist the game state above the tab switch (or use rememberSaveable/a ViewModel).
        //  Deferred by decision during the v1.2 feature freeze. Same issue in TrafficSafetyScreen and EmotionsScreen.
        if (!isShopMode) {
            MoneyLearnContent(modifier = Modifier.fillMaxSize())
        } else {
            MoneyShopGameContent(
                onExit = { navController.safePopBackStack() },
                onReplayActionChanged = { replayShopSpeech = it },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ModeTabPill(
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
private fun MoneyLearnContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val coins = remember { rupeeDenominations.filter { it.isCoin } }
    val notes = remember { rupeeDenominations.filter { !it.isCoin } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            coins.forEach { denom ->
                DenominationCard(
                    denom = denom,
                    showFullName = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { SpeechHelper.speakRes(context, denom.labelRes) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            notes.forEach { denom ->
                DenominationCard(
                    denom = denom,
                    showFullName = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { SpeechHelper.speakRes(context, denom.labelRes) }
                )
            }
        }
    }
}

private fun defaultPromptResFor(type: ShopQuestionType): Int = when (type) {
    ShopQuestionType.PAY_SINGLE -> R.string.money_tap_to_pay
    ShopQuestionType.BUY_TWO -> R.string.money_tap_for_total
    ShopQuestionType.GET_CHANGE -> R.string.money_tap_for_change
}

private fun speakShopQuestion(context: Context, question: ShopItemQuestion) {
    when (question.type) {
        ShopQuestionType.PAY_SINGLE -> SpeechHelper.speakRes(
            context,
            R.string.money_pay_speak_format,
            context.getString(question.itemNameRes),
            question.targetRupees,
            voiceKeyOverride = question.voiceKey
        )
        ShopQuestionType.BUY_TWO -> SpeechHelper.speakRes(
            context,
            R.string.money_two_items_speak_format,
            context.getString(question.itemNameRes),
            question.priceRupees,
            context.getString(question.secondItemNameRes ?: question.itemNameRes),
            question.secondPriceRupees,
            voiceKeyOverride = question.voiceKey
        )
        ShopQuestionType.GET_CHANGE -> SpeechHelper.speakRes(
            context,
            R.string.money_change_speak_format,
            context.getString(question.itemNameRes),
            question.priceRupees,
            question.givenRupees,
            voiceKeyOverride = question.voiceKey
        )
    }
}

@Composable
private fun MoneyShopGameContent(
    onExit: () -> Unit,
    onReplayActionChanged: (() -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val game = remember { IndianMoneyShopGame() }
    var rounds by remember { mutableStateOf(game.generateRounds(INDIAN_MONEY_ROUNDS)) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var paidAmount by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var hadMistake by remember { mutableStateOf(false) }
    var roundSolved by remember { mutableStateOf(false) }
    var feedbackRes by remember {
        mutableIntStateOf(defaultPromptResFor(rounds.firstOrNull()?.type ?: ShopQuestionType.PAY_SINGLE))
    }
    var showCelebration by remember { mutableStateOf(false) }
    val addedValues = remember { mutableStateListOf<Int>() }

    val currentRound = rounds.getOrNull(roundIndex)

    fun startNewGame() {
        val freshRounds = game.generateRounds(INDIAN_MONEY_ROUNDS)
        rounds = freshRounds
        roundIndex = 0
        paidAmount = 0
        score = 0
        hadMistake = false
        roundSolved = false
        feedbackRes = defaultPromptResFor(freshRounds.firstOrNull()?.type ?: ShopQuestionType.PAY_SINGLE)
        addedValues.clear()
        showCelebration = false
    }

    LaunchedEffect(roundIndex, rounds) {
        val round = rounds.getOrNull(roundIndex) ?: return@LaunchedEffect
        onReplayActionChanged { speakShopQuestion(context, round) }
        speakShopQuestion(context, round)
    }

    if (showCelebration) {
        QuizCelebrationDialog(
            score = score,
            totalQuestions = INDIAN_MONEY_ROUNDS,
            onPlayAgain = { startNewGame() },
            onDone = onExit
        )
    }

    if (currentRound == null) return

    val target = currentRound.targetRupees
    val isOverpaid = paidAmount > target

    val badgePair: Pair<Int, Color> = when (currentRound.type) {
        ShopQuestionType.PAY_SINGLE -> R.string.money_mode_pay_badge to Color(0xFF2E7D32)
        ShopQuestionType.BUY_TWO -> R.string.money_mode_two_badge to Color(0xFF00796B)
        ShopQuestionType.GET_CHANGE -> R.string.money_mode_change_badge to Color(0xFF1565C0)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Shop Counter Card
        Card(
            modifier = Modifier
                .weight(0.40f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: Progress, Question-Type Badge & Score
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.question_progress_format, roundIndex + 1, INDIAN_MONEY_ROUNDS),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF455A64)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgePair.second
                    ) {
                        Text(
                            text = stringResource(badgePair.first),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "★ $score",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF57F17)
                    )
                }

                // Row 2: Visual Story Area (tappable to replay spoken prompt)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            SoundEffects.playTap(context)
                            speakShopQuestion(context, currentRound)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when (currentRound.type) {
                        ShopQuestionType.PAY_SINGLE -> {
                            Image(
                                painter = painterResource(id = currentRound.itemImageRes),
                                contentDescription = stringResource(currentRound.itemNameRes),
                                modifier = Modifier
                                    .fillMaxHeight(0.86f)
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }

                        ShopQuestionType.BUY_TWO -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = currentRound.itemImageRes),
                                            contentDescription = stringResource(currentRound.itemNameRes),
                                            modifier = Modifier.size(44.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                        Text(
                                            text = "₹${currentRound.priceRupees}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF00695C),
                                            maxLines = 1
                                        )
                                    }
                                }

                                Text(
                                    text = "+",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF00796B)
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(
                                                id = currentRound.secondItemImageRes ?: currentRound.itemImageRes
                                            ),
                                            contentDescription = stringResource(
                                                currentRound.secondItemNameRes ?: currentRound.itemNameRes
                                            ),
                                            modifier = Modifier.size(44.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                        Text(
                                            text = "₹${currentRound.secondPriceRupees}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF00695C),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        ShopQuestionType.GET_CHANGE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFFFF3E0),
                                    border = BorderStroke(1.dp, Color(0xFFFFCC80)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = currentRound.itemImageRes),
                                            contentDescription = stringResource(currentRound.itemNameRes),
                                            modifier = Modifier.size(42.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                        Text(
                                            text = stringResource(R.string.money_price_tag_format, currentRound.priceRupees),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFE65100),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Text(
                                    text = "→",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF546E7A)
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFE3F2FD),
                                    border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(
                                                id = currentRound.givenNoteImageRes ?: R.drawable.rupee_note_50
                                            ),
                                            contentDescription = stringResource(
                                                R.string.money_you_gave_format,
                                                currentRound.givenRupees
                                            ),
                                            modifier = Modifier
                                                .height(38.dp)
                                                .width(68.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            contentScale = ContentScale.Fit
                                        )
                                        Text(
                                            text = stringResource(R.string.money_you_gave_format, currentRound.givenRupees),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF0D47A1),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Row 3: Goal Prompt Pill (never reveals target before solving on BUY_TWO or GET_CHANGE!)
                val promptBg = when {
                    roundSolved -> Color(0xFFE8F5E9)
                    currentRound.type == ShopQuestionType.PAY_SINGLE -> Color(0xFFE8F5E9)
                    currentRound.type == ShopQuestionType.BUY_TWO -> Color(0xFFE0F2F1)
                    else -> Color(0xFFE3F2FD)
                }
                val promptTextColor = when {
                    roundSolved -> Color(0xFF1B5E20)
                    currentRound.type == ShopQuestionType.PAY_SINGLE -> Color(0xFF1B5E20)
                    currentRound.type == ShopQuestionType.BUY_TWO -> Color(0xFF00695C)
                    else -> Color(0xFF0D47A1)
                }
                val promptText = when (currentRound.type) {
                    ShopQuestionType.PAY_SINGLE -> stringResource(R.string.money_pay_format, target)
                    ShopQuestionType.BUY_TWO -> if (roundSolved) {
                        stringResource(R.string.money_total_solved_format, target)
                    } else {
                        stringResource(
                            R.string.money_total_prompt_format,
                            currentRound.priceRupees,
                            currentRound.secondPriceRupees
                        )
                    }
                    ShopQuestionType.GET_CHANGE -> if (roundSolved) {
                        stringResource(R.string.money_change_solved_format, target)
                    } else {
                        stringResource(R.string.money_change_prompt_short)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = promptBg,
                    modifier = Modifier.clickable {
                        SoundEffects.playTap(context)
                        speakShopQuestion(context, currentRound)
                    }
                ) {
                    Text(
                        text = promptText,
                        fontSize = if (currentRound.type == ShopQuestionType.BUY_TWO && !roundSolved) 16.sp else 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = promptTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                // Row 4: Selected Amount & Feedback
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (currentRound.type == ShopQuestionType.GET_CHANGE) {
                            stringResource(R.string.money_back_selected_format, paidAmount)
                        } else {
                            stringResource(R.string.money_paid_format, paidAmount)
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            roundSolved -> Color(0xFF2E7D32)
                            isOverpaid -> Color(0xFFC62828)
                            else -> Color(0xFF37474F)
                        }
                    )
                    val feedbackText = if (roundSolved && currentRound.type == ShopQuestionType.GET_CHANGE) {
                        stringResource(R.string.money_change_great_format, target)
                    } else {
                        stringResource(feedbackRes)
                    }
                    Text(
                        text = feedbackText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            roundSolved -> Color(0xFF2E7D32)
                            isOverpaid -> Color(0xFFC62828)
                            else -> Color(0xFF546E7A)
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Row 5: Undo & Clear Action Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (!roundSolved && addedValues.isNotEmpty()) {
                                SoundEffects.playTap(context)
                                val last = addedValues.removeAt(addedValues.lastIndex)
                                paidAmount = (paidAmount - last).coerceAtLeast(0)
                                feedbackRes = if (paidAmount > target) {
                                    R.string.money_too_much
                                } else {
                                    defaultPromptResFor(currentRound.type)
                                }
                            }
                        },
                        enabled = addedValues.isNotEmpty() && !roundSolved,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF546E7A)),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = stringResource(R.string.money_undo_tray),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            if (!roundSolved) {
                                SoundEffects.playTap(context)
                                paidAmount = 0
                                addedValues.clear()
                                feedbackRes = defaultPromptResFor(currentRound.type)
                            }
                        },
                        enabled = paidAmount > 0 && !roundSolved,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOverpaid) Color(0xFFC62828) else Color(0xFF78909C)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = stringResource(R.string.money_clear_tray),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Right Denominations Grid (4 Coins on top, 4 Notes on bottom)
        Column(
            modifier = Modifier
                .weight(0.60f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val coins = remember { rupeeDenominations.filter { it.isCoin } }
            val notes = remember { rupeeDenominations.filter { !it.isCoin } }

            fun onPickDenomination(denom: RupeeDenomination) {
                if (roundSolved) return
                val nextPaid = paidAmount + denom.value
                paidAmount = nextPaid
                addedValues.add(denom.value)

                when {
                    nextPaid == target -> {
                        roundSolved = true
                        feedbackRes = R.string.money_exact_great
                        if (!hadMistake) score++
                        SoundEffects.playSuccess(context)
                        if (currentRound.type == ShopQuestionType.GET_CHANGE) {
                            SpeechHelper.speakRes(
                                context,
                                R.string.money_change_great_format,
                                target,
                                voiceKeyOverride = "money_change_great_$target"
                            )
                        } else {
                            SpeechHelper.speakRes(context, R.string.money_exact_great)
                        }
                        val nextDelayMs = if (currentRound.type == ShopQuestionType.GET_CHANGE) 1350L else 1150L
                        scope.launch {
                            delay(nextDelayMs)
                            if (roundIndex < INDIAN_MONEY_ROUNDS - 1) {
                                val nextIndex = roundIndex + 1
                                roundIndex = nextIndex
                                paidAmount = 0
                                addedValues.clear()
                                hadMistake = false
                                roundSolved = false
                                feedbackRes = defaultPromptResFor(
                                    rounds.getOrNull(nextIndex)?.type ?: ShopQuestionType.PAY_SINGLE
                                )
                            } else {
                                showCelebration = true
                            }
                        }
                    }

                    nextPaid > target -> {
                        hadMistake = true
                        feedbackRes = R.string.money_too_much
                        SoundEffects.playGentleTryAgain(context)
                        SpeechHelper.speakRes(context, R.string.money_too_much)
                    }

                    else -> {
                        SoundEffects.playPop(context)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                coins.forEach { denom ->
                    DenominationCard(
                        denom = denom,
                        showFullName = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onPickDenomination(denom) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                notes.forEach { denom ->
                    DenominationCard(
                        denom = denom,
                        showFullName = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onPickDenomination(denom) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DenominationCard(
    denom: RupeeDenomination,
    showFullName: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Card(
        modifier = modifier
            .scale(scale.value)
            .clickable {
                scope.launch {
                    scale.snapTo(1.06f)
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                onClick()
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(2.dp, denom.rimColor.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (denom.isCoin) {
                    val coinScale = when (denom.value) {
                        1 -> 0.84f
                        2 -> 0.90f
                        5 -> 0.88f
                        else -> 0.98f
                    }
                    Image(
                        painter = painterResource(id = denom.imageRes),
                        contentDescription = stringResource(denom.labelRes),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxHeight(coinScale)
                    )
                } else {
                    Image(
                        painter = painterResource(id = denom.imageRes),
                        contentDescription = stringResource(denom.labelRes),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            TwinkleAutoFitText(
                text = if (showFullName) stringResource(denom.labelRes) else "₹${denom.value}",
                maxFontSize = 14.sp,
                singleLineMinFontSize = 11.sp,
                minFontSize = 9.5.sp,
                fontWeight = if (showFullName) FontWeight.Bold else FontWeight.ExtraBold,
                color = Color(0xFF263238),
                maxLines = if (showFullName) 2 else 1,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
