package com.coredumped.project.features.learning

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.TwinkleMenuHubScaffold
import com.coredumped.project.common.components.TwinkleTileCard
import kotlinx.coroutines.launch
import com.coredumped.project.navigation.safePopBackStack
import com.coredumped.project.navigation.safeNavigate

private data class LearningCategoryTile(
    @StringRes val labelRes: Int,
    @DrawableRes val imageResId: Int,
    val route: String,
    val contentScale: ContentScale = ContentScale.Crop
)

private const val PAGE_SIZE = 8
private const val ROW_SIZE = 4

@Composable
fun LearningScreen(navController: NavController) {
    val allCategories = remember {
        listOf(
            LearningCategoryTile(R.string.flashcards_native_letters, R.drawable.native_letters, "flashcards_native"),
            LearningCategoryTile(R.string.flashcards_numbers, R.drawable.numbers, "flashcards_numbers", ContentScale.Fit),
            LearningCategoryTile(R.string.time_learning_menu, R.drawable.clock_learning, "time_learning_menu", ContentScale.Fit),
            LearningCategoryTile(R.string.indian_money_title, R.drawable.indian_money, "indian_money"),
            LearningCategoryTile(R.string.traffic_safety_title, R.drawable.traffic_safety, "traffic_safety"),
            LearningCategoryTile(R.string.emotions_title, R.drawable.emotions_card, "emotions_learning"),
            LearningCategoryTile(R.string.flashcards_alphabets, R.drawable.alpha, "flashcards_alphabets", ContentScale.Fit),
            LearningCategoryTile(R.string.flashcards_fruits, R.drawable.mango, "flashcards_fruits", ContentScale.Fit),
            LearningCategoryTile(R.string.flashcards_animals, R.drawable.tiger, "flashcards_animals"),
            LearningCategoryTile(R.string.flashcards_vehicles, R.drawable.bus, "flashcards_vehicles"),
            LearningCategoryTile(R.string.flashcards_stationery, R.drawable.stationery, "flashcards_stationary", ContentScale.Fit),
            LearningCategoryTile(R.string.flashcards_days, R.drawable.days, "flashcards_days", ContentScale.Fit),
            LearningCategoryTile(R.string.flashcards_shapes, R.drawable.basicshapes, "flashcards_shapes", ContentScale.Fit),
            LearningCategoryTile(R.string.custom_cards_title, R.drawable.custom_cards, "custom_cards")
        )
    }
    val pages = remember(allCategories) { allCategories.chunked(PAGE_SIZE) }
    val pagerState = rememberPagerState(initialPage = 0) { pages.size }
    val scope = rememberCoroutineScope()

    TwinkleMenuHubScaffold(
        title = stringResource(R.string.category_learning),
        onBack = { navController.safePopBackStack() },
        endContent = {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.95f),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PagerArrowButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.previous_button),
                        enabled = pagerState.currentPage > 0,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(pages.size) { idx ->
                            val selected = idx == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .size(width = if (selected) 20.dp else 9.dp, height = 9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) Color(0xFF1565C0) else Color(0xFFCBD5E1)
                                    )
                            )
                        }
                    }
                    PagerArrowButton(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.next_button),
                        enabled = pagerState.currentPage < pages.lastIndex,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pages.lastIndex))
                            }
                        }
                    )
                }
            }
        }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val pageItems = pages[pageIndex]
            val rows = pageItems.chunked(ROW_SIZE)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rowItems.forEach { category ->
                            TwinkleTileCard(
                                label = stringResource(category.labelRes),
                                imageResId = category.imageResId,
                                imageContentScale = category.contentScale,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { navController.safeNavigate(category.route) }
                            )
                        }
                        repeat(ROW_SIZE - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (rows.size < 2) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PagerArrowButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
                if (enabled) MaterialTheme.colorScheme.primary else Color(0xFFE2E8F0)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) Color.White else Color(0xFF94A3B8),
            modifier = Modifier.size(22.dp)
        )
    }
}
