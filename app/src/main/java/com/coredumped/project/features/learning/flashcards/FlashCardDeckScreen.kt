package com.coredumped.project.features.learning.flashcards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.components.TwinkleSpeakerButton
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.launch

/**
 * Unified, sensory-friendly flashcard engine replacing 8 duplicated screen files.
 * - Speaks once on card entry (no overwhelming infinite 3-second audio loop).
 * - Tap card or speaker button to replay pronunciation in English, Bengali, or Hindi.
 * - Supports horizontal swipe (HorizontalPager) + large 72dp Previous/Next arrows.
 * - Numbers deck displays interactive tap-to-count ten-frame stars.
 * - Days deck displays a 7-day visual position strip for non-readers.
 */
@Composable
fun FlashCardDeckScreen(
    deckType: FlashCardDeckType,
    navController: NavController
) {
    val cards = remember(deckType) { FlashCardDeckData.getCards(deckType) }
    val pagerState = rememberPagerState(initialPage = 0) { cards.size }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val currentCardIndex = pagerState.currentPage
    val currentCard = cards.getOrNull(currentCardIndex)

    fun speakCard(card: FlashCardItem) {
        when {
            card.speakRes != null -> SpeechHelper.speakRes(
                context = context,
                resId = card.speakRes,
                englishAssetFallback = card.audioAssetPath
            )
            card.labelRes != null -> SpeechHelper.speakRes(
                context = context,
                resId = card.labelRes,
                englishAssetFallback = card.audioAssetPath
            )
            card.directText != null -> SpeechHelper.speak(
                context = context,
                text = card.directText,
                englishAssetFallback = card.audioAssetPath
            )
        }
    }

    // Stop speech on background or exit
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

    // Speak once when a card settles (sensory-friendly; no continuous looping)
    LaunchedEffect(pagerState.settledPage, deckType) {
        cards.getOrNull(pagerState.settledPage)?.let { card ->
            speakCard(card)
        }
    }

    TwinkleActivityScaffold(
        onBack = {
            SpeechHelper.stop()
            navController.popBackStack()
        },
        centerTitle = "${currentCardIndex + 1} / ${cards.size}",
        endContent = if (currentCard != null) {
            { TwinkleSpeakerButton(onClick = { speakCard(currentCard) }) }
        } else null
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Swipeable Card Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val item = cards[page]
                val accentColor = FlashCardDeckData.vibrantAccentColors[
                    page % FlashCardDeckData.vibrantAccentColors.size
                ]
                FlashCardPageContent(
                    item = item,
                    deckType = deckType,
                    accentColor = accentColor,
                    onTapCard = { speakCard(item) }
                )
            }

            // Bottom navigation row: Big 64dp Previous / Next buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(enabled = cards.isNotEmpty()) {
                            val prev = if (currentCardIndex > 0) currentCardIndex - 1 else cards.lastIndex
                            scope.launch { pagerState.animateScrollToPage(prev) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.previous_button),
                        modifier = Modifier.size(38.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Text(
                    text = stringResource(R.string.tap_to_hear),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF546E7A)
                )

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(enabled = cards.isNotEmpty()) {
                            val next = if (currentCardIndex < cards.lastIndex) currentCardIndex + 1 else 0
                            scope.launch { pagerState.animateScrollToPage(next) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.next_button),
                        modifier = Modifier.size(38.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashCardPageContent(
    item: FlashCardItem,
    deckType: FlashCardDeckType,
    accentColor: Color,
    onTapCard: () -> Unit
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    fun triggerBounceAndSpeak() {
        onTapCard()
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
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        when (deckType) {
            FlashCardDeckType.NUMBERS -> {
                NumberFlashCardBody(
                    item = item,
                    accentColor = accentColor,
                    scale = scale.value,
                    onTapNumber = { triggerBounceAndSpeak() }
                )
            }

            FlashCardDeckType.DAYS -> {
                DayFlashCardBody(
                    item = item,
                    accentColor = accentColor,
                    scale = scale.value,
                    onTapCard = { triggerBounceAndSpeak() }
                )
            }

            FlashCardDeckType.NATIVE_ALPHABETS -> {
                NativeLetterFlashCardBody(
                    item = item,
                    accentColor = accentColor,
                    scale = scale.value,
                    onTapCard = { triggerBounceAndSpeak() }
                )
            }

            else -> {
                PictureFlashCardBody(
                    item = item,
                    accentColor = accentColor,
                    scale = scale.value,
                    onTapCard = { triggerBounceAndSpeak() }
                )
            }
        }
    }
}

@Composable
private fun NativeLetterFlashCardBody(
    item: FlashCardItem,
    accentColor: Color,
    scale: Float,
    onTapCard: () -> Unit
) {
    val characterText = item.labelRes?.let { stringResource(it) } ?: item.directText.orEmpty()
    val wordText = item.subTextRes?.let { stringResource(it) } ?: item.subText.orEmpty()

    Card(
        modifier = Modifier
            .fillMaxWidth(0.76f)
            .fillMaxHeight(0.92f)
            .scale(scale)
            .clickable(onClick = onTapCard),
        shape = RoundedCornerShape(30.dp),
        border = androidx.compose.foundation.BorderStroke(4.dp, accentColor),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(0.88f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = characterText,
                    fontSize = 110.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier.weight(1.1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
            ) {
                Text(
                    text = wordText,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF263238),
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(accentColor)
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.VolumeUp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.tap_to_hear),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun PictureFlashCardBody(
    item: FlashCardItem,
    accentColor: Color,
    scale: Float,
    onTapCard: () -> Unit
) {
    val labelText = when {
        item.labelRes != null -> stringResource(item.labelRes)
        item.subText != null -> item.subText
        item.directText != null -> item.directText
        else -> ""
    }

    Card(
        modifier = Modifier
            .fillMaxWidth(0.76f)
            .fillMaxHeight(0.95f)
            .scale(scale)
            .clickable(onClick = onTapCard),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(3.dp, accentColor.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (item.imageResId != null) {
                Image(
                    painter = painterResource(id = item.imageResId),
                    contentDescription = labelText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Fit
                )
            }

            if (labelText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = labelText,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Concrete ten-frame interactive counting card:
 * Left shows the numeral + spoken word; Right shows 1..10 tappable stars
 * so students connect abstract digits to tangible quantity.
 */
@Composable
private fun NumberFlashCardBody(
    item: FlashCardItem,
    accentColor: Color,
    scale: Float,
    onTapNumber: () -> Unit
) {
    val context = LocalContext.current
    val quantity = item.numberQuantity ?: 1
    var highlightedCount by remember(quantity) { mutableIntStateOf(quantity) }

    val wordLabel = item.labelRes?.let { stringResource(it) } ?: ""

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Large numeral card
        Card(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight(0.85f)
                .scale(scale)
                .clickable(onClick = onTapNumber),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(6.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.directText ?: quantity.toString(),
                    fontSize = 96.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
                if (wordLabel.isNotEmpty()) {
                    Text(
                        text = wordLabel,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF37474F)
                    )
                }
            }
        }

        // Right: Interactive Ten-Frame stars (2 rows x 5 columns)
        Card(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.92f)),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = stringResource(R.string.tap_stars_to_count),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF546E7A)
                )

                val rows = if (quantity <= 5) 1 else 2
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val rowStart = r * 5
                        val rowEnd = minOf(quantity, rowStart + 5)
                        for (idx in rowStart until rowEnd) {
                            val countNumber = idx + 1
                            val isLit = countNumber <= highlightedCount
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isLit) accentColor.copy(alpha = 0.16f)
                                        else Color(0xFFECEFF1)
                                    )
                                    .border(
                                        width = 2.dp,
                                        color = if (isLit) accentColor else Color(0xFFCFD8DC),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        highlightedCount = countNumber
                                        SoundEffects.playPop(context)
                                        val wordRes = FlashCardDeckData.numberWordResources[countNumber - 1]
                                        SpeechHelper.speak(
                                            context = context,
                                            text = context.getString(wordRes),
                                            englishAssetFallback = null
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = countNumber.toString(),
                                    tint = if (isLit) Color(0xFFFFB300) else Color(0xFFB0BEC5),
                                    modifier = Modifier.size(36.dp)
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
private fun DayFlashCardBody(
    item: FlashCardItem,
    accentColor: Color,
    scale: Float,
    onTapCard: () -> Unit
) {
    val dayIndex = item.dayIndex ?: 0
    val dayName = item.labelRes?.let { stringResource(it) } ?: ""
    val isWeekend = dayIndex == 0 || dayIndex == 6

    Card(
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .fillMaxHeight(0.85f)
            .scale(scale)
            .clickable(onClick = onTapCard),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.94f)),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Visual icon anchor (sun/home for weekend, school/routine for weekdays)
            Image(
                painter = painterResource(
                    id = if (isWeekend) R.drawable.morning else R.drawable.go_to_school
                ),
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )

            Text(
                text = dayName,
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                textAlign = TextAlign.Center
            )

            // 7-day visual position strip (1..7)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 7) {
                    val isCurrent = i == dayIndex
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 36.dp else 28.dp)
                            .clip(CircleShape)
                            .background(if (isCurrent) accentColor else Color(0xFFE0E0E0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${i + 1}",
                            fontSize = if (isCurrent) 16.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) Color.White else Color(0xFF616161)
                        )
                    }
                }
            }
        }
    }
}
