package com.coredumped.project.features.iq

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.TwinkleMenuHubScaffold
import com.coredumped.project.common.components.TwinkleTileCard
import com.coredumped.project.navigation.safePopBackStack
import com.coredumped.project.navigation.safeNavigate

private data class IQHubCategory(
    @StringRes val labelRes: Int,
    @DrawableRes val imageResId: Int,
    val route: String
)

@Composable
fun IQScreen(navController: NavController) {
    val categories = remember {
        listOf(
            IQHubCategory(R.string.maths_0, R.drawable.maths_0, "maths_0"),
            IQHubCategory(R.string.maths_1, R.drawable.iq_hard_maths, "maths_1"),
            IQHubCategory(R.string.iq_test, R.drawable.iq_visual_quiz, "iq_test"),
            IQHubCategory(R.string.iq_memory_match_title, R.drawable.iq_memory_match, "memory_match"),
            IQHubCategory(R.string.iq_basket_sort_title, R.drawable.iq_basket_sort, "basket_sort")
        )
    }

    TwinkleMenuHubScaffold(
        title = stringResource(R.string.category_iq),
        onBack = { navController.safePopBackStack() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.76f),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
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
        }
    }
}
