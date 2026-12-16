package com.coredumped.project.features.calm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppBackButton
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.VideoPlayerComponent
import androidx.media3.common.Player
import com.coredumped.project.features.calm.fluid.FluidGLSurfaceView
import kotlinx.coroutines.delay
import com.coredumped.project.navigation.safePopBackStack

@Composable
fun FluidSimulationScreen(navController: NavController) {
    var showTutorial by remember { mutableStateOf(true) }
    var fluidView by remember { mutableStateOf<FluidGLSurfaceView?>(null) }
    var isSurfaceReady by remember { mutableStateOf(false) }
    var isGpuUnsupported by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, fluidView) {
        val view = fluidView
        if (view != null) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> view.onResume()
                    Lifecycle.Event.ON_PAUSE -> view.onPause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                view.onPause()
            }
        } else {
            onDispose {}
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isGpuUnsupported) {
            // This GPU can't run the fluid sim (e.g. Mali-4xx: no fragment highp / half-float
            // render targets). Show the calm looping ocean video rather than a black screen.
            VideoPlayerComponent(
                modifier = Modifier.fillMaxSize(),
                videoAssetPath = "calm_waves.mp4",
                autoPlay = true,
                onPlayerReady = { player ->
                    player.playWhenReady = true
                    player.repeatMode = Player.REPEAT_MODE_ONE
                }
            )
            AppBackButton(
                onClick = { navController.safePopBackStack() },
                modifier = Modifier.align(Alignment.TopStart)
            )
            return@Box
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                FluidGLSurfaceView(
                    context = ctx,
                    onSurfaceReady = { isSurfaceReady = true },
                    onUserTouch = { showTutorial = false },
                    onUnsupported = {
                        isGpuUnsupported = true
                        fluidView = null // drop lifecycle observer for the discarded GL view
                    }
                ).also { view ->
                    fluidView = view
                }
            },
            update = { view ->
                view.onUserTouch = { showTutorial = false }
                fluidView = view
            }
        )

        if (showTutorial && isSurfaceReady) {
            FluidDragTutorial(
                fluidView = fluidView,
                onComplete = { showTutorial = false }
            )
        }

        AppBackButton(
            onClick = { navController.safePopBackStack() },
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}

@Composable
private fun FluidDragTutorial(
    fluidView: FluidGLSurfaceView?,
    onComplete: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    val fingerX = remember { Animatable(0f) }
    val fingerY = remember { Animatable(screenHeightPx / 2f) }
    val fingerAlpha = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "finger_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "finger_pulse_scale"
    )

    DisposableEffect(fluidView) {
        onDispose {
            fluidView?.tutorialUp()
        }
    }

    LaunchedEffect(fluidView) {
        if (fluidView == null) return@LaunchedEffect

        val viewWidth = fluidView.width.takeIf { it > 0 }?.toFloat() ?: screenWidthPx
        val viewHeight = fluidView.height.takeIf { it > 0 }?.toFloat() ?: screenHeightPx

        val startX = viewWidth * 0.25f
        val endX = viewWidth * 0.75f
        val yPos = viewHeight / 2f

        try {
            fingerX.snapTo(startX)
            fingerY.snapTo(yPos)

            fingerAlpha.animateTo(1f, animationSpec = tween(100))
            delay(1000)

            // Animate swipe from left to right
            fluidView.tutorialDown(startX, yPos)
            fingerX.animateTo(endX, animationSpec = tween(durationMillis = 2500)) {
                fluidView.tutorialMove(this.value, yPos)
            }
            fluidView.tutorialUp()
            delay(100)

            // Animate swipe from right to left
            fluidView.tutorialDown(endX, yPos)
            fingerX.animateTo(startX, animationSpec = tween(durationMillis = 3500)) {
                fluidView.tutorialMove(this.value, yPos)
            }
            fluidView.tutorialUp()
            delay(100)

            fingerAlpha.animateTo(0f, animationSpec = tween(100))
            onComplete()
        } finally {
            fluidView.tutorialUp()
        }
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(fingerX.value.toInt(), fingerY.value.toInt()) }
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
                alpha = fingerAlpha.value
                translationX = -size.width / 2
                translationY = -size.height / 2
            }
    ) {
        val fingerIconSize = 56.dp
        Icon(
            imageVector = AppIcons.TouchApp,
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.3f),
            modifier = Modifier
                .size(fingerIconSize)
                .offset(2.dp, 2.dp)
        )
        Icon(
            imageVector = AppIcons.TouchApp,
            contentDescription = stringResource(R.string.tutorial_drag_finger),
            tint = Color.White,
            modifier = Modifier.size(fingerIconSize)
        )
    }
}
