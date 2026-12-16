package com.coredumped.project.features.calm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppBackButton
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.utils.SoundEffects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import com.coredumped.project.navigation.safePopBackStack

val bubbleColors = listOf(
    Color(0xFF00BFFF),
    Color(0xFFFF073A),
    Color(0xFFBF00FF),
    Color(0xFFFF9900),
    Color(0xFF39FF14),
    Color(0xFFFF4500),
    Color(0xFFFFFF00),
    Color(0xFF00F5D4),
    Color(0xFFF72585),
    Color(0xFFFF6B6B)
)

@Composable
fun PopBubbleScreen(navController: NavController) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    val screenWidth = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeight = with(density) { configuration.screenHeightDp.dp.toPx() }

    val minDimension = min(screenWidth, screenHeight)
    val minBubbleRadius = minDimension * 0.08f
    val maxBubbleRadius = minDimension * 0.12f

    LaunchedEffect(Unit) {
        SoundEffects.init(context)
    }

    val bubbles = remember { mutableStateListOf<Bubble>() }
    val particles = remember { mutableStateListOf<BubbleParticle>() }
    val coroutineScope = rememberCoroutineScope()
    val spawnDelay = remember { mutableLongStateOf(900L) }
    val lastPopTime = remember { mutableLongStateOf(0L) }
    val frameTick = remember { mutableLongStateOf(0L) }
    val showTutorial = remember { mutableStateOf(true) }
    val tutorialShown = remember { mutableStateOf(false) }

    val screenDimensions = remember(screenWidth, screenHeight) {
        ScreenDimensions(
            width = screenWidth,
            height = screenHeight,
            minRadius = minBubbleRadius,
            maxRadius = maxBubbleRadius
        )
    }

    // Frame-paced delta-time simulation loop (smooth across 30/60Hz budget devices)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                }
                val dtScale = (((frameNanos - lastNanos) / 16_666_667.0).toFloat()).coerceIn(0.25f, 2.5f)
                lastNanos = frameNanos

                val currentTime = System.currentTimeMillis()
                for (i in 0 until bubbles.size) {
                    val bubble = bubbles[i]
                    if (!bubble.isTutorial && !bubble.isPopping) {
                        bubble.y -= bubble.speed * dtScale
                    }
                }
                for (i in 0 until particles.size) {
                    val particle = particles[i]
                    particle.x += particle.vx * dtScale
                    particle.y += particle.vy * dtScale
                    particle.alpha -= 0.022f * dtScale
                }
                bubbles.removeAll { it.y + it.radius < 0f || (it.isPopping && it.scale.value <= 0f) }
                particles.removeAll { it.alpha <= 0f }

                val elapsedSincePop = currentTime - lastPopTime.longValue
                val popRate = if (elapsedSincePop in 1L..999L) 1000f / elapsedSincePop else 0f
                spawnDelay.longValue = (1000f - (popRate * 100f)).toLong().coerceIn(250L, 800L)
                frameTick.longValue = frameNanos
            }
        }
    }

    LaunchedEffect(screenDimensions) {
        while (true) {
            delay(spawnDelay.longValue)
            if (bubbles.size >= 14) continue
            val y = screenDimensions.height + 50f
            var attempts = 0
            var spawned = false
            while (attempts < 10 && !spawned) {
                attempts++
                val radius = Random.nextFloat() *
                    (screenDimensions.maxRadius - screenDimensions.minRadius) +
                    screenDimensions.minRadius
                val x = Random.nextFloat() * (screenDimensions.width - 2 * radius).coerceAtLeast(1f) + radius
                val minSpeed = screenDimensions.height * 0.004f
                val maxSpeed = screenDimensions.height * 0.01f
                val speed = Random.nextFloat() * (maxSpeed - minSpeed) + minSpeed
                val color = bubbleColors.random()
                val candidate = Bubble(x, y, radius, speed, color = color)
                if (!willCollideWithAny(candidate, bubbles)) {
                    bubbles.add(candidate)
                    spawned = true
                    if (!tutorialShown.value && bubbles.size == 1) {
                        delay(500)
                        tutorialShown.value = true
                    }
                }
            }
        }
    }

    fun popBubble(bubble: Bubble) {
        coroutineScope.launch {
            bubble.isPopping = true
            bubble.scale.animateTo(0f, animationSpec = tween(280))
        }
        val minParticleRadius = bubble.radius * 0.05f
        val maxParticleRadius = bubble.radius * 0.1f
        repeat(Random.nextInt(8, 12)) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val particleSpeed = Random.nextFloat() * 10f + 5f
            val vx = cos(angle) * particleSpeed
            val vy = sin(angle) * particleSpeed
            val particleRadius = Random.nextFloat() * (maxParticleRadius - minParticleRadius) + minParticleRadius
            particles.add(
                BubbleParticle(bubble.x, bubble.y, vx, vy, particleRadius, color = bubble.color)
            )
        }
        SoundEffects.playPop(context)
        lastPopTime.longValue = System.currentTimeMillis()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.pop_bubble_background),
            contentDescription = stringResource(R.string.calm_background_desc),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        for (i in bubbles.indices.reversed()) {
                            val bubble = bubbles[i]
                            if (!bubble.isPopping) {
                                val dist = sqrt(
                                    (offset.x - bubble.x).pow(2) + (offset.y - bubble.y).pow(2)
                                )
                                if (dist <= bubble.radius * 1.5f) {
                                    popBubble(bubble)
                                    if (showTutorial.value) {
                                        showTutorial.value = false
                                    }
                                    break
                                }
                            }
                        }
                    }
                }
        ) {
            frameTick.longValue // Observe frame tick to trigger redraw
            for (i in 0 until bubbles.size) {
                val bubble = bubbles[i]
                val alpha = if (bubble.isPopping) bubble.scale.value else 1f
                val scaledRadius = bubble.radius * bubble.scale.value

                if (scaledRadius > 0f) {
                    val center = Offset(bubble.x, bubble.y)

                    // Layered soft glow circles (avoids per-frame Brush.radialGradient allocations)
                    drawCircle(
                        color = bubble.color.copy(alpha = 0.14f * alpha),
                        radius = scaledRadius * 1.28f,
                        center = center
                    )
                    drawCircle(
                        color = bubble.color.copy(alpha = 0.24f * alpha),
                        radius = scaledRadius * 1.12f,
                        center = center
                    )

                    // Main bubble body
                    drawCircle(
                        color = bubble.color.copy(alpha = alpha * 0.9f),
                        radius = scaledRadius,
                        center = center
                    )

                    // Specular shine highlight
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.7f),
                        radius = scaledRadius / 3.5f,
                        center = center + Offset(-scaledRadius / 3f, -scaledRadius / 3f)
                    )
                }
            }
            for (i in 0 until particles.size) {
                val particle = particles[i]
                drawCircle(
                    color = particle.color.copy(alpha = (particle.alpha * 0.45f).coerceIn(0f, 1f)),
                    radius = particle.radius,
                    center = Offset(particle.x, particle.y)
                )
            }
        }

        AppBackButton(
            onClick = { navController.safePopBackStack() },
            modifier = Modifier.align(Alignment.TopStart)
        )

        if (showTutorial.value && bubbles.isNotEmpty() && tutorialShown.value) {
            TutorialFinger(
                bubbles = bubbles,
                onComplete = { showTutorial.value = false },
                onPopTutorialBubble = { popBubble(it) }
            )
        }
    }
}

