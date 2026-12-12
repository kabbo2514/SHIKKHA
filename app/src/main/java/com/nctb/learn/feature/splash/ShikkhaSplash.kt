package com.nctb.learn.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Colours taken from the app's own theme
private val Forest = Color(0xFF0E3B2E)
private val ForestLight = Color(0xFF165442)
private val Night = Color(0xFF0B1310)
private val Lime = Color(0xFFC6F24E)
private val Ivory = Color(0xFFEDF3EA)
private val Muted = Color(0xFF8FA196)
private val Track = Color(0xFF22322B)

// Petal outlines in a 1024 x 1024 design space; every petal grows from (512, 740)
private fun petal(tipY: Float, halfWidth: Float): Path = Path().apply {
    val base = 740f
    val k = 0.27f * (base - tipY)
    moveTo(512f, tipY)
    cubicTo(512f + halfWidth, tipY + k, 512f + halfWidth, base - k, 512f, base)
    cubicTo(512f - halfWidth, base - k, 512f - halfWidth, tipY + k, 512f, tipY)
    close()
}

/**
 * The opening screen, about 3.5 seconds.
 *
 * Calls [onFinished] once the animation and the progress bar have finished, so
 * the caller can hand over to the sign-in / home screen. The background is
 * always the same dark forest, so it looks the same on the dark and light
 * themes.
 *
 * [latinFont] and [banglaFont] default to the system families; pass
 * com.nctb.learn.ui.theme.Geist and .HindSiliguri from Fonts.kt for the
 * reference typefaces.
 */
@Composable
fun ShikkhaSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    latinFont: FontFamily = FontFamily.Default,
    banglaFont: FontFamily = FontFamily.Default,
) {
    val sides = remember { Animatable(0f) }
    val centre = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val bn = remember { Animatable(0f) }
    val bar = remember { Animatable(0f) }

    val sidePetal = remember { petal(tipY = 320f, halfWidth = 100f) }
    val centrePetal = remember { petal(tipY = 250f, halfWidth = 110f) }
    val limeBrush = remember {
        Brush.verticalGradient(
            listOf(Color(0xFFE4FA9A), Lime, Color(0xFF8FBF22)),
            startY = 250f, endY = 740f,
        )
    }
    val ivoryBrush = remember {
        Brush.verticalGradient(
            listOf(Color(0xFFF4F8F1), Color(0xFFB9C7BD)),
            startY = 320f, endY = 740f,
        )
    }

    LaunchedEffect(Unit) {
        launch { delay(300); sides.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 90f)) }
        launch { delay(700); centre.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 90f)) }
        launch { delay(1500); ring.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
        launch { delay(1300); text.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
        launch { delay(1550); bn.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
        launch { delay(1900); bar.animateTo(1f, tween(1500, easing = LinearEasing)) }
        delay(3600)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(ForestLight, Forest, Night))),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            Canvas(
                Modifier
                    .size(260.dp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
            ) {
                val s = size.minDimension / 1024f
                withTransform({ scale(s, s, Offset.Zero) }) {
                    val pivot = Offset(512f, 740f)

                    if (ring.value > 0f && ring.value < 1f) {
                        drawCircle(
                            color = Lime.copy(alpha = 0.55f * (1f - ring.value)),
                            radius = 105f + 300f * ring.value,
                            center = Offset(512f, 520f),
                            style = Stroke(width = 5f),
                        )
                    }

                    val a = sides.value.coerceIn(0f, 1f)
                    val grow = 0.25f + 0.75f * sides.value
                    listOf(-42f, 42f).forEach { deg ->
                        withTransform({
                            rotate(deg * sides.value, pivot)
                            scale(grow, grow, pivot)
                        }) { drawPath(sidePetal, ivoryBrush, alpha = a) }
                    }

                    val c = 0.2f + 0.8f * centre.value
                    withTransform({ scale(c, c, pivot) }) {
                        // cuts a thin gap around the centre petal
                        drawPath(centrePetal, Color.Black, style = Stroke(26f), blendMode = BlendMode.Clear)
                        drawPath(centrePetal, limeBrush, alpha = centre.value.coerceIn(0f, 1f))
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Shikkha",
                color = Ivory,
                fontSize = 36.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = latinFont,
                letterSpacing = 0.7.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = text.value
                    translationY = (1f - text.value) * 36f
                },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "শিক্ষা",
                color = Muted,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = banglaFont,
                modifier = Modifier.graphicsLayer {
                    alpha = bn.value
                    translationY = (1f - bn.value) * 36f
                },
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp)
                .width(110.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Track),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(bar.value)
                    .background(Lime),
            )
        }
    }
}