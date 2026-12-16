package com.coredumped.project.features.home

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.ParentGateButton
import com.coredumped.project.common.components.TwinkleMenuHubScaffold
import com.coredumped.project.common.components.TwinkleTileCard
import com.coredumped.project.common.utils.IdCardStore
import com.coredumped.project.navigation.safeNavigate

private data class HomeCategory(
    @StringRes val labelRes: Int,
    @DrawableRes val imageResId: Int,
    val route: String
)

@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var idCard by remember { mutableStateOf(IdCardStore.getIdCard(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                idCard = IdCardStore.getIdCard(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val idPhotoBitmap = remember(idCard.photoPath) {
        if (idCard.photoPath.isNotBlank()) {
            runCatching { BitmapFactory.decodeFile(idCard.photoPath)?.asImageBitmap() }.getOrNull()
        } else {
            null
        }
    }

    val categories = remember {
        listOf(
            HomeCategory(R.string.category_daily_activity, R.drawable.daily_activity, "daily_activity"),
            HomeCategory(R.string.category_learning, R.drawable.learning, "learning"),
            HomeCategory(R.string.category_iq, R.drawable.iq, "iq"),
            HomeCategory(R.string.category_calm, R.drawable.calm, "calm")
        )
    }

    TwinkleMenuHubScaffold(
        title = stringResource(R.string.app_name),
        startContent = {
            Surface(
                modifier = Modifier.clickable { navController.safeNavigate("talk_board") },
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 5.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 16.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.talk_aac),
                        contentDescription = stringResource(R.string.talk_board_title),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(19.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        text = stringResource(R.string.talk_board_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF00695C)
                    )
                }
            }
        },
        endContent = {
            ParentGateButton(
                onUnlocked = { navController.safeNavigate("settings") },
                buttonSize = 52.dp,
                iconSize = 26.dp,
                outerPadding = 0.dp
            )
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { category ->
                TwinkleTileCard(
                    label = stringResource(category.labelRes),
                    imageResId = category.imageResId,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { navController.safeNavigate(category.route) }
                )
            }

            // Dedicated Emergency ID Card right on HomeScreen for instant 1-tap visibility
            TwinkleTileCard(
                label = stringResource(R.string.id_card_title),
                customArtwork = { artModifier ->
                    Box(modifier = artModifier) {
                        if (idPhotoBitmap != null) {
                            Image(
                                bitmap = idPhotoBitmap,
                                contentDescription = stringResource(R.string.id_card_title),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.idcard),
                                contentDescription = stringResource(R.string.id_card_title),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        if (idCard.studentName.isNotBlank() || idCard.phone.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0xD90D47A1)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (idCard.studentName.isNotBlank()) {
                                    Text(
                                        text = idCard.studentName,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (idCard.phone.isNotBlank()) {
                                    Text(
                                        text = idCard.phone,
                                        color = Color(0xFFFFCDD2),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { navController.safeNavigate("idcard") }
            )
        }
    }
}
