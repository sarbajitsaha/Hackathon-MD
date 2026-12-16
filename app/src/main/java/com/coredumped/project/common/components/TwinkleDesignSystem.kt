package com.coredumped.project.common.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coredumped.project.R
import com.coredumped.project.common.utils.SoundEffects

object TwinkleColors {
    val ActivityCanvasBrush: Brush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFDFBF7),
            Color(0xFFF3F8FD),
            Color(0xFFFEF7EC)
        )
    )
    val PrimaryText: Color = Color(0xFF1E293B)
    val BrandIndigo: Color = Color(0xFF1A237E)
    val ActiveGreen: Color = Color(0xFF43A047)
    val CardSurface: Color = Color.White.copy(alpha = 0.96f)
}

/**
 * Flush 52dp gradient back button designed to sit cleanly inside [TwinkleTopBar]
 * without pushing content grids off-center.
 */
@Composable
fun TwinkleBarBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .size(52.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFF9500),
                        Color(0xFFFF2D55),
                        Color(0xFF5856D6)
                    )
                )
            )
            .clickable {
                SoundEffects.playTap(context)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.back_button),
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

/**
 * Consistent 50dp replay-voice button for top bars on flashcards, quizzes, and routines.
 */
@Composable
fun TwinkleSpeakerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF1E88E5)
) {
    Box(
        modifier = modifier
            .size(50.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.VolumeUp,
            contentDescription = stringResource(R.string.play_audio_button),
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * Uniform centered screen-title pill for both Menu Hubs and Activity screens.
 */
@Composable
fun TwinkleTitlePill(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = TwinkleColors.BrandIndigo
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.22f)),
        shadowElevation = 4.dp
    ) {
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
    }
}

/**
 * Uniform quiz/game progress + star score pill centered inside [TwinkleTopBar].
 */
@Composable
fun TwinkleQuizProgressPill(
    progressText: String,
    scoreText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = progressText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF334155),
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = scoreText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFE65100),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Dedicated 56dp Top Bar with truly centered middle slot so content grids below stay symmetric.
 */
@Composable
fun TwinkleTopBar(
    startContent: @Composable () -> Unit,
    centerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    endContent: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Box(modifier = Modifier.align(Alignment.CenterStart)) {
            startContent()
        }
        Box(modifier = Modifier.align(Alignment.Center)) {
            centerContent()
        }
        if (endContent != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                endContent()
            }
        }
    }
}

/**
 * Single uniform Framed White Tile Card used across every Menu Hub, Audio, and Visual chooser.
 * Full-width rounded artwork fills the upper frame with a crisp bold label below.
 */
@Composable
fun TwinkleTileCard(
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes imageResId: Int? = null,
    imageContentScale: ContentScale = ContentScale.Crop,
    imageAlignment: Alignment = BiasAlignment(0f, -0.25f),
    customArtwork: (@Composable (Modifier) -> Unit)? = null,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = modifier.clickable {
            SoundEffects.playTap(context)
            onClick()
        },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TwinkleColors.CardSurface),
        border = if (isActive) {
            BorderStroke(3.5.dp, TwinkleColors.ActiveGreen)
        } else {
            BorderStroke(1.5.dp, Color.White)
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 8.dp else 5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (imageContentScale == ContentScale.Fit) Color.White else Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    customArtwork != null -> customArtwork(Modifier.fillMaxSize())
                    imageResId != null -> Image(
                        painter = painterResource(id = imageResId),
                        contentDescription = label,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = imageContentScale,
                        alignment = imageAlignment
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isActive) TwinkleColors.ActiveGreen else Color.Transparent)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (isActive) Color.White else TwinkleColors.PrimaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Uniform Sky-Backdrop Menu Hub Scaffold with dedicated Top Bar and 100% symmetric centered body.
 */
@Composable
fun TwinkleMenuHubScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    startContent: (@Composable () -> Unit)? = null,
    endContent: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.homescreen),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            TwinkleTopBar(
                startContent = startContent ?: {
                    if (onBack != null) {
                        TwinkleBarBackButton(onClick = onBack)
                    }
                },
                centerContent = { TwinkleTitlePill(title = title) },
                endContent = endContent
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
                content = content
            )

            if (bottomBar != null) {
                Spacer(modifier = Modifier.height(8.dp))
                bottomBar()
            }
        }
    }
}

/**
 * Uniform Warm Pastel Activity Scaffold for all Learning, IQ, Time, Daily, and Parent screens.
 */
@Composable
fun TwinkleActivityScaffold(
    onBack: () -> Unit,
    centerTitle: String? = null,
    centerContent: (@Composable () -> Unit)? = null,
    endContent: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TwinkleColors.ActivityCanvasBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = 10.dp)
        ) {
            TwinkleTopBar(
                startContent = { TwinkleBarBackButton(onClick = onBack) },
                centerContent = centerContent ?: {
                    if (centerTitle != null) {
                        TwinkleTitlePill(title = centerTitle)
                    }
                },
                endContent = endContent
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
                content = content
            )
        }
    }
}
