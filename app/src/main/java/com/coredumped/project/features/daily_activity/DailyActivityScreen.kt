package com.coredumped.project.features.daily_activity

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.TwinkleMenuHubScaffold
import com.coredumped.project.common.components.TwinkleTileCard
import com.coredumped.project.navigation.safePopBackStack
import com.coredumped.project.navigation.safeNavigate

private data class DailyActivityCategory(
    @StringRes val labelRes: Int,
    @DrawableRes val imageResId: Int,
    val route: String
)

@Composable
fun DailyActivityScreen(navController: NavController) {
    val rows = remember {
        listOf(
            DailyActivityCategory(R.string.activity_brush, R.drawable.brush, "brush"),
            DailyActivityCategory(R.string.activity_handwash, R.drawable.handwash, "handwash"),
            DailyActivityCategory(R.string.activity_idcard, R.drawable.idcard, "idcard"),
            DailyActivityCategory(R.string.activity_socialize, R.drawable.socialize, "socialize"),
            DailyActivityCategory(R.string.routine_checklist_title, R.drawable.routine_checklist, "routine_checklist"),
            DailyActivityCategory(R.string.talk_board_title, R.drawable.talk_aac_card, "talk_board")
        ).chunked(3)
    }

    TwinkleMenuHubScaffold(
        title = stringResource(R.string.category_daily_activity),
        onBack = { navController.safePopBackStack() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    rowItems.forEach { category ->
                        TwinkleTileCard(
                            label = stringResource(category.labelRes),
                            imageResId = category.imageResId,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { navController.safeNavigate(category.route) }
                        )
                    }
                }
            }
        }
    }
}
