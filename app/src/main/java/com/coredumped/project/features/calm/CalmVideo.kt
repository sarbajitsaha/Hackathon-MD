package com.coredumped.project.features.calm

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.TwinkleMenuHubScaffold
import com.coredumped.project.common.components.TwinkleTileCard
import com.coredumped.project.common.components.VideoPlayerComponent
import com.coredumped.project.common.utils.AssetMediaHelper
import com.coredumped.project.navigation.safePopBackStack

enum class CalmVideoItem(
    @StringRes val titleRes: Int,
    @DrawableRes val thumbnailRes: Int,
    val assetFileName: String
) {
    WAVES(R.string.video_ocean, R.drawable.calm_waves, "calm_waves.mp4"),
    WATERFALL(R.string.video_waterfall, R.drawable.calm_waterfall, "calm_waterfall.mp4"),
    FOREST(R.string.video_forest, R.drawable.calm_forest, "calm_forest.mp4"),
    KOI_POND(R.string.calm_scene_aquarium, R.drawable.calm_koi_pond, "calm_koi_pond.mp4")
}

/**
 * Full-screen looping MP4 calming video chooser and player.
 * Videos live in `app/src/main/assets/media/` and can be swapped in-place with custom AI MP4s.
 */
@Composable
fun CalmVideoScreen(navController: NavController) {
    val context = LocalContext.current
    var selectedVideo by remember { mutableStateOf<CalmVideoItem?>(null) }

    val current = selectedVideo
    if (current == null) {
        TwinkleMenuHubScaffold(
            title = stringResource(R.string.calm_video),
            onBack = { navController.safePopBackStack() }
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalmVideoItem.entries.forEach { video ->
                    TwinkleTileCard(
                        label = stringResource(video.titleRes),
                        imageResId = video.thumbnailRes,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { selectedVideo = video }
                    )
                }
            }
        }
    } else {
        BackHandler {
            selectedVideo = null
        }

        val hasAsset = remember(current) {
            AssetMediaHelper.assetExists(context, current.assetFileName)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (hasAsset) {
                VideoPlayerComponent(
                    modifier = Modifier.fillMaxSize(),
                    videoAssetPath = current.assetFileName,
                    autoPlay = true,
                    onPlayerReady = { player ->
                        player.playWhenReady = true
                        player.repeatMode = Player.REPEAT_MODE_ONE
                    }
                )
            } else {
                Image(
                    painter = painterResource(id = current.thumbnailRes),
                    contentDescription = stringResource(current.titleRes),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(current.titleRes),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A237E),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.calm_video_missing_hint, current.assetFileName),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF334155),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Simple Top-Start Close button
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { selectedVideo = null },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close_button),
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
