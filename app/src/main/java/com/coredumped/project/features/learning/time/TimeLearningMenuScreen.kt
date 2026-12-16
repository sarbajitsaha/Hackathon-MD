package com.coredumped.project.features.learning.time

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.TwinkleMenuHubScaffold
import com.coredumped.project.common.components.TwinkleTileCard
import com.coredumped.project.navigation.safePopBackStack
import com.coredumped.project.navigation.safeNavigate

private data class TimeMenuCategory(
    @StringRes val labelRes: Int,
    @DrawableRes val imageResId: Int,
    val route: String
)

@Composable
fun TimeLearningMenuScreen(navController: NavController) {
    val timeCategories = remember {
        listOf(
            TimeMenuCategory(R.string.time_visual_timer, R.drawable.visual_timer, "visual_timer"),
            TimeMenuCategory(R.string.time_my_day, R.drawable.myday, "my_day"),
            TimeMenuCategory(R.string.time_detective, R.drawable.time_detective, "time_detective"),
            TimeMenuCategory(R.string.time_analog_clock, R.drawable.analog_clock, "analog_clock")
        )
    }

    TwinkleMenuHubScaffold(
        title = stringResource(R.string.time_learning_menu),
        onBack = { navController.safePopBackStack() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            timeCategories.forEach { category ->
                TwinkleTileCard(
                    label = stringResource(category.labelRes),
                    imageResId = category.imageResId,
                    imageContentScale = ContentScale.Fit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { navController.safeNavigate(category.route) }
                )
            }
        }
    }
}
