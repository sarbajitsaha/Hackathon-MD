package com.coredumped.project.navigation

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.provider.Settings
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.coredumped.project.R
import com.coredumped.project.common.utils.AssetMediaHelper
import com.coredumped.project.common.utils.BackgroundMusic
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.features.calm.BreathingScreen
import com.coredumped.project.features.calm.CalmAudioScreen
import com.coredumped.project.features.calm.CalmScreen
import com.coredumped.project.features.calm.CalmVideoScreen
import com.coredumped.project.features.calm.DrawingPadScreen
import com.coredumped.project.features.calm.FluidSimulationScreen
import com.coredumped.project.features.calm.PopBubbleScreen
import com.coredumped.project.features.daily_activity.BrushScreen
import com.coredumped.project.features.daily_activity.DailyActivityScreen
import com.coredumped.project.features.daily_activity.HandWashScreen
import com.coredumped.project.features.daily_activity.MyIdCardScreen
import com.coredumped.project.features.daily_activity.RoutineChecklistScreen
import com.coredumped.project.features.daily_activity.SocializeScreen
import com.coredumped.project.features.home.HomeScreen
import com.coredumped.project.features.iq.BasketSortScreen
import com.coredumped.project.features.iq.IQScreen
import com.coredumped.project.features.iq.IQTestScreen
import com.coredumped.project.features.iq.Maths0Screen
import com.coredumped.project.features.iq.Maths1Screen
import com.coredumped.project.features.iq.MemoryMatchScreen
import com.coredumped.project.features.learning.CustomCardsScreen
import com.coredumped.project.features.learning.EmotionsScreen
import com.coredumped.project.features.learning.IndianMoneyScreen
import com.coredumped.project.features.learning.LearningScreen
import com.coredumped.project.features.learning.TrafficSafetyScreen
import com.coredumped.project.features.learning.flashcards.FlashCardDeckScreen
import com.coredumped.project.features.learning.flashcards.FlashCardDeckType
import com.coredumped.project.features.learning.time.AnalogClockLearningScreen
import com.coredumped.project.features.learning.time.MyDayScreen
import com.coredumped.project.features.learning.time.TimeDetectiveScreen
import com.coredumped.project.features.learning.time.TimeLearningMenuScreen
import com.coredumped.project.features.learning.time.VisualTimerScreen
import com.coredumped.project.features.settings.SettingsScreen
import com.coredumped.project.features.talk.TalkBoardScreen
import kotlinx.coroutines.delay

@Composable
fun AppNavigation(
    openRoute: String? = null,
    onOpenRouteConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }

    LaunchedEffect(openRoute) {
        if (openRoute == "idcard") {
            // Cold start (splash on stack): replace splash with home first.
            // Warm start (widget tapped while app is open): home is already the root, so don't
            // push a second copy on top of whatever screen the child is on.
            val homeOnStack = runCatching { navController.getBackStackEntry("home") }.isSuccess
            if (!homeOnStack) {
                navController.navigate("home") {
                    popUpTo("splash") { inclusive = true }
                    launchSingleTop = true
                }
            }
            navController.navigate("idcard") {
                popUpTo("home")
                launchSingleTop = true
            }
            onOpenRouteConsumed()
        }
    }

    // Play background music only on menu hubs, pausing automatically on interactive learning/calm/quiz screens
    val screensWithMusic = remember {
        setOf(
            "settings", "home",
            "daily_activity", "learning", "time_learning_menu", "calm", "iq"
        )
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(currentRoute) {
        SpeechHelper.stop()
        if (currentRoute in screensWithMusic) {
            BackgroundMusic.start(context, "background_music.mp3")
        } else {
            BackgroundMusic.pause(fromNavigation = true)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            BackgroundMusic.release()
        }
    }

    val animatorScale = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
    }

    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") {
            WelcomeScreen(navController = navController, prefs = prefs)
        }
        animatedComposable("settings", animatorScale) {
            SettingsScreen(navController)
        }
        animatedComposable("home", animatorScale) {
            HomeScreen(navController)
        }
        animatedComposable("daily_activity", animatorScale) {
            DailyActivityScreen(navController)
        }
        animatedComposable("brush", animatorScale) {
            BrushScreen(navController = navController)
        }
        animatedComposable("handwash", animatorScale) {
            HandWashScreen(navController = navController)
        }
        animatedComposable("socialize", animatorScale) {
            SocializeScreen(navController = navController)
        }
        animatedComposable("idcard", animatorScale) {
            MyIdCardScreen(navController = navController)
        }
        animatedComposable("routine_checklist", animatorScale) {
            RoutineChecklistScreen(navController = navController)
        }
        animatedComposable("talk_board", animatorScale) {
            TalkBoardScreen(navController = navController)
        }
        animatedComposable("learning", animatorScale) {
            LearningScreen(navController)
        }
        animatedComposable("time_learning_menu", animatorScale) {
            TimeLearningMenuScreen(navController)
        }
        animatedComposable("visual_timer", animatorScale) {
            VisualTimerScreen(navController)
        }
        animatedComposable("analog_clock", animatorScale) {
            AnalogClockLearningScreen(navController)
        }
        animatedComposable("my_day", animatorScale) {
            MyDayScreen(navController)
        }
        animatedComposable("time_detective", animatorScale) {
            TimeDetectiveScreen(navController)
        }
        animatedComposable("flashcards_native", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.NATIVE_ALPHABETS, navController)
        }
        animatedComposable("flashcards_alphabets", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.ALPHABETS, navController)
        }
        animatedComposable("flashcards_fruits", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.FRUITS, navController)
        }
        animatedComposable("flashcards_animals", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.ANIMALS, navController)
        }
        animatedComposable("flashcards_stationary", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.STATIONERY, navController)
        }
        animatedComposable("flashcards_days", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.DAYS, navController)
        }
        animatedComposable("flashcards_numbers", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.NUMBERS, navController)
        }
        animatedComposable("flashcards_shapes", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.SHAPES, navController)
        }
        animatedComposable("flashcards_vehicles", animatorScale) {
            FlashCardDeckScreen(FlashCardDeckType.VEHICLES, navController)
        }
        animatedComposable("indian_money", animatorScale) {
            IndianMoneyScreen(navController = navController)
        }
        animatedComposable("traffic_safety", animatorScale) {
            TrafficSafetyScreen(navController = navController)
        }
        animatedComposable("emotions_learning", animatorScale) {
            EmotionsScreen(navController = navController)
        }
        animatedComposable("custom_cards", animatorScale) {
            CustomCardsScreen(navController = navController)
        }
        animatedComposable("maths_0", animatorScale) {
            Maths0Screen(navController)
        }
        animatedComposable("maths_1", animatorScale) {
            Maths1Screen(navController)
        }
        animatedComposable("calm", animatorScale) {
            CalmScreen(navController)
        }
        animatedComposable("iq", animatorScale) {
            IQScreen(navController)
        }
        animatedComposable("iq_test", animatorScale) {
            IQTestScreen(navController)
        }
        animatedComposable("memory_match", animatorScale) {
            MemoryMatchScreen(navController)
        }
        animatedComposable("basket_sort", animatorScale) {
            BasketSortScreen(navController)
        }
        animatedComposable("fluid_simulation", animatorScale) {
            FluidSimulationScreen(navController = navController)
        }
        animatedComposable("calm_breathing", animatorScale) {
            BreathingScreen(navController = navController)
        }
        animatedComposable("calm_paint", animatorScale) {
            DrawingPadScreen(navController = navController)
        }
        animatedComposable("pop_bubble", animatorScale) {
            PopBubbleScreen(navController = navController)
        }
        animatedComposable("calm_audio", animatorScale) {
            CalmAudioScreen(navController = navController)
        }
        animatedComposable("calm_video", animatorScale) {
            CalmVideoScreen(navController = navController)
        }
    }
}

