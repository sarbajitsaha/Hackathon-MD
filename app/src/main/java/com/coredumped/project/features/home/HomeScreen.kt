package com.coredumped.project.features.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.ParentGateButton
import com.coredumped.project.common.components.TwinkleMenuHubScaffold
import com.coredumped.project.common.components.TwinkleTileCard

private data class HomeCategory(
    @StringRes val labelRes: Int,
    @DrawableRes val imageResId: Int,
    val route: String
)

@Composable
fun HomeScreen(navController: NavController) {
    val categories = listOf(
        HomeCategory(R.string.category_daily_activity, R.drawable.daily_activity, "daily_activity"),
        HomeCategory(R.string.category_learning, R.drawable.learning, "learning"),
        HomeCategory(R.string.category_iq, R.drawable.iq, "iq"),
        HomeCategory(R.string.category_calm, R.drawable.calm, "calm")
    )

    TwinkleMenuHubScaffold(
        title = stringResource(R.string.app_name),
        startContent = {
            Surface(
                modifier = Modifier.clickable { navController.navigate("talk_board") },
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
                onUnlocked = { navController.navigate("settings") },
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
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { category ->
                TwinkleTileCard(
                    label = stringResource(category.labelRes),
                    imageResId = category.imageResId,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { navController.navigate(category.route) }
                )
            }
        }
    }
}
