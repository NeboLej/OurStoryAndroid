package com.nebo.ourstory.UI.Components

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.scale
import com.nebo.ourstory.Services.LocalColors

@Composable
fun FluidGradient(color: Color) {
    val background = LocalColors.current.backgroundFill
    val light = background.luminance() > 0.5f
    val tint by animateColorAsState(color, tween(600), label = "Memory tint")
    val phase by if (ValueAnimator.areAnimatorsEnabled()) {
        rememberInfiniteTransition(label = "Fluid gradient").animateFloat(0f, 1f,
            infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "Drift")
    } else remember { mutableFloatStateOf(0f) }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(background)
        val p = phase
        val origin = Offset(size.width * (0.43f + 0.14f * p), size.height * (0.31f + 0.07f * p))
        val r = size.width * 0.85f
        val alpha = tint.alpha * 0.75f * (0.85f + 0.15f * p)
        val base = if (light) {
            val gray = 0.3f * tint.red + 0.59f * tint.green + 0.11f * tint.blue
            fun channel(c: Float) = (gray + (c - gray) * 1.55f - 0.07f).coerceIn(0f, 1f)
            Color(channel(tint.red), channel(tint.green), channel(tint.blue))
        } else tint
        val brush = Brush.radialGradient(0f to base.copy(alpha = alpha),
            0.35f to base.copy(alpha = alpha * if (light) 0.82f else 0.7f),
            0.7f to base.copy(alpha = alpha * if (light) 0.35f else 0.25f),
            1f to base.copy(alpha = 0f), center = origin, radius = r)
        scale(1f + 0.12f * p, 0.9f + 0.15f * p, origin) { drawCircle(brush, r, origin) }
    }
}