fun NavGraphBuilder.animatedComposable(
    route: String,
    scale: Float,
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        enterTransition = {
            if (scale == 0f) {
                null
            } else {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth },
                    animationSpec = tween(
                        durationMillis = (300 * scale).toInt().coerceAtLeast(100),
                        easing = LinearOutSlowInEasing
                    )
                ) + fadeIn(animationSpec = tween((150 * scale).toInt().coerceAtLeast(50)))
            }
        },
        exitTransition = {
            if (scale == 0f) {
                null
            } else {
                slideOutHorizontally(
                    targetOffsetX = { fullWidth -> -fullWidth },
                    animationSpec = tween(
                        durationMillis = (300 * scale).toInt().coerceAtLeast(100),
                        easing = LinearOutSlowInEasing
                    )
                ) + fadeOut(animationSpec = tween((150 * scale).toInt().coerceAtLeast(50)))
            }
        },
        popEnterTransition = {
            if (scale == 0f) {
                null
            } else {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth },
                    animationSpec = tween(
                        durationMillis = (300 * scale).toInt().coerceAtLeast(100),
                        easing = LinearOutSlowInEasing
                    )
                ) + fadeIn(animationSpec = tween((150 * scale).toInt().coerceAtLeast(50)))
            }
        },
        popExitTransition = {
            if (scale == 0f) {
                null
            } else {
                slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth },
                    animationSpec = tween(
                        durationMillis = (300 * scale).toInt().coerceAtLeast(100),
                        easing = LinearOutSlowInEasing
                    )
                ) + fadeOut(animationSpec = tween((150 * scale).toInt().coerceAtLeast(50)))
            }
        }
    ) { backStackEntry ->
        content(backStackEntry)
    }
}

@Composable
fun WelcomeScreen(navController: NavController, prefs: SharedPreferences) {
    val context = LocalContext.current
    var startAnimation by remember { mutableStateOf(false) }

    val alphaAnim = animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1500),
        label = "alpha"
    )

    val scaleAnim = animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.8f,
        animationSpec = tween(durationMillis = 1500),
        label = "scale"
    )

    DisposableEffect(Unit) {
        val welcomePlayer: MediaPlayer? = if (!BackgroundMusic.isMuted(context)) {
            AssetMediaHelper.createMediaPlayer(context, "welcome.mp3")?.apply { start() }
        } else {
            null
        }
        onDispose {
            try {
                if (welcomePlayer?.isPlaying == true) {
                    welcomePlayer.stop()
                }
                welcomePlayer?.release()
            } catch (_: IllegalStateException) {
                // Ignore
            }
        }
    }

    LaunchedEffect(Unit) {
        startAnimation = true
        delay(2200)

        val isLanguageSet = prefs.contains("preferred_language")
        val destination = if (isLanguageSet) "home" else "settings"

        navController.navigate(destination) {
            popUpTo("splash") {
                inclusive = true
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.welcome),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_icon),
                contentDescription = stringResource(id = R.string.app_name),
                modifier = Modifier.size(150.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(id = R.string.app_name),
                color = Color.Black,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
