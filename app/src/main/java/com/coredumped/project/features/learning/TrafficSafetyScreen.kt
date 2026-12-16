package com.coredumped.project.features.learning

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.coredumped.project.common.components.TwinkleSpeakerButton
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random
import com.coredumped.project.navigation.safePopBackStack

const val TRAFFIC_ROUNDS = 8

enum class TrafficSignalType(@StringRes val labelRes: Int) {
    CAR_SIGNAL(R.string.traffic_type_car),
    HUMAN_SIGNAL(R.string.traffic_type_human)
}

enum class TrafficCrossingPhase {
    WAITING_DO_NOT_CROSS,
    LOOK_LEFT,
    LOOK_RIGHT,
    CROSSING,
    ARRIVED;

    fun effectiveWalkProgress(rawAnimValue: Float): Float = when (this) {
        WAITING_DO_NOT_CROSS, LOOK_LEFT, LOOK_RIGHT -> 0f
        CROSSING -> rawAnimValue.coerceIn(0f, 1f)
        ARRIVED -> 1f
    }
}

enum class TrafficSignalState(
    val signalType: TrafficSignalType,
    @StringRes val titleRes: Int,
    @StringRes val speakRes: Int,
    @StringRes val wrongAnswerFeedbackRes: Int,
    @DrawableRes val postImageRes: Int,
    val activeColor: Color,
    val carsStopped: Boolean,
    val safeToCross: Boolean,
    val carSpeedMultiplier: Float
) {
    CAR_RED(
        signalType = TrafficSignalType.CAR_SIGNAL,
        titleRes = R.string.traffic_car_red_title,
        speakRes = R.string.traffic_car_red_speak,
        wrongAnswerFeedbackRes = R.string.traffic_wrong_car_red,
        postImageRes = R.drawable.traffic_post_car_red,
        activeColor = Color(0xFFE53935),
        carsStopped = true,
        safeToCross = true,
        carSpeedMultiplier = 0f
    ),
    CAR_YELLOW(
        signalType = TrafficSignalType.CAR_SIGNAL,
        titleRes = R.string.traffic_car_yellow_title,
        speakRes = R.string.traffic_car_yellow_speak,
        wrongAnswerFeedbackRes = R.string.traffic_wrong_car_yellow,
        postImageRes = R.drawable.traffic_post_car_yellow,
        activeColor = Color(0xFFFFB300),
        carsStopped = false,
        safeToCross = false,
        carSpeedMultiplier = 1.65f
    ),
    CAR_GREEN(
        signalType = TrafficSignalType.CAR_SIGNAL,
        titleRes = R.string.traffic_car_green_title,
        speakRes = R.string.traffic_car_green_speak,
        wrongAnswerFeedbackRes = R.string.traffic_wrong_car_green,
        postImageRes = R.drawable.traffic_post_car_green,
        activeColor = Color(0xFF43A047),
        carsStopped = false,
        safeToCross = false,
        carSpeedMultiplier = 1.0f
    ),
    HUMAN_RED(
        signalType = TrafficSignalType.HUMAN_SIGNAL,
        titleRes = R.string.traffic_human_red_title,
        speakRes = R.string.traffic_human_red_speak,
        wrongAnswerFeedbackRes = R.string.traffic_wrong_human_red,
        postImageRes = R.drawable.traffic_post_human_red,
        activeColor = Color(0xFFE53935),
        carsStopped = false,
        safeToCross = false,
        carSpeedMultiplier = 1.0f
    ),
    HUMAN_GREEN(
        signalType = TrafficSignalType.HUMAN_SIGNAL,
        titleRes = R.string.traffic_human_green_title,
        speakRes = R.string.traffic_human_green_speak,
        wrongAnswerFeedbackRes = R.string.traffic_wrong_human_green,
        postImageRes = R.drawable.traffic_post_human_green,
        activeColor = Color(0xFF43A047),
        carsStopped = true,
        safeToCross = true,
        carSpeedMultiplier = 0f
    );

    fun initialCrossingPhase(shouldCross: Boolean): TrafficCrossingPhase =
        if (safeToCross && shouldCross) {
            TrafficCrossingPhase.LOOK_LEFT
        } else {
            TrafficCrossingPhase.WAITING_DO_NOT_CROSS
        }

    companion object {
        fun statesFor(type: TrafficSignalType): List<TrafficSignalState> =
            entries.filter { it.signalType == type }
    }
}

class TrafficSafetyGame(private val random: Random = Random.Default) {
    fun generateQuizRounds(): List<TrafficSignalState> {
        return listOf(
            TrafficSignalState.CAR_RED,
            TrafficSignalState.CAR_RED,
            TrafficSignalState.CAR_YELLOW,
            TrafficSignalState.CAR_GREEN,
            TrafficSignalState.CAR_GREEN,
            TrafficSignalState.HUMAN_RED,
            TrafficSignalState.HUMAN_GREEN,
            TrafficSignalState.HUMAN_GREEN
        ).shuffled(random)
    }
}

