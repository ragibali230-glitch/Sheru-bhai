package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.example.ui.theme.ObsidianBlack
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-resolution animated cinematic backdrop with:
 * - Subtle breathing zoom
 * - Joystick / tilt reactive parallax offset
 * - Dynamic recoil / explosion camera shake
 * - Warm sunlit lens flare & floating golden dust motes
 */
@Composable
fun CinematicBackdrop(
    resId: Int,
    contentDescription: String,
    parallaxX: Float = 0f,
    parallaxY: Float = 0f,
    extraZoom: Float = 1f,
    shakeX: Float = 0f,
    shakeY: Float = 0f,
    showSunFlare: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "backdrop_breath")
    val breath by inf.animateFloat(
        initialValue = 1.04f,
        targetValue = 1.095f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Reverse),
        label = "breath",
    )
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift",
    )

    val dustSeeds = remember {
        val rng = Random(786)
        List(22) { floatArrayOf(rng.nextFloat(), rng.nextFloat(), rng.nextFloat() * 3f + 1.5f, rng.nextFloat() * 6.28f) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        GuardedDrawableImage(
            resId = resId,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = breath * extraZoom
                    scaleX = s
                    scaleY = s
                    translationX = -parallaxX * 26f + shakeX
                    translationY = -parallaxY * 14f + shakeY
                },
        )

        if (showSunFlare) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sunX = size.width * (0.28f + sin(drift) * 0.04f)
                val sunY = size.height * 0.14f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x38FFF1B8), Color(0x16FFD66B), Color.Transparent),
                        center = Offset(sunX, sunY),
                        radius = size.maxDimension * 0.36f,
                    ),
                    radius = size.maxDimension * 0.36f,
                    center = Offset(sunX, sunY),
                )

                // Floating sunlit golden dust motes
                for (d in dustSeeds) {
                    val x = ((d[0] + sin(drift * 0.5f + d[3]) * 0.04f) % 1f + 1f) % 1f * size.width
                    val y = ((d[1] + cos(drift * 0.35f + d[3]) * 0.05f) % 1f + 1f) % 1f * size.height
                    val a = 0.22f + 0.24f * sin(drift * 2f + d[3])
                    drawCircle(
                        color = Color(0xFFFFE082).copy(alpha = a.coerceIn(0.08f, 0.45f)),
                        radius = d[2],
                        center = Offset(x, y),
                    )
                }
            }
        }
    }
}
