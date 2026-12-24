package ai.antigem.ui.vfx

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.R
import ai.antigem.i18n.L
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * The AntiGem opening animation: the VFX AI logo springs in with a shine sweep, sparkles rise
 * around it, the title letters appear one by one and a loading bar fills — then it fades into the
 * app. Tap anywhere to skip. (~1.8s, only on a fresh app start.)
 */
@Composable
fun VfxSplashScreen(modifier: Modifier = Modifier, onFinished: () -> Unit) {
    val scale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val bar = remember { Animatable(0f) }
    val sweep = remember { Animatable(-1.4f) }
    val letterProgress = remember { Animatable(0f) }
    val fadeOut = remember { Animatable(1f) }
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNs = System.nanoTime()
        launch {
            while (true) {
                androidx.compose.runtime.withFrameMillis { }
                timeSec = (System.nanoTime() - startNs) / 1_000_000_000f
            }
        }
        launch { logoAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        launch {
            scale.animateTo(1.06f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
            scale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch { sweep.animateTo(1.8f, tween(1500, delayMillis = 250, easing = LinearEasing)) }
        launch { letterProgress.animateTo(1f, tween(1050, delayMillis = 280, easing = LinearEasing)) }
        launch { bar.animateTo(1f, tween(1450, delayMillis = 150, easing = LinearEasing)) }
        delay(1680)
        fadeOut.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B1020))
            .clickable { onFinished() }
    ) {
        // rising sparkles behind everything
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colors = listOf(Color(0xFFFBBF24), Color(0xFFA78BFA), Color(0xFFF472B6), Color(0xFF7DD3FC), Color.White)
            for (i in 0 until 34) {
                val phase = ((timeSec * 0.085f) + i * 0.371f) % 1f
                val x = size.width * ((i * 37 % 100) / 100f) + sin(timeSec * 1.7f + i * 2.1f) * 14f
                val y = size.height * (1.08f - phase * 1.16f)
                val r = (2.2f + (i % 4) * 1.5f) * (0.5f + phase)
                val c = colors[i % colors.size]
                val a = (sin(phase * 3.14159f) * (0.25f + (i % 5) * 0.12f)).coerceIn(0f, 1f)
                if (i % 3 == 0 && r > 3.4f) {
                    drawSparkleStar(Offset(x, y), r * 1.9f, c.copy(alpha = a))
                } else {
                    drawCircle(c.copy(alpha = a), r, Offset(x, y))
                }
            }
            // two slow rotating glow arcs around the logo centre
            val cx = size.width / 2f
            val cy = size.height * 0.42f
            val radius = size.minDimension * 0.34f
            val rot = timeSec * 42f
            drawArc(Color(0xFFA78BFA).copy(alpha = 0.5f), rot, 70f, false, Offset(cx - radius, cy - radius), androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = Stroke(2.5f))
            drawArc(Color(0xFFFBBF24).copy(alpha = 0.45f), rot + 180f, 55f, false, Offset(cx - radius * 1.12f, cy - radius * 1.12f), androidx.compose.ui.geometry.Size(radius * 2.24f, radius * 2.24f), style = Stroke(2f))
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { this.alpha = fadeOut.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(232.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        this.alpha = logoAlpha.value
                    }
                    .clip(RoundedCornerShape(36.dp))
                    .background(Color.White)
            ) {
                Image(
                    painter = painterResource(R.drawable.vfx_ai_logo),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
                // shine sweep across the logo
                val sweepX = sweep.value * 230f
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(90.dp)
                        .offset(x = sweepX.dp)
                        .graphicsLayer { rotationZ = 18f }
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent)
                            )
                        )
                )
            }

            Spacer(Modifier.height(26.dp))

            // title letters stagger in
            val title = "VFX AI STUDIO"
            Row {
                title.forEachIndexed { index, ch ->
                    if (ch == ' ') {
                        Spacer(Modifier.width(10.dp))
                    } else {
                        val p = ((letterProgress.value - index * 0.055f) * 2.6f).coerceIn(0f, 1f)
                        Text(
                            text = ch.toString(),
                            color = Color.White.copy(alpha = p),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.offset(y = ((1f - p) * 14f).dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                L.vfx.studio.tagline,
                color = Color.White.copy(alpha = 0.75f * letterProgress.value),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 28.dp)
            )

            Spacer(Modifier.height(30.dp))
            Box(
                modifier = Modifier
                    .width(190.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(bar.value.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFA78BFA), Color(0xFFF472B6), Color(0xFFFBBF24))))
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkleStar(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticBezierTo(center.x, center.y, center.x + r, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y + r)
        quadraticBezierTo(center.x, center.y, center.x - r, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(path, color)
    drawCircle(color, r * 0.22f, center)
    // a soft halo
    drawCircle(color.copy(alpha = color.alpha * 0.35f), r * 0.55f, center)
    @Suppress("UNUSED_EXPRESSION")
    cos(0.0) + sin(0.0)
}
