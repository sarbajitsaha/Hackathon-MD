package com.coredumped.project.features.learning.time

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.components.TwinkleSpeakerButton
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.features.learning.time.data.DailyRoutineItem
import com.coredumped.project.features.learning.time.data.TimeLearningData
import com.coredumped.project.features.learning.time.data.TimePeriod
import com.coredumped.project.navigation.safePopBackStack

@Composable
fun MyDayScreen(navController: NavController) {
    val context = LocalContext.current
    val items = remember { TimeLearningData.items }
    var index by remember { mutableIntStateOf(0) }
    var selectedPeriod by remember { mutableStateOf<TimePeriod?>(null) }
    var wrongPeriods by remember { mutableStateOf(emptySet<TimePeriod>()) }
    var isMatched by remember { mutableStateOf(false) }

    val currentItem = items.getOrNull(index)

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    // Automatically narrate routine when card appears
    LaunchedEffect(index) {
        selectedPeriod = null
        wrongPeriods = emptySet()
        isMatched = false
        currentItem?.let { item ->
            SpeechHelper.speakRes(context, item.voiceoverRes)
        }
    }

    TwinkleActivityScaffold(
        onBack = {
            SpeechHelper.stop()
            navController.safePopBackStack()
        },
        centerTitle = stringResource(R.string.time_my_day),
        endContent = if (currentItem != null) {
            {
                TwinkleSpeakerButton(
                    onClick = { SpeechHelper.speakRes(context, currentItem.voiceoverRes) }
                )
            }
        } else null
    ) {
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ) togetherWith slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            },
            label = "card_transition",
            modifier = Modifier.fillMaxSize()
        ) { currentIndex ->
            items.getOrNull(currentIndex)?.let { item ->
                MyDayCard(
                    item = item,
                    selectedPeriod = selectedPeriod,
                    wrongPeriods = wrongPeriods,
                    isMatched = isMatched,
                    onPeriodSelected = { chosen ->
                        if (isMatched) return@MyDayCard
                        if (chosen == item.period) {
                            selectedPeriod = chosen
                            isMatched = true
                            SoundEffects.playCorrect(context)
                            SpeechHelper.speakRes(
                                context,
                                R.string.great_job,
                                onComplete = { SpeechHelper.speakRes(context, item.voiceoverRes) }
                            )
                        } else {
                            wrongPeriods = wrongPeriods + chosen
                            SoundEffects.playGentleTryAgain(context)
                        }
                    },
                    onPlayAudio = {
                        SpeechHelper.speakRes(context, item.voiceoverRes)
                    },
                    onNext = {
                        index = (index + 1) % items.size
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun MyDayCard(
    item: DailyRoutineItem,
    selectedPeriod: TimePeriod?,
    wrongPeriods: Set<TimePeriod>,
    isMatched: Boolean,
    onPeriodSelected: (TimePeriod) -> Unit,
    onPlayAudio: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemName = stringResource(item.nameRes)
    val itemDesc = stringResource(item.voiceoverRes)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Picture + Routine Name + Sentence
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .shadow(4.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .clickable(onClick = onPlayAudio),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = item.activityImageRes),
                        contentDescription = itemName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = itemName,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF263238),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F8E9))
                        .padding(10.dp)
                ) {
                    Text(
                        text = itemDesc,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF37474F),
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Right Column: Interactive Time Period Selection + Buttons
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (isMatched) {
                        stringResource(R.string.great_job)
                    } else if (wrongPeriods.isNotEmpty()) {
                        stringResource(R.string.try_again_gentle)
                    } else {
                        stringResource(R.string.when_do_you_do_this)
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isMatched) Color(0xFF2E7D32) else Color(0xFF37474F),
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimePeriodChip(
                            period = TimePeriod.Morning,
                            isMatched = isMatched && selectedPeriod == TimePeriod.Morning,
                            isDimmed = TimePeriod.Morning in wrongPeriods,
                            onClick = { onPeriodSelected(TimePeriod.Morning) },
                            modifier = Modifier.weight(1f)
                        )
                        TimePeriodChip(
                            period = TimePeriod.Afternoon,
                            isMatched = isMatched && selectedPeriod == TimePeriod.Afternoon,
                            isDimmed = TimePeriod.Afternoon in wrongPeriods,
                            onClick = { onPeriodSelected(TimePeriod.Afternoon) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimePeriodChip(
                            period = TimePeriod.Evening,
                            isMatched = isMatched && selectedPeriod == TimePeriod.Evening,
                            isDimmed = TimePeriod.Evening in wrongPeriods,
                            onClick = { onPeriodSelected(TimePeriod.Evening) },
                            modifier = Modifier.weight(1f)
                        )
                        TimePeriodChip(
                            period = TimePeriod.Night,
                            isMatched = isMatched && selectedPeriod == TimePeriod.Night,
                            isDimmed = TimePeriod.Night in wrongPeriods,
                            onClick = { onPeriodSelected(TimePeriod.Night) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onPlayAudio,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.VolumeUp,
                            contentDescription = stringResource(R.string.play_audio_button),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.play_audio_button),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Button(
                        onClick = onNext,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMatched) Color(0xFF43A047) else Color(0xFFFFB300)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.next_button),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = stringResource(R.string.next_button),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimePeriodChip(
    period: TimePeriod,
    isMatched: Boolean,
    isDimmed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val baseBg = when (period) {
        TimePeriod.Morning -> Color(0xFFFFF8E1)
        TimePeriod.Afternoon -> Color(0xFFFFF3E0)
        TimePeriod.Evening -> Color(0xFFE3F2FD)
        TimePeriod.Night -> Color(0xFFEDE7F6)
    }
    val bgColor = when {
        isMatched -> Color(0xFFC8E6C9)
        isDimmed -> Color(0xFFECEFF1)
        else -> baseBg
    }
    val borderColor = when {
        isMatched -> Color(0xFF2E7D32)
        isDimmed -> Color(0xFFCFD8DC)
        else -> Color(0xFFBDBDBD)
    }

    Card(
        modifier = modifier
            .height(74.dp)
            .clickable(enabled = !isDimmed, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(
            width = if (isMatched) 3.dp else 1.dp,
            color = borderColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isMatched) 4.dp else 1.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = period.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(38.dp),
                    alpha = if (isDimmed) 0.35f else 1f,
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(period.labelRes),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDimmed) Color(0xFF90A4AE) else Color(0xFF263238),
                    textAlign = TextAlign.Center
                )
            }
            if (isMatched) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                )
            }
        }
    }
}