@Composable
fun TrafficSafetyScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isQuizMode by remember { mutableStateOf(false) }
    var selectedSignalType by remember { mutableStateOf(TrafficSignalType.CAR_SIGNAL) }
    var activeLearnState by remember { mutableStateOf(TrafficSignalState.CAR_RED) }
    var learnTriggerNonce by remember { mutableIntStateOf(0) }
    var quizReplayMessageRes by remember { mutableIntStateOf(R.string.traffic_cross_prompt) }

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

    fun switchSignalType(type: TrafficSignalType) {
        if (selectedSignalType == type) return
        selectedSignalType = type
        val nextState = if (type == TrafficSignalType.CAR_SIGNAL) {
            TrafficSignalState.CAR_RED
        } else {
            TrafficSignalState.HUMAN_RED
        }
        activeLearnState = nextState
        learnTriggerNonce++
        SoundEffects.playTap(context)
        SpeechHelper.speakRes(context, nextState.speakRes)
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
        },
        endContent = {
            if (!isQuizMode) {
                SignalTypeSwitcher(
                    selectedType = selectedSignalType,
                    onSelectType = { switchSignalType(it) }
                )
            } else {
                TwinkleSpeakerButton(
                    onClick = {
                        SoundEffects.playTap(context)
                        SpeechHelper.speakRes(context, quizReplayMessageRes)
                    }
                )
            }
        }
    ) {
        // TODO(post-freeze): switching to the Learn tab and back restarts the game and drops score/progress,
        //  because the game state is `remember`ed inside this child composable, which leaves composition on
        //  tab switch. Fix: hoist the game state above the tab switch (or use rememberSaveable/a ViewModel).
        //  Deferred by decision during the v1.2 feature freeze. Same issue in IndianMoneyScreen and EmotionsScreen.
        if (!isQuizMode) {
            TrafficLearnMode(
                selectedSignalType = selectedSignalType,
                activeState = activeLearnState,
                sceneResetKey = learnTriggerNonce,
                onSelectState = { next ->
                    activeLearnState = next
                    learnTriggerNonce++
                    SoundEffects.playTap(context)
                    SpeechHelper.speakRes(context, next.speakRes)
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            TrafficQuizMode(
                modifier = Modifier.fillMaxSize(),
                onMessageResChanged = { quizReplayMessageRes = it },
                onExit = { navController.safePopBackStack() }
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
            .padding(horizontal = 20.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) Color.White else Color(0xFF455A64)
        )
    }
}

@Composable
private fun SignalTypeSwitcher(
    selectedType: TrafficSignalType,
    onSelectType: (TrafficSignalType) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrafficSignalType.entries.forEach { type ->
                val selected = type == selectedType
                val activeColor = if (type == TrafficSignalType.CAR_SIGNAL) {
                    Color(0xFF1565C0)
                } else {
                    Color(0xFF00796B)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) activeColor else Color.Transparent)
                        .clickable { onSelectType(type) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    SignalTypeGlyph(
                        type = type,
                        tint = if (selected) Color.White else activeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(type.labelRes),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (selected) Color.White else Color(0xFF334155)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrafficLearnMode(
    selectedSignalType: TrafficSignalType,
    activeState: TrafficSignalState,
    sceneResetKey: Int,
    onSelectState: (TrafficSignalState) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        SpeechHelper.speakRes(context, activeState.speakRes)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Real Kolkata Traffic Signal Post photo with interactive lamp tap zones
        KolkataTrafficPostCard(
            state = activeState,
            onSelectState = onSelectState,
            modifier = Modifier
                .weight(0.25f)
                .fillMaxHeight()
        )

        // Center: Realistic Kolkata Zebra Crossing & Road Model
        Column(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                KolkataRoadCrossingScene(
                    state = activeState,
                    pedestrianCrossing = activeState.safeToCross,
                    sceneResetKey = sceneResetKey,
                    showDoNotCrossBarrier = !activeState.safeToCross,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Safety action banner colored by CROSS (green) vs WAIT (red/orange), with signal color indicator
            val safetyBg = if (activeState.safeToCross) Color(0xFF2E7D32) else Color(0xFFC62828)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = safetyBg,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        SoundEffects.playTap(context)
                        SpeechHelper.speakRes(context, activeState.speakRes)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(activeState.activeColor)
                            .border(2.dp, Color.White, CircleShape)
                    )
                    Text(
                        text = stringResource(activeState.speakRes),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Right: Tactile Signal Selector Cards (3 for Car Signal, 2 for Human Signal)
        Column(
            modifier = Modifier
                .weight(0.30f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TrafficSignalState.statesFor(selectedSignalType).forEach { stateOption ->
                val selected = stateOption == activeState
                val actionBadgeBg = if (stateOption.safeToCross) Color(0xFF2E7D32) else Color(0xFFC62828)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clickable { onSelectState(stateOption) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) stateOption.activeColor else Color.White
                    ),
                    border = BorderStroke(3.dp, stateOption.activeColor),
                    elevation = CardDefaults.cardElevation(if (selected) 8.dp else 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SignalOptionBadge(
                            state = stateOption,
                            selected = selected,
                            modifier = Modifier.size(40.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(stateOption.titleRes),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selected) Color.White else stateOption.activeColor
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) Color.White.copy(alpha = 0.24f)
                                        else actionBadgeBg.copy(alpha = 0.12f)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (stateOption.safeToCross) R.string.traffic_badge_cross
                                        else R.string.traffic_badge_wait
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (selected) Color.White else actionBadgeBg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrafficQuizMode(
    modifier: Modifier = Modifier,
    onMessageResChanged: (Int) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val game = remember { TrafficSafetyGame(Random.Default) }
    val rounds = remember { mutableStateOf(game.generateQuizRounds()) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var hadMistake by remember { mutableStateOf(false) }
    var isSolved by remember { mutableStateOf(false) }
    var messageRes by remember { mutableIntStateOf(R.string.traffic_cross_prompt) }
    var showCelebration by remember { mutableStateOf(false) }

    val currentState = rounds.value[roundIndex]

    LaunchedEffect(messageRes) {
        onMessageResChanged(messageRes)
    }

    fun restartQuiz() {
        rounds.value = game.generateQuizRounds()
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
        if (choseCross == currentState.safeToCross) {
            isSolved = true
            if (!hadMistake) score++
            messageRes = currentState.speakRes
            SoundEffects.playSuccess(context)
            SpeechHelper.speakRes(context, currentState.speakRes)
            val postSolveDelayMs = if (currentState.safeToCross) 2500L else 1850L
            scope.launch {
                delay(postSolveDelayMs)
                if (roundIndex < TRAFFIC_ROUNDS - 1) {
                    roundIndex++
                    hadMistake = false
                    isSolved = false
                    messageRes = R.string.traffic_cross_prompt
                } else {
                    showCelebration = true
                }
            }
        } else {
            hadMistake = true
            messageRes = currentState.wrongAnswerFeedbackRes
            SoundEffects.playGentleTryAgain(context)
            SpeechHelper.speakRes(context, currentState.wrongAnswerFeedbackRes)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KolkataTrafficPostCard(
            state = currentState,
            onSelectState = null,
            modifier = Modifier
                .weight(0.25f)
                .fillMaxHeight()
        )

        Column(
            modifier = Modifier
                .weight(0.75f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.question_progress_format, roundIndex + 1, TRAFFIC_ROUNDS),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF37474F)
                )
                val pillBg = if (currentState.signalType == TrafficSignalType.CAR_SIGNAL) {
                    Color(0xFF1565C0)
                } else {
                    Color(0xFF00796B)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    SignalTypeGlyph(
                        type = currentState.signalType,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(currentState.signalType.labelRes),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                KolkataRoadCrossingScene(
                    state = currentState,
                    pedestrianCrossing = isSolved && currentState.safeToCross,
                    sceneResetKey = roundIndex,
                    showDoNotCrossBarrier = !currentState.safeToCross && (isSolved || hadMistake),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = stringResource(messageRes),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSolved) Color(0xFF2E7D32) else Color(0xFF1A237E),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Button(
                    onClick = { submitAnswer(choseCross = false) },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = stringResource(R.string.traffic_stop_btn),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { submitAnswer(choseCross = true) },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = stringResource(R.string.traffic_cross_btn),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun KolkataTrafficPostCard(
    state: TrafficSignalState,
    onSelectState: ((TrafficSignalState) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val headerBg = if (state.signalType == TrafficSignalType.CAR_SIGNAL) {
        Color(0xFF1565C0)
    } else {
        Color(0xFF00796B)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        border = BorderStroke(3.dp, state.activeColor),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Clear post-type header badge (Car Signal vs Walk Signal)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(headerBg)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                SignalTypeGlyph(
                    type = state.signalType,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(state.signalType.labelRes),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Realistic Kolkata Traffic Post photograph with direct vertical lamp tap zones in Learn mode
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1E293B))
            ) {
                Image(
                    painter = painterResource(id = state.postImageRes),
                    contentDescription = stringResource(state.titleRes),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                if (onSelectState != null) {
                    val lampStates = TrafficSignalState.statesFor(state.signalType)
                    Column(modifier = Modifier.fillMaxSize()) {
                        lampStates.forEach { lampState ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clickable { onSelectState(lampState) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KolkataRoadCrossingScene(
    state: TrafficSignalState,
    pedestrianCrossing: Boolean,
    modifier: Modifier = Modifier,
    sceneResetKey: Int = 0,
    showDoNotCrossBarrier: Boolean = !state.safeToCross
) {
    val shouldRunCrossing = pedestrianCrossing && state.safeToCross

    // Synchronously reset phase & walk progress on every signal/round change so the child NEVER walks backwards!
    var crossingPhase by remember(state, shouldRunCrossing, sceneResetKey) {
        mutableStateOf(state.initialCrossingPhase(shouldRunCrossing))
    }
    val walkAnim = remember(state, shouldRunCrossing, sceneResetKey) { Animatable(0f) }

    LaunchedEffect(state, shouldRunCrossing, sceneResetKey) {
        walkAnim.snapTo(0f)
        if (!shouldRunCrossing) {
            crossingPhase = TrafficCrossingPhase.WAITING_DO_NOT_CROSS
        } else {
            crossingPhase = TrafficCrossingPhase.LOOK_LEFT
            delay(520)
            crossingPhase = TrafficCrossingPhase.LOOK_RIGHT
            delay(520)
            crossingPhase = TrafficCrossingPhase.CROSSING
            walkAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = LinearEasing)
            )
            crossingPhase = TrafficCrossingPhase.ARRIVED
        }
    }

    val childWalkProgress = crossingPhase.effectiveWalkProgress(walkAnim.value)

    // Smooth frame-driven traffic loop: normal speed on green/red-person, faster (1.65x) on Indian yellow!
    var vehiclePhase by remember { mutableFloatStateOf(0.18f) }
    val speedMultiplier = state.carSpeedMultiplier
    LaunchedEffect(state.carsStopped, speedMultiplier) {
        if (state.carsStopped || speedMultiplier <= 0f) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    vehiclePhase = (vehiclePhase + dtSec * 0.28f * speedMultiplier) % 1f
                }
                lastNanos = now
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val boxW = maxWidth
        val boxH = maxHeight

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Daylight Kolkata Sky & Soft Clouds
            drawRect(color = Color(0xFFB3E5FC), size = Size(w, h * 0.28f))
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = h * 0.055f, center = Offset(w * 0.18f, h * 0.10f))
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = h * 0.045f, center = Offset(w * 0.23f, h * 0.11f))
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = h * 0.050f, center = Offset(w * 0.72f, h * 0.09f))
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = h * 0.040f, center = Offset(w * 0.77f, h * 0.10f))

            // Subtle warm Kolkata buildings & lush greenery along top horizon
            drawRect(color = Color(0xFFFFE0B2), topLeft = Offset(w * 0.03f, h * 0.08f), size = Size(w * 0.16f, h * 0.18f))
            drawRect(color = Color(0xFFBCAAA4), topLeft = Offset(w * 0.21f, h * 0.12f), size = Size(w * 0.14f, h * 0.14f))
            drawRect(color = Color(0xFFFFCCBC), topLeft = Offset(w * 0.80f, h * 0.09f), size = Size(w * 0.17f, h * 0.17f))
            drawCircle(color = Color(0xFF4CAF50), radius = h * 0.08f, center = Offset(w * 0.43f, h * 0.20f))
            drawCircle(color = Color(0xFF66BB6A), radius = h * 0.065f, center = Offset(w * 0.50f, h * 0.21f))

            // 2. Top & Bottom Footpaths
            val topFootpathY = h * 0.23f
            val roadTop = h * 0.37f
            val roadHeight = h * 0.44f
            val roadBottom = roadTop + roadHeight

            drawRect(color = Color(0xFFCFD8DC), topLeft = Offset(0f, topFootpathY), size = Size(w, roadTop - topFootpathY))
            drawRect(color = Color(0xFFCFD8DC), topLeft = Offset(0f, roadBottom), size = Size(w, h - roadBottom))

            // Proportional Zebra Crossing & Stop Line (sized from roadHeight, not stretched with w)
            val zebraWidth = (roadHeight * 0.80f).coerceIn(36f, w * 0.18f)
            val zebraX = w * 0.58f
            val stopLineX = zebraX - (roadHeight * 0.22f).coerceAtLeast(12f)

            // Signature Kolkata blue-and-white metal footpath guardrail on upper sidewalk (left of zebra)
            val railY = topFootpathY + h * 0.03f
            val railEndX = (stopLineX - 6f).coerceAtLeast(w * 0.10f)
            drawLine(
                color = Color(0xFF1565C0),
                start = Offset(w * 0.02f, railY),
                end = Offset(railEndX, railY),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            var postX = w * 0.04f
            val postStep = (h * 0.16f).coerceAtLeast(24f)
            while (postX <= railEndX) {
                drawLine(
                    color = Color(0xFF1565C0),
                    start = Offset(postX, railY),
                    end = Offset(postX, roadTop - 8f),
                    strokeWidth = 4f
                )
                postX += postStep
            }

            // Signature Kolkata Traffic Police blue-and-white striped curbs along top & bottom of road
            val curbH = h * 0.032f
            val stripeW = (h * 0.16f).coerceAtLeast(18f)
            val stripeCount = (w / stripeW).toInt() + 1
            for (i in 0..stripeCount) {
                val curbColor = if (i % 2 == 0) Color(0xFF1565C0) else Color.White
                drawRect(
                    color = curbColor,
                    topLeft = Offset(i * stripeW, roadTop - curbH),
                    size = Size(stripeW + 1f, curbH)
                )
                drawRect(
                    color = curbColor,
                    topLeft = Offset(i * stripeW, roadBottom),
                    size = Size(stripeW + 1f, curbH)
                )
            }

            // 3. Asphalt Road
            drawRect(
                color = Color(0xFF37474F),
                topLeft = Offset(0f, roadTop),
                size = Size(w, roadHeight)
            )

            // Dashed center lane divider
            var dashX = 14f
            while (dashX < w) {
                if (dashX < stopLineX - 10f || dashX > zebraX + zebraWidth + 14f) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.72f),
                        topLeft = Offset(dashX, roadTop + roadHeight * 0.48f),
                        size = Size(28f, 4.5f)
                    )
                }
                dashX += 50f
            }

            // Solid White STOP line left of zebra crossing
            drawRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(stopLineX, roadTop + roadHeight * 0.08f),
                size = Size(7f, roadHeight * 0.84f)
            )

            // Bold White Zebra Crossing stripes
            val stripeHeight = roadHeight / 9f
            for (i in 0 until 5) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(zebraX, roadTop + stripeHeight * (i * 1.8f + 0.4f)),
                    size = Size(zebraWidth, stripeHeight),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            // 4. Kolkata Vehicles: Proportional Blue-and-White Kolkata Bus & Yellow Ambassador Taxi
            // Widths are locked to vehicle height so Play/Quiz widescreen never stretches them!
            val busH = roadHeight * 0.35f
            val busW = (busH * 2.10f).coerceAtMost(w * 0.24f)
            val busY = roadTop + roadHeight * 0.09f

            val taxiH = roadHeight * 0.27f
            val taxiW = (taxiH * 2.30f).coerceAtMost(w * 0.20f)
            val taxiY = roadTop + roadHeight * 0.58f

            val taxiX: Float
            val busX: Float
            if (state.carsStopped) {
                taxiX = stopLineX - taxiW - roadHeight * 0.12f
                busX = stopLineX - busW - roadHeight * 0.26f
            } else {
                val span = w + busW + 40f
                taxiX = -busW - 20f + vehiclePhase * span
                busX = -busW - 20f + ((vehiclePhase + 0.50f) % 1f) * span
            }

            // Subtle speed streaks behind speeding vehicles on Yellow (Indian yellow-light rushing!)
            if (state == TrafficSignalState.CAR_YELLOW && !state.carsStopped) {
                val streakColor = Color(0xFFFFE082).copy(alpha = 0.72f)
                drawLine(
                    color = streakColor,
                    start = Offset(busX - busW * 0.34f, busY + busH * 0.28f),
                    end = Offset(busX - 6f, busY + busH * 0.28f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = streakColor,
                    start = Offset(busX - busW * 0.24f, busY + busH * 0.68f),
                    end = Offset(busX - 6f, busY + busH * 0.68f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = streakColor,
                    start = Offset(taxiX - taxiW * 0.36f, taxiY + taxiH * 0.25f),
                    end = Offset(taxiX - 6f, taxiY + taxiH * 0.25f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = streakColor,
                    start = Offset(taxiX - taxiW * 0.24f, taxiY + taxiH * 0.68f),
                    end = Offset(taxiX - 6f, taxiY + taxiH * 0.68f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            // Draw Blue-and-White Kolkata Bus (upper lane)
            drawRoundRect(
                color = Color(0xFFF8FAFC),
                topLeft = Offset(busX, busY),
                size = Size(busW, busH),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Kolkata blue lower half stripe
            drawRoundRect(
                color = Color(0xFF1565C0),
                topLeft = Offset(busX, busY + busH * 0.52f),
                size = Size(busW, busH * 0.48f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Bus windows
            val winW = busW * 0.17f
            for (winIdx in 0..3) {
                drawRoundRect(
                    color = Color(0xFF90CAF9),
                    topLeft = Offset(busX + busW * (0.08f + winIdx * 0.22f), busY + busH * 0.14f),
                    size = Size(winW, busH * 0.32f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            // Bus brake lights when stopped
            if (state.carsStopped) {
                drawCircle(
                    color = Color(0xFFFF1744),
                    radius = busH * 0.15f,
                    center = Offset(busX + 2f, busY + busH * 0.70f)
                )
            }
            // Bus wheels
            drawCircle(color = Color(0xFF1E293B), radius = busH * 0.24f, center = Offset(busX + busW * 0.22f, busY + busH))
            drawCircle(color = Color(0xFF1E293B), radius = busH * 0.24f, center = Offset(busX + busW * 0.78f, busY + busH))

            // Draw Iconic Kolkata Yellow Ambassador Taxi (lower lane)
            // Taxi roof cabin
            drawRoundRect(
                color = Color(0xFFFDD835),
                topLeft = Offset(taxiX + taxiW * 0.18f, taxiY - taxiH * 0.44f),
                size = Size(taxiW * 0.58f, taxiH * 0.54f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Taxi window glass
            drawRoundRect(
                color = Color(0xFFCFD8DC),
                topLeft = Offset(taxiX + taxiW * 0.25f, taxiY - taxiH * 0.34f),
                size = Size(taxiW * 0.44f, taxiH * 0.32f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Taxi roof sign
            drawRoundRect(
                color = Color(0xFF263238),
                topLeft = Offset(taxiX + taxiW * 0.41f, taxiY - taxiH * 0.56f),
                size = Size(taxiW * 0.16f, taxiH * 0.14f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Taxi main yellow body
            drawRoundRect(
                color = Color(0xFFFBC02D),
                topLeft = Offset(taxiX, taxiY),
                size = Size(taxiW, taxiH),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Iconic Kolkata taxi dark blue horizontal stripe
            drawRect(
                color = Color(0xFF0D47A1),
                topLeft = Offset(taxiX + 2f, taxiY + taxiH * 0.38f),
                size = Size(taxiW - 4f, taxiH * 0.16f)
            )
            // Taxi brake light when stopped
            if (state.carsStopped) {
                drawCircle(
                    color = Color(0xFFFF1744),
                    radius = taxiH * 0.16f,
                    center = Offset(taxiX + 2f, taxiY + taxiH * 0.52f)
                )
            }
            // Taxi headlights & wheels
            drawCircle(color = Color(0xFFFFF59D), radius = taxiH * 0.14f, center = Offset(taxiX + taxiW - 3f, taxiY + taxiH * 0.50f))
            drawCircle(color = Color(0xFF1E293B), radius = taxiH * 0.30f, center = Offset(taxiX + taxiW * 0.23f, taxiY + taxiH))
            drawCircle(color = Color(0xFF1E293B), radius = taxiH * 0.30f, center = Offset(taxiX + taxiW * 0.77f, taxiY + taxiH))
            drawCircle(color = Color(0xFFB0BEC5), radius = taxiH * 0.12f, center = Offset(taxiX + taxiW * 0.23f, taxiY + taxiH))
            drawCircle(color = Color(0xFFB0BEC5), radius = taxiH * 0.12f, center = Offset(taxiX + taxiW * 0.77f, taxiY + taxiH))

            // 5. Explicit Red "DO NOT CROSS" Curb Barrier & No-Crossing Emblem when blocked
            val childX = zebraX + zebraWidth * 0.5f
            if (showDoNotCrossBarrier) {
                val barrierY = roadTop - curbH * 0.5f
                drawLine(
                    color = Color(0xFFD32F2F),
                    start = Offset(zebraX - 4f, barrierY),
                    end = Offset(zebraX + zebraWidth + 4f, barrierY),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                // Prominent circular NO CROSSING sign right at top of zebra crossing
                val signR = (roadHeight * 0.17f).coerceIn(11f, 20f)
                val signCenter = Offset(childX, roadTop + signR * 1.15f)
                drawCircle(color = Color.White, radius = signR, center = signCenter)
                drawCircle(
                    color = Color(0xFFD32F2F),
                    radius = signR,
                    center = signCenter,
                    style = Stroke(width = signR * 0.26f)
                )
                // Red diagonal prohibition slash
                val slashOffset = signR * 0.64f
                drawLine(
                    color = Color(0xFFD32F2F),
                    start = Offset(signCenter.x - slashOffset, signCenter.y - slashOffset),
                    end = Offset(signCenter.x + slashOffset, signCenter.y + slashOffset),
                    strokeWidth = signR * 0.26f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFD32F2F),
                    start = Offset(signCenter.x + slashOffset, signCenter.y - slashOffset),
                    end = Offset(signCenter.x - slashOffset, signCenter.y + slashOffset),
                    strokeWidth = signR * 0.26f,
                    cap = StrokeCap.Round
                )
            }

            // 6. Child Pedestrian Character: safely behind upper curb at 0f, looks left & right before walking across
            val headR = minOf(w, h) * 0.046f
            val feetOffsetFromHead = headR * 3.45f
            val startBaseY = (roadTop - curbH - 3f - feetOffsetFromHead).coerceAtLeast(headR * 1.1f)
            val endBaseY = (h - 6f - feetOffsetFromHead).coerceAtLeast(roadBottom + curbH)
            val childBaseY = startBaseY + (endBaseY - startBaseY) * childWalkProgress
            val stride = if (crossingPhase == TrafficCrossingPhase.CROSSING) {
                sin(childWalkProgress * 22f) * headR * 0.55f
            } else {
                0f
            }

            val headShiftX = when (crossingPhase) {
                TrafficCrossingPhase.LOOK_LEFT -> -headR * 0.14f
                TrafficCrossingPhase.LOOK_RIGHT -> headR * 0.14f
                else -> 0f
            }
            val eyeShiftX = when (crossingPhase) {
                TrafficCrossingPhase.LOOK_LEFT -> -headR * 0.26f
                TrafficCrossingPhase.LOOK_RIGHT -> headR * 0.26f
                else -> 0f
            }

            // Legs
            val hipY = childBaseY + headR * 2.4f
            drawLine(
                color = Color(0xFF1A237E),
                start = Offset(childX - headR * 0.30f, hipY),
                end = Offset(childX - headR * 0.40f - stride, hipY + headR * 1.05f),
                strokeWidth = headR * 0.42f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF1A237E),
                start = Offset(childX + headR * 0.30f, hipY),
                end = Offset(childX + headR * 0.40f + stride, hipY + headR * 1.05f),
                strokeWidth = headR * 0.42f,
                cap = StrokeCap.Round
            )
            // Arms
            val shoulderY = childBaseY + headR * 1.25f
            drawLine(
                color = Color(0xFFFFCC80),
                start = Offset(childX - headR * 0.72f, shoulderY),
                end = Offset(childX - headR * 1.15f, shoulderY + headR * 0.75f + stride * 0.4f),
                strokeWidth = headR * 0.34f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFFCC80),
                start = Offset(childX + headR * 0.72f, shoulderY),
                end = Offset(childX + headR * 1.15f, shoulderY + headR * 0.75f - stride * 0.4f),
                strokeWidth = headR * 0.34f,
                cap = StrokeCap.Round
            )
            // Shirt torso
            drawRoundRect(
                color = Color(0xFF1E88E5),
                topLeft = Offset(childX - headR * 0.75f, childBaseY + headR * 0.95f),
                size = Size(headR * 1.50f, headR * 1.55f),
                cornerRadius = CornerRadius(7f, 7f)
            )
            // Head, Hair & Expressive Eyes
            val headCenterX = childX + headShiftX
            drawCircle(color = Color(0xFFFFCC80), radius = headR, center = Offset(headCenterX, childBaseY))
            drawArc(
                color = Color(0xFF263238),
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = true,
                topLeft = Offset(headCenterX - headR, childBaseY - headR),
                size = Size(headR * 2f, headR * 1.8f)
            )
            // Eyes (clearly shifting left/right during Look Left / Look Right!)
            val eyeY = childBaseY + headR * 0.08f
            val eyeRadius = (headR * 0.16f).coerceAtLeast(1.8f)
            drawCircle(
                color = Color(0xFF1E293B),
                radius = eyeRadius,
                center = Offset(headCenterX - headR * 0.28f + eyeShiftX, eyeY)
            )
            drawCircle(
                color = Color(0xFF1E293B),
                radius = eyeRadius,
                center = Offset(headCenterX + headR * 0.28f + eyeShiftX, eyeY)
            )
            // Smile
            drawArc(
                color = Color(0xFF5D4037),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(headCenterX - headR * 0.32f + eyeShiftX * 0.4f, childBaseY + headR * 0.22f),
                size = Size(headR * 0.64f, headR * 0.40f),
                style = Stroke(width = (headR * 0.14f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
            )

            // Directional Gaze Arrow when looking LEFT or RIGHT before stepping off curb
            if (crossingPhase == TrafficCrossingPhase.LOOK_LEFT) {
                val arrowStart = Offset(headCenterX - headR * 1.35f, childBaseY)
                val arrowTip = Offset(headCenterX - headR * 3.10f, childBaseY)
                drawLine(
                    color = Color(0xFF1565C0),
                    start = arrowStart,
                    end = arrowTip,
                    strokeWidth = headR * 0.36f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF1565C0),
                    start = arrowTip,
                    end = Offset(arrowTip.x + headR * 0.65f, arrowTip.y - headR * 0.55f),
                    strokeWidth = headR * 0.36f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF1565C0),
                    start = arrowTip,
                    end = Offset(arrowTip.x + headR * 0.65f, arrowTip.y + headR * 0.55f),
                    strokeWidth = headR * 0.36f,
                    cap = StrokeCap.Round
                )
            } else if (crossingPhase == TrafficCrossingPhase.LOOK_RIGHT) {
                val arrowStart = Offset(headCenterX + headR * 1.35f, childBaseY)
                val arrowTip = Offset(headCenterX + headR * 3.10f, childBaseY)
                drawLine(
                    color = Color(0xFF1565C0),
                    start = arrowStart,
                    end = arrowTip,
                    strokeWidth = headR * 0.36f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF1565C0),
                    start = arrowTip,
                    end = Offset(arrowTip.x - headR * 0.65f, arrowTip.y - headR * 0.55f),
                    strokeWidth = headR * 0.36f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF1565C0),
                    start = arrowTip,
                    end = Offset(arrowTip.x - headR * 0.65f, arrowTip.y + headR * 0.55f),
                    strokeWidth = headR * 0.36f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 7. Floating Visual Step / Safety Status Pill (TopStart, away from child & signal post)
        val statusPill: Pair<Int, Color>? = when {
            shouldRunCrossing -> when (crossingPhase) {
                TrafficCrossingPhase.LOOK_LEFT -> R.string.traffic_step_look_left to Color(0xFF1565C0)
                TrafficCrossingPhase.LOOK_RIGHT -> R.string.traffic_step_look_right to Color(0xFF1565C0)
                TrafficCrossingPhase.CROSSING, TrafficCrossingPhase.ARRIVED ->
                    R.string.traffic_step_cross_now to Color(0xFF2E7D32)
                TrafficCrossingPhase.WAITING_DO_NOT_CROSS -> null
            }
            showDoNotCrossBarrier -> if (state == TrafficSignalState.CAR_YELLOW) {
                R.string.traffic_scene_never_yellow to Color(0xFFC62828)
            } else {
                R.string.traffic_scene_do_not_cross to Color(0xFFC62828)
            }
            else -> null
        }

        if (statusPill != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusPill.second,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = stringResource(statusPill.first),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // 8. Real Kolkata Traffic Signal Post miniature standee positioned right beside the zebra crossing
        val standeeW = (boxW * 0.145f).coerceIn(40.dp, 64.dp)
        val standeeH = (boxH * 0.42f).coerceIn(66.dp, 112.dp)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -(boxW * 0.055f), y = boxH * 0.03f)
                .size(width = standeeW, height = standeeH)
                .clip(RoundedCornerShape(10.dp))
                .border(2.dp, state.activeColor, RoundedCornerShape(10.dp))
                .background(Color(0xFF1E293B))
        ) {
            Image(
                painter = painterResource(id = state.postImageRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun SignalOptionBadge(
    state: TrafficSignalState,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) Color.White else state.activeColor
    val fgColor = if (selected) state.activeColor else Color.White

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            TrafficSignalState.HUMAN_RED -> HumanSilhouetteGlyph(
                walking = false,
                tint = fgColor,
                modifier = Modifier.size(26.dp)
            )
            TrafficSignalState.HUMAN_GREEN -> HumanSilhouetteGlyph(
                walking = true,
                tint = fgColor,
                modifier = Modifier.size(26.dp)
            )
            else -> SignalTypeGlyph(
                type = TrafficSignalType.CAR_SIGNAL,
                tint = fgColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SignalTypeGlyph(
    type: TrafficSignalType,
    tint: Color,
    modifier: Modifier = Modifier
) {
    if (type == TrafficSignalType.CAR_SIGNAL) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            // Compact car body + roof + 2 wheels
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.08f, h * 0.42f),
                size = Size(w * 0.84f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.22f, h * 0.18f),
                size = Size(w * 0.56f, h * 0.30f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
            drawCircle(color = tint, radius = w * 0.12f, center = Offset(w * 0.28f, h * 0.80f))
            drawCircle(color = tint, radius = w * 0.12f, center = Offset(w * 0.72f, h * 0.80f))
        }
    } else {
        HumanSilhouetteGlyph(walking = true, tint = tint, modifier = modifier)
    }
}

@Composable
private fun HumanSilhouetteGlyph(
    walking: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.13f

        // Head
        drawCircle(color = tint, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.18f))

        if (!walking) {
            // Standing Red Person silhouette (straight arms & legs)
            drawLine(
                color = tint,
                start = Offset(w * 0.50f, h * 0.34f),
                end = Offset(w * 0.50f, h * 0.64f),
                strokeWidth = w * 0.20f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.28f, h * 0.37f),
                end = Offset(w * 0.24f, h * 0.60f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.72f, h * 0.37f),
                end = Offset(w * 0.76f, h * 0.60f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.42f, h * 0.64f),
                end = Offset(w * 0.39f, h * 0.90f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.58f, h * 0.64f),
                end = Offset(w * 0.61f, h * 0.90f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        } else {
            // Walking Green Person silhouette (striding legs & swinging arms)
            drawLine(
                color = tint,
                start = Offset(w * 0.50f, h * 0.33f),
                end = Offset(w * 0.48f, h * 0.61f),
                strokeWidth = w * 0.18f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.48f, h * 0.38f),
                end = Offset(w * 0.22f, h * 0.52f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.50f, h * 0.38f),
                end = Offset(w * 0.78f, h * 0.50f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.48f, h * 0.61f),
                end = Offset(w * 0.26f, h * 0.90f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.48f, h * 0.61f),
                end = Offset(w * 0.74f, h * 0.90f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}
