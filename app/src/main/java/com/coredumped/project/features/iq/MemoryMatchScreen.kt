package com.coredumped.project.features.iq

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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

private data class MemoryItemTemplate(
    @DrawableRes val imageRes: Int,
    @StringRes val labelRes: Int
)

data class MemoryCardTile(
    val uid: Int,
    val pairId: Int,
    @DrawableRes val imageRes: Int,
    @StringRes val labelRes: Int,
    val isFlipped: Boolean = false,
    val isMatched: Boolean = false
)

class MemoryMatchGame(private val random: Random = Random.Default) {
    private val pool = listOf(
        MemoryItemTemplate(R.drawable.apple, R.string.flashcards_apple),
        MemoryItemTemplate(R.drawable.banana, R.string.flashcards_banana),
        MemoryItemTemplate(R.drawable.mango, R.string.flashcards_mango),
        MemoryItemTemplate(R.drawable.orange, R.string.flashcards_orange),
        MemoryItemTemplate(R.drawable.lion, R.string.flashcards_lion),
        MemoryItemTemplate(R.drawable.tiger, R.string.flashcards_tiger),
        MemoryItemTemplate(R.drawable.elephant, R.string.flashcards_elephant),
        MemoryItemTemplate(R.drawable.dog, R.string.flashcards_dog),
        MemoryItemTemplate(R.drawable.cat, R.string.flashcards_cat),
        MemoryItemTemplate(R.drawable.car, R.string.flashcards_car),
        MemoryItemTemplate(R.drawable.bus, R.string.flashcards_bus),
        MemoryItemTemplate(R.drawable.train, R.string.flashcards_train),
        MemoryItemTemplate(R.drawable.pencil, R.string.flashcards_pencil),
        MemoryItemTemplate(R.drawable.notebook, R.string.flashcards_notebook)
    )

    fun createDeck(pairCount: Int): List<MemoryCardTile> {
        val chosen = pool.shuffled(random).take(pairCount.coerceIn(2, pool.size))
        var nextUid = 0
        val unshuffled = chosen.flatMapIndexed { pairIdx, item ->
            listOf(
                MemoryCardTile(nextUid++, pairIdx, item.imageRes, item.labelRes),
                MemoryCardTile(nextUid++, pairIdx, item.imageRes, item.labelRes)
            )
        }
        return unshuffled.shuffled(random)
    }
}

private val memoryStagePairCounts = listOf(3, 4)

