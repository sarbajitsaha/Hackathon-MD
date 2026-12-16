package com.coredumped.project.features.learning

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import com.coredumped.project.common.utils.ProgressModules
import com.coredumped.project.common.utils.ProgressTracker
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

const val INDIAN_MONEY_ROUNDS = 8

data class RupeeDenomination(
    val value: Int,
    val isCoin: Boolean,
    @DrawableRes val imageRes: Int,
    @StringRes val labelRes: Int,
    val rimColor: Color
)

data class ShopItemQuestion(
    @StringRes val itemNameRes: Int,
    @DrawableRes val itemImageRes: Int,
    val targetRupees: Int
)

class IndianMoneyShopGame(private val random: Random = Random.Default) {
    private val catalog = listOf(
        ShopItemQuestion(R.string.flashcards_eraser, R.drawable.eraser, 5),
        ShopItemQuestion(R.string.flashcards_pencil, R.drawable.pencil, 7),
        ShopItemQuestion(R.string.flashcards_banana, R.drawable.banana, 10),
        ShopItemQuestion(R.string.flashcards_orange, R.drawable.orange, 12),
        ShopItemQuestion(R.string.flashcards_mango, R.drawable.mango, 15),
        ShopItemQuestion(R.string.flashcards_apple, R.drawable.apple, 20),
        ShopItemQuestion(R.string.flashcards_sharpener, R.drawable.sharpener, 25),
        ShopItemQuestion(R.string.flashcards_carrot, R.drawable.carrot, 30),
        ShopItemQuestion(R.string.flashcards_notebook, R.drawable.notebook, 50),
        ShopItemQuestion(R.string.flashcards_scissors, R.drawable.scissors, 60),
        ShopItemQuestion(R.string.flashcards_scale, R.drawable.scale, 15)
    )

    fun generateRounds(count: Int = INDIAN_MONEY_ROUNDS): List<ShopItemQuestion> {
        val shuffled = catalog.shuffled(random)
        return List(count) { idx -> shuffled[idx % shuffled.size] }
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
        }
    ) {
        if (!isShopMode) {
            MoneyLearnContent(modifier = Modifier.fillMaxSize())
        } else {
            MoneyShopGameContent(
                modifier = Modifier.fillMaxSize(),
                onExit = { navController.popBackStack() }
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

@Composable
private fun MoneyShopGameContent(
    modifier: Modifier = Modifier,
    onExit: () -> Unit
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
    var feedbackRes by remember { mutableIntStateOf(R.string.money_tap_to_pay) }
    var showCelebration by remember { mutableStateOf(false) }
    val addedValues = remember { mutableStateListOf<Int>() }

    val currentRound = rounds.getOrNull(roundIndex)

    fun startNewGame() {
        rounds = game.generateRounds(INDIAN_MONEY_ROUNDS)
        roundIndex = 0
        paidAmount = 0
        score = 0
        hadMistake = false
        roundSolved = false
        feedbackRes = R.string.money_tap_to_pay
        addedValues.clear()
        showCelebration = false
    }

    LaunchedEffect(roundIndex, rounds) {
        val target = rounds.getOrNull(roundIndex)?.targetRupees ?: return@LaunchedEffect
        SpeechHelper.speakRes(context, R.string.money_pay_format, target)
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Shop Counter Card
        Card(
            modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.question_progress_format, roundIndex + 1, INDIAN_MONEY_ROUNDS),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF455A64)
                    )
                    Text(
                        text = "★ $score",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF57F17)
                    )
                }

                Image(
                    painter = painterResource(id = currentRound.itemImageRes),
                    contentDescription = stringResource(currentRound.itemNameRes),
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFE8F5E9)
                ) {
                    Text(
                        text = stringResource(R.string.money_pay_format, target),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1B5E20),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.money_paid_format, paidAmount),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            roundSolved -> Color(0xFF2E7D32)
                            isOverpaid -> Color(0xFFC62828)
                            else -> Color(0xFF37474F)
                        }
                    )
                    Text(
                        text = stringResource(feedbackRes),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            roundSolved -> Color(0xFF2E7D32)
                            isOverpaid -> Color(0xFFC62828)
                            else -> Color(0xFF546E7A)
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }

                Button(
                    onClick = {
                        if (!roundSolved) {
                            SoundEffects.playTap(context)
                            paidAmount = 0
                            addedValues.clear()
                            feedbackRes = R.string.money_tap_to_pay
                        }
                    },
                    enabled = paidAmount > 0 && !roundSolved,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOverpaid) Color(0xFFC62828) else Color(0xFF78909C)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.money_clear_tray),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        // Right Denominations Grid (4 Coins on top, 4 Notes on bottom)
        Column(
            modifier = Modifier
                .weight(0.62f)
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
                        SpeechHelper.speakRes(context, R.string.money_exact_great)
                        scope.launch {
                            delay(1150)
                            if (roundIndex < INDIAN_MONEY_ROUNDS - 1) {
                                roundIndex++
                                paidAmount = 0
                                addedValues.clear()
                                hadMistake = false
                                roundSolved = false
                                feedbackRes = R.string.money_tap_to_pay
                            } else {
                                ProgressTracker.recordSession(
                                    context,
                                    ProgressModules.INDIAN_MONEY,
                                    score,
                                    INDIAN_MONEY_ROUNDS
                                )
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
            Text(
                text = if (showFullName) stringResource(denom.labelRes) else "₹${denom.value}",
                fontSize = 14.sp,
                fontWeight = if (showFullName) FontWeight.Bold else FontWeight.ExtraBold,
                color = Color(0xFF263238),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
