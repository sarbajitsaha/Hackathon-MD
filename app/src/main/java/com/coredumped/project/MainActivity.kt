package com.coredumped.project

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.LocaleList
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.compose.rememberNavController
import com.coredumped.project.common.utils.BackgroundMusic
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.common.utils.findActivity
import com.coredumped.project.features.calm.CalmScreen
import com.coredumped.project.features.home.HomeScreen
import com.coredumped.project.features.learning.LearningScreen
import com.coredumped.project.navigation.AppNavigation
import java.util.Locale

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_ROUTE = "open_route"
    }

    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        SoundEffects.init(applicationContext)
        SpeechHelper.init(applicationContext)

        // Only honour the widget's deep-link on a fresh launch. On recreate() (language change)
        // or process restore the intent still carries the extra, which used to bounce the user
        // back to the ID Card screen.
        pendingRoute = if (savedInstanceState == null) intent?.getStringExtra(EXTRA_OPEN_ROUTE) else null
        intent?.removeExtra(EXTRA_OPEN_ROUTE)
        applyImmersiveMode()

        setContent {
            MaterialTheme {
                KeepScreenOn()
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(
                        openRoute = pendingRoute,
                        onOpenRouteConsumed = { pendingRoute = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_OPEN_ROUTE)?.let { route ->
            pendingRoute = route
        }
        intent.removeExtra(EXTRA_OPEN_ROUTE)
    }

    private fun applyImmersiveMode() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveMode()
        }
    }

    override fun onPause() {
        super.onPause()
        BackgroundMusic.pause(fromNavigation = false)
        SpeechHelper.stop()
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveMode()
        BackgroundMusic.resume()
    }

    override fun onDestroy() {
        if (isFinishing) {
            SpeechHelper.shutdown()
            SoundEffects.release()
        }
        super.onDestroy()
    }

    override fun attachBaseContext(base: Context) {
        val prefs = base.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val lang = prefs.getString("preferred_language", null)
        if (lang != null) {
            val locale = when (lang) {
                "bn" -> Locale.forLanguageTag("bn-IN")
                "hi" -> Locale.forLanguageTag("hi-IN")
                "en" -> Locale.forLanguageTag("en-IN")
                else -> Locale.forLanguageTag(lang)
            }
            Locale.setDefault(locale)
            val localeList = LocaleList(locale)
            val config = base.resources.configuration
            config.setLocales(localeList)
            super.attachBaseContext(base.createConfigurationContext(config))
        } else {
            super.attachBaseContext(base)
        }
    }
}

@Composable
fun KeepScreenOn() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Preview(
    showSystemUi = true,
    device = "spec:width=411dp,height=891dp,dpi=420,isRound=false,chinSize=0dp,orientation=landscape",
    showBackground = true,
    locale = "en",
    name = "HomeScreen English"
)
@Preview(
    showSystemUi = true,
    device = "spec:width=411dp,height=891dp,dpi=420,isRound=false,chinSize=0dp,orientation=landscape",
    showBackground = true,
    locale = "bn",
    name = "HomeScreen Bengali"
)
@Composable
fun HomeScreenPreview() {
    val mockNavController = rememberNavController()
    HomeScreen(navController = mockNavController)
}

@Preview(
    showSystemUi = true,
    device = "spec:width=411dp,height=891dp,dpi=420,isRound=false,chinSize=0dp,orientation=landscape",
    showBackground = true,
    locale = "en",
    name = "CalmScreen English"
)
@Composable
fun CalmScreenPreview() {
    val mockNavController = rememberNavController()
    CalmScreen(navController = mockNavController)
}

@Preview(
    showSystemUi = true,
    device = "spec:width=411dp,height=891dp,dpi=420,isRound=false,chinSize=0dp,orientation=landscape",
    showBackground = true,
    locale = "en",
    name = "LearningScreen English"
)
@Composable
fun LearningScreenPreview() {
    val mockNavController = rememberNavController()
    LearningScreen(navController = mockNavController)
}
