package com.coredumped.project.features.talk

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.components.TwinkleAutoFitText
import com.coredumped.project.common.components.TwinkleSpeakerButton
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.launch
import com.coredumped.project.navigation.safePopBackStack

data class AacTile(
    val id: String,
    val emoji: String,
    @StringRes val labelRes: Int,
    @StringRes val speakRes: Int,
    val bgColor: Color,
    val borderColor: Color
)

private val aacTiles = listOf(
    AacTile("water", "💧", R.string.aac_water_label, R.string.aac_water_speak, Color(0xFFE1F5FE), Color(0xFF0288D1)),
    AacTile("food", "🍚", R.string.aac_food_label, R.string.aac_food_speak, Color(0xFFFFF3E0), Color(0xFFEF6C00)),
    AacTile("toilet", "🚽", R.string.aac_toilet_label, R.string.aac_toilet_speak, Color(0xFFE8F5E9), Color(0xFF2E7D32)),
    AacTile("hurt", "🩹", R.string.aac_hurt_label, R.string.aac_hurt_speak, Color(0xFFFFEBEE), Color(0xFFC62828)),
    AacTile("loud", "🔇", R.string.aac_loud_label, R.string.aac_loud_speak, Color(0xFFF3E5F5), Color(0xFF7B1FA2)),
    AacTile("tired", "😴", R.string.aac_tired_label, R.string.aac_tired_speak, Color(0xFFEDE7F6), Color(0xFF4527A0)),
    AacTile("happy", "😄", R.string.aac_happy_label, R.string.aac_happy_speak, Color(0xFFFFFDE7), Color(0xFFF9A825)),
    AacTile("sad", "😢", R.string.aac_sad_label, R.string.aac_sad_speak, Color(0xFFE3F2FD), Color(0xFF1565C0)),
    AacTile("help", "🙋", R.string.aac_help_label, R.string.aac_help_speak, Color(0xFFFCE4EC), Color(0xFFC2185B))
)

/**
 * 1-tap AAC communication board enabling non-verbal students to immediately express
 * essential needs and feelings aloud in English, Bengali, or Hindi.
 */
@Composable
fun TalkBoardScreen(navController: NavController) {
    val context = LocalContext.current
    var activeTile by remember { mutableStateOf<AacTile?>(null) }

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    TwinkleActivityScaffold(
        onBack = {
            SpeechHelper.stop()
            navController.safePopBackStack()
        },
        centerContent = {
            // Top spoken banner so parents/teachers can read what the child tapped
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = activeTile?.bgColor ?: Color.White,
                border = BorderStroke(2.dp, activeTile?.borderColor ?: Color(0xFF90CAF9)),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = AppIcons.VolumeUp,
                        contentDescription = null,
                        tint = activeTile?.borderColor ?: Color(0xFF1E88E5),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = activeTile?.let { stringResource(it.speakRes) }
                            ?: stringResource(R.string.talk_board_title),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A237E),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        endContent = activeTile?.let { tile ->
            {
                TwinkleSpeakerButton(
                    onClick = { SpeechHelper.speakRes(context, tile.speakRes, ignoreMute = true) },
                    containerColor = tile.borderColor
                )
            }
        }
    ) {
        // 3x3 Large Symmetric AAC Cards
        val rows = remember { aacTiles.chunked(3) }
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rows.forEach { rowTiles ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    rowTiles.forEach { tile ->
                        AacTileCard(
                            tile = tile,
                            isSelected = activeTile?.id == tile.id,
                            onTap = {
                                activeTile = tile
                                SpeechHelper.speakRes(context, tile.speakRes, ignoreMute = true)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AacTileCard(
    tile: AacTile,
    isSelected: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Card(
        modifier = modifier
            .scale(scale.value)
            .clickable {
                onTap()
                scope.launch {
                    scale.snapTo(1.07f)
                    scale.animateTo(
                        1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = tile.bgColor),
        border = BorderStroke(if (isSelected) 4.dp else 2.dp, tile.borderColor),
        elevation = CardDefaults.cardElevation(if (isSelected) 6.dp else 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = tile.emoji,
                fontSize = 36.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
            TwinkleAutoFitText(
                text = stringResource(tile.labelRes),
                maxFontSize = 20.sp,
                singleLineMinFontSize = 13.sp,
                minFontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF212121),
                maxLines = 2,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}
