package com.coredumped.project.features.calm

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

private data class CalmHubCategory(
    @StringRes val labelRes: Int,
    @DrawableRes val imageResId: Int,
    val route: String
)

@Composable
fun CalmScreen(navController: NavController) {
    val rows = remember {
        listOf(
            CalmHubCategory(R.string.calm_fluid, R.drawable.fluid_simulation, "fluid_simulation"),
            CalmHubCategory(R.string.calm_audio, R.drawable.calm_audio, "calm_audio"),
            CalmHubCategory(R.string.calm_video, R.drawable.calm_video, "calm_video"),
            CalmHubCategory(R.string.calm_bubbles, R.drawable.bubbles, "pop_bubble"),
            CalmHubCategory(R.string.calm_breathing_title, R.drawable.calm_breathing, "calm_breathing"),
            CalmHubCategory(R.string.calm_paint_title, R.drawable.calm_paint, "calm_paint")
        ).chunked(3)
    }

    TwinkleMenuHubScaffold(
        title = stringResource(R.string.category_calm),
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