data class ScreenDimensions(
    val width: Float,
    val height: Float,
    val minRadius: Float,
    val maxRadius: Float
)

@Composable
private fun TutorialFinger(
    bubbles: List<Bubble>,
    onComplete: () -> Unit,
    onPopTutorialBubble: (Bubble) -> Unit
) {
    if (bubbles.isEmpty()) return

    val tutorialBubble = remember { bubbles.first() }
    val targetX = tutorialBubble.x
    val targetY = tutorialBubble.y
    tutorialBubble.isTutorial = true

    val density = LocalDensity.current
    val fingerSize = with(density) { (tutorialBubble.radius * 0.9f).toDp() }.coerceIn(48.dp, 72.dp)
    val fingerSizePx = with(density) { fingerSize.toPx() }

    val fingerX = remember { Animatable(targetX + 200f) }
    val fingerY = remember { Animatable(targetY) }
    val fingerScale = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "fingerPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fingerPulse"
    )

    LaunchedEffect(Unit) {
        delay(300)
        launch { fingerX.animateTo(targetX, animationSpec = tween(1000)) }
        launch { fingerY.animateTo(targetY, animationSpec = tween(1000)) }
        delay(1000)
        fingerScale.animateTo(0.7f, animationSpec = tween(200))
        fingerScale.animateTo(1f, animationSpec = tween(200))
        onPopTutorialBubble(tutorialBubble)
        delay(800)
        fingerX.animateTo(fingerX.value + 300f, animationSpec = tween(500))
        delay(200)
        onComplete()
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (fingerX.value - fingerSizePx / 2f).toInt(),
                    (fingerY.value - fingerSizePx / 2f).toInt()
                )
            }
            .size(fingerSize)
            .graphicsLayer {
                scaleX = fingerScale.value * pulseScale
                scaleY = fingerScale.value * pulseScale
            }
    ) {
        Icon(
            imageVector = AppIcons.TouchApp,
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.3f),
            modifier = Modifier
                .size(fingerSize)
                .offset(2.dp, 2.dp)
        )
        Icon(
            imageVector = AppIcons.TouchApp,
            contentDescription = stringResource(R.string.tutorial_drag_finger),
            tint = Color.White,
            modifier = Modifier.size(fingerSize)
        )
    }
}

data class Bubble(
    var x: Float,
    var y: Float,
    var radius: Float,
    var speed: Float,
    val color: Color = bubbleColors.random(),
    val scale: Animatable<Float, AnimationVector1D> = Animatable(1f),
    var isPopping: Boolean = false,
    var isTutorial: Boolean = false
)

data class BubbleParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    val color: Color = bubbleColors.random(),
    var alpha: Float = 1f
)

private fun willCollideWithAny(newBubble: Bubble, existingBubbles: List<Bubble>): Boolean {
    for (existing in existingBubbles) {
        val dx = abs(newBubble.x - existing.x)
        val deltaY0 = newBubble.y - existing.y
        val relVel = existing.speed - newBubble.speed
        val rSum = newBubble.radius + existing.radius
        if (relVel < 0f) {
            if (dx < rSum) return true
        } else {
            val minDist = sqrt(dx.pow(2) + deltaY0.pow(2))
            if (minDist < rSum) return true
        }
    }
    return false
}
