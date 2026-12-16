package com.coredumped.project.features.daily_activity

import androidx.compose.runtime.Composable
import androidx.navigation.NavController

@Composable
fun SocializeScreen(navController: NavController) {
    DailyActivityVideoPlayer(
        videoAssetPath = "socialize_video.mp4",
        navController = navController
    )
}
