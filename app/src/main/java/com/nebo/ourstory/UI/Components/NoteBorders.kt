package com.nebo.ourstory.UI.Components

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private fun dash(unit: Float) = PathEffect.dashPathEffect(floatArrayOf(5 * unit, 5 * unit))

// Anchor every bend to the top of the row. Changing wavelength would move the entire pattern.
fun Modifier.wavyLine(color: Color, progress: Float): Modifier = drawWithCache {
    val step = 10.dp.toPx()
    val bottom = size.height - 26.dp.toPx()
    val x = (14f - 12f * progress).dp.toPx()
    var amplitude = 6.dp.toPx() * (1f - progress)
    var y = 8.dp.toPx()
    val path = Path()
    path.moveTo(x, y)
    while (y < bottom) {
        val fraction = minOf(1f, (bottom - y) / step)
        val end = y + step * fraction
        path.quadraticTo(x + amplitude * fraction, (y + end) / 2,
            x + 2f * amplitude * fraction * (1f - fraction), end)
        amplitude = -amplitude
        y = end
    }
    val stroke = Stroke(2.dp.toPx())
    onDrawBehind { drawPath(path, color, style = stroke) }
}

@Composable
fun Modifier.animatedSelectionBorder(progress: Float, restingColor: Color? = null): Modifier {
    if (progress == 0f && restingColor == null) return this
    val seconds = if (progress > 0f) {
        rememberInfiniteTransition(label = "Border").animateFloat(
            0f, 3600f, infiniteRepeatable(tween(3600000, easing = LinearEasing)), label = "Elapsed"
        )
    } else null
    return drawWithCache {
        val radius = if (restingColor == null) 16.dp else 12.dp
        val path = Path().apply {
            addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(radius.toPx())))
        }
        val measure = seconds?.let { PathMeasure().apply { setPath(path, true) } }
        val pattern = dash(density)
        val base = Stroke(1.dp.toPx(), pathEffect = pattern)
        val highlight = Stroke(1.5.dp.toPx(), pathEffect = pattern)
        val colors = listOf(Color(0xFFFF2D55), Color(0xFFAF52DE), Color(0xFF007AFF), Color.Transparent)
        val selected = colors[1].copy(alpha = 0.4f)
        val color = lerp(restingColor ?: selected.copy(alpha = 0f), selected, progress)
        onDrawWithContent {
            drawContent()
            drawPath(path, color, style = base)
            if (seconds != null && measure != null && measure.length > 0) repeat(2) { index ->
                val distance = (seconds.value * 500.dp.toPx() + index * measure.length / 2) % measure.length
                val glow = Brush.radialGradient(colors, measure.getPosition(distance), 64.dp.toPx())
                drawPath(path, glow, alpha = progress, style = highlight)
            }
        }
    }
}
