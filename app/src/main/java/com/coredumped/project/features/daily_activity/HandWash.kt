package com.coredumped.project.features.daily_activity

import androidx.compose.runtime.Composable
import androidx.navigation.NavController

@Composable
fun HandWashScreen(navController: NavController) {
    DailyActivityVideoPlayer(
        videoAssetPath = "hand_wash_video.mp4",
        navController = navController
    )
}
