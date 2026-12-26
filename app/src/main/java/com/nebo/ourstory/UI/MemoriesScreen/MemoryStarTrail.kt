package com.nebo.ourstory.UI.MemoriesScreen

import android.animation.ValueAnimator
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Extensions.pickerColors
import com.nebo.ourstory.Services.LocalColors

private fun smooth(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

@Composable
internal fun MemoryStarTrail(count: Int, index: Int, modifier: Modifier = Modifier) {
    if (count < 1) return
    val colors = LocalColors.current
    val motion = ValueAnimator.areAnimatorsEnabled()
    val haptic = LocalHapticFeedback.current
    val target = index.coerceIn(0, count - 1)
    var from by remember(count) { mutableIntStateOf(target) }
    var to by remember(count) { mutableIntStateOf(target) }
    val elapsed = remember(count) { Animatable(880f) }
    LaunchedEffect(count, target, motion) {
        if (target == to) return@LaunchedEffect
        from = if (motion) to else target
        to = target
        if (!motion) return@LaunchedEffect
        elapsed.snapTo(0f)
        elapsed.animateTo(600f, tween(600, easing = LinearEasing))
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        elapsed.animateTo(880f, tween(280, easing = LinearEasing))
    }
    val pulse by if (motion) rememberInfiniteTransition(label = "Memory halo")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "Pulse") else remember { mutableFloatStateOf(0f) }
    Spacer(modifier.fillMaxWidth().semantics {
        if (count > 1) progressBarRangeInfo = ProgressBarRangeInfo(target + 1f, 1f..count.toFloat(), count - 2)
    }.drawWithCache {
        val w = size.width
        val h = size.height
        val radius = minOf(h * 0.36f, w / (2.1f + (count - 1) * 1.92f))
        val dx = if (count > 1) (w - 2 * radius) / (count - 1) else 0f
        val room = minOf(h / 2 - radius, dx * 0.55f)
        val nodes = List(count) { i ->
            Offset(if (count == 1) w / 2 else radius + dx * i,
                h / 2 + room * (0.38f - 0.76f * i / maxOf(1, count - 1)))
        }
        val trail = Path().apply {
            moveTo(nodes.first().x, nodes.first().y)
            for (i in 0 until count - 1) {
                val a = nodes[i]
                val b = nodes[i + 1]
                val bend = room * if (i % 2 == 0) -0.62f else 0.62f
                cubicTo(a.x + dx / 3, a.y + bend, b.x - dx / 3, b.y + bend, b.x, b.y)
            }
        }
        val dash = (radius / 24).coerceIn(0.42.dp.toPx(), 1.5.dp.toPx())
        val stroke = Stroke(dash, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * dash, 5 * dash)))
        val star = Path().apply {
            moveTo(0f, -1f)
            quadraticTo(0.09f, -0.08f, 1f, 0f)
            quadraticTo(0.09f, 0.08f, 0f, 1f)
            quadraticTo(-0.09f, 0.08f, -1f, 0f)
            quadraticTo(-0.09f, -0.08f, 0f, -1f)
            close()
        }
        val dust = minOf(w / 330, h / 104).coerceIn(0.65.dp.toPx(), 1.35.dp.toPx())
        onDrawBehind {
            if (radius <= 0f) return@onDrawBehind
            repeat(24) { i ->
                drawCircle(colors.textMulticolor.copy(alpha = 0.47f), (0.65f + i % 3 * 0.35f) * dust,
                    Offset(w * ((i * 43 + 7) % 97 + 2) / 101, h * ((i * i * 19 + 11 * i + 5) % 89 + 3) / 95))
            }
            val t = elapsed.value
            drawPath(trail, Color.Gray.copy(alpha = 0.72f), style = stroke)
            if (from != to && t > 200) {
                // Clip a second pass of the same path so that the dash positions never move.
                val start = nodes[from].x
                val end = start + (nodes[to].x - start) * smooth((t - 200) / 400)
                clipRect(left = minOf(start, end), right = maxOf(start, end)) {
                    drawPath(trail, Color.White, style = stroke)
                }
            }
            nodes.forEachIndexed { i, point ->
                val color = Color.pickerColors.getOrNull(i) ?: colors.memoryStar
                val amount = when {
                    t < 200 && i == from -> 1 - smooth(t / 200)
                    i == to -> smooth((t - 600) / 280)
                    else -> 0f
                }
                if (amount > 0f) {
                    val halo = radius * (0.82f + 0.18f * pulse)
                    val strength = amount * (0.42f + 0.45f * pulse)
                    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = strength),
                        color.copy(alpha = strength * 0.45f), color.copy(alpha = 0f)), point, halo), halo, point)
                }
                val r = radius * (0.37f + 0.3f * amount)
                translate(point.x, point.y) {
                    scale(r * 0.75f, r, Offset.Zero) { drawPath(star, color.copy(alpha = 0.65f + 0.35f * amount)) }
                }
            }
        }
    })
}