@Composable
fun MemoryMatchScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val game = remember { MemoryMatchGame() }

    var stageIndex by remember { mutableIntStateOf(0) }
    var cards by remember { mutableStateOf(game.createDeck(memoryStagePairCounts[0])) }
    var firstFlippedIndex by remember { mutableStateOf<Int?>(null) }
    var isCheckingMismatch by remember { mutableStateOf(false) }
    var totalMoves by remember { mutableIntStateOf(0) }
    var showCelebration by remember { mutableStateOf(false) }

    val totalPairsAllStages = remember { memoryStagePairCounts.sum() }
    val targetPairsThisStage = memoryStagePairCounts[stageIndex]
    val matchedPairsThisStage = cards.count { it.isMatched } / 2

    fun restartAll() {
        stageIndex = 0
        cards = game.createDeck(memoryStagePairCounts[0])
        firstFlippedIndex = null
        isCheckingMismatch = false
        totalMoves = 0
        showCelebration = false
    }

    LaunchedEffect(Unit) {
        SpeechHelper.speakRes(context, R.string.memory_prompt)
    }

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    val earnedStars = remember(showCelebration, totalMoves) {
        val extraMoves = (totalMoves - totalPairsAllStages).coerceAtLeast(0)
        (totalPairsAllStages - (extraMoves / 3)).coerceIn(4, totalPairsAllStages)
    }

    if (showCelebration) {
        QuizCelebrationDialog(
            score = earnedStars,
            totalQuestions = totalPairsAllStages,
            onPlayAgain = { restartAll() },
            onDone = { navController.popBackStack() }
        )
    }

    fun onTapCard(index: Int) {
        if (isCheckingMismatch) return
        val tapped = cards.getOrNull(index) ?: return
        if (tapped.isMatched || tapped.isFlipped) return

        SoundEffects.playFlip(context)
        val flippedList = cards.mapIndexed { i, tile ->
            if (i == index) tile.copy(isFlipped = true) else tile
        }
        cards = flippedList

        val previousIdx = firstFlippedIndex
        if (previousIdx == null) {
            firstFlippedIndex = index
            return
        }

        totalMoves++
        val previousTile = flippedList[previousIdx]
        if (previousTile.pairId == tapped.pairId) {
            firstFlippedIndex = null
            val matchedList = flippedList.mapIndexed { i, tile ->
                if (i == index || i == previousIdx) tile.copy(isMatched = true) else tile
            }
            cards = matchedList
            SoundEffects.playSuccess(context)
            SpeechHelper.speakRes(context, tapped.labelRes)

            val allMatched = matchedList.all { it.isMatched }
            if (allMatched) {
                scope.launch {
                    delay(1000)
                    if (stageIndex < memoryStagePairCounts.lastIndex) {
                        stageIndex++
                        cards = game.createDeck(memoryStagePairCounts[stageIndex])
                        firstFlippedIndex = null
                    } else {
                        val finalStars = (totalPairsAllStages - ((totalMoves - totalPairsAllStages).coerceAtLeast(0) / 3))
                            .coerceIn(4, totalPairsAllStages)
                        ProgressTracker.recordSession(
                            context,
                            ProgressModules.MEMORY_MATCH,
                            finalStars,
                            totalPairsAllStages
                        )
                        showCelebration = true
                    }
                }
            }
        } else {
            isCheckingMismatch = true
            SoundEffects.playGentleTryAgain(context)
            scope.launch {
                delay(750)
                cards = cards.mapIndexed { i, tile ->
                    if (i == index || i == previousIdx) tile.copy(isFlipped = false) else tile
                }
                firstFlippedIndex = null
                isCheckingMismatch = false
            }
        }
    }

    TwinkleActivityScaffold(
        onBack = {
            SpeechHelper.stop()
            navController.popBackStack()
        },
        centerContent = {
            TwinkleQuizProgressPill(
                progressText = stringResource(R.string.iq_memory_match_title),
                scoreText = stringResource(R.string.memory_pairs_found_format, matchedPairsThisStage, targetPairsThisStage)
            )
        },
        endContent = {
            TwinkleSpeakerButton(onClick = { SpeechHelper.speakRes(context, R.string.memory_prompt) })
        }
    ) {
        // 2-row card grid cleanly filling landscape area
        val columnsPerRow = targetPairsThisStage
        val rows = cards.chunked(columnsPerRow)
        Column(
            modifier = Modifier
                .fillMaxWidth(if (columnsPerRow == 3) 0.78f else 0.92f)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            rows.forEachIndexed { rIdx, rowTiles ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    rowTiles.forEachIndexed { cIdx, tile ->
                        val absoluteIndex = rIdx * columnsPerRow + cIdx
                        MemoryTileView(
                            tile = tile,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { onTapCard(absoluteIndex) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryTileView(
    tile: MemoryCardTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val revealed = tile.isFlipped || tile.isMatched
    val flipProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "card_flip"
    )
    val matchScale = remember { Animatable(1f) }
    LaunchedEffect(tile.isMatched) {
        if (tile.isMatched) {
            matchScale.snapTo(1.08f)
            matchScale.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    Card(
        modifier = modifier
            .scale(matchScale.value)
            .graphicsLayer {
                scaleX = kotlin.math.abs(flipProgress - 0.5f) * 2f
            }
            .clickable(enabled = !revealed, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (flipProgress >= 0.5f) Color.White else Color(0xFF5E35B1)
        ),
        border = when {
            tile.isMatched -> BorderStroke(4.dp, Color(0xFF43A047))
            flipProgress >= 0.5f -> BorderStroke(2.dp, Color(0xFFD1C4E9))
            else -> BorderStroke(3.dp, Color(0xFFB39DDB))
        },
        elevation = CardDefaults.cardElevation(if (tile.isMatched) 2.dp else 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (flipProgress >= 0.5f) {
                Image(
                    painter = painterResource(id = tile.imageRes),
                    contentDescription = stringResource(tile.labelRes),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}
