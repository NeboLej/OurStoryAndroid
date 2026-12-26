package com.nebo.ourstory.UI.Components.StringSwipe

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Services.LocalColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp

internal object StringSwipe {
    fun canStart(x: Float, width: Int, left: Int, right: Int) =
        x >= left && x < width - right

    // Distances are in dp, velocity in dp/s. A short flick must finish in the drag direction.
    fun dayOffset(dx: Float, velocity: Float): Int {
        val distance = abs(dx)
        if (distance < 80f && (distance < 20f || abs(velocity) < 500f || dx * velocity <= 0f)) return 0
        return if (dx < 0f) 1 else -1
    }

    fun bend(distance: Float) = 60f * (1f - exp(-abs(distance) / 120f))
}

@Composable
internal fun Modifier.stringSwipe(
    enabled: Boolean,
    vertical: Boolean = false,
    canPull: (Int) -> Boolean = { true },
    onCommit: (Int) -> Unit
): Modifier {
    if (!enabled) return this
    val insets = WindowInsets.systemGestures
    val direction = LocalLayoutDirection.current
    val haptics = LocalHapticFeedback.current
    val color = LocalColors.current.myPrimaryColor
    val allowed by rememberUpdatedState(canPull)
    val commit by rememberUpdatedState(onCommit)
    val scope = rememberCoroutineScope()
    var bend by remember { mutableFloatStateOf(0f) }
    var anchor by remember { mutableFloatStateOf(0f) }
    var fromStart by remember { mutableStateOf(false) }
    return pointerInput(insets, direction, haptics, vertical) {
        var release: Job? = null
        try {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (!StringSwipe.canStart(down.position.x, size.width,
                        insets.getLeft(this, direction), insets.getRight(this, direction))) return@awaitEachGesture
                // Only an edge already visible at touch-down can initiate a pull.
                val previous = allowed(-1)
                val next = allowed(1)
                if (!previous && !next) return@awaitEachGesture
                val tracker = VelocityTracker()
                tracker.addPointerInputChange(down)
                var dragging = false
                var offset = 0
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                    if (change.id != down.id || change.isConsumed) break
                    tracker.addPointerInputChange(change)
                    val delta = change.position - down.position
                    val distance = if (vertical) delta.y else delta.x
                    val cross = if (vertical) delta.x else delta.y
                    val permitted = if (distance > 0) previous else next
                    if (!dragging) {
                        if (!change.pressed) break
                        if (delta.getDistance() < viewConfiguration.touchSlop) continue
                        if (!permitted || abs(distance) <= abs(cross)) break
                        release?.cancel()
                        dragging = true
                    }
                    change.consume()
                    if (!change.pressed) {
                        val velocity = tracker.calculateVelocity()
                        val speed = if (vertical) velocity.y else velocity.x
                        if (permitted) offset = StringSwipe.dayOffset(distance / density, speed / density)
                        break
                    }
                    fromStart = distance > 0
                    anchor = if (vertical) change.position.x else change.position.y
                    bend = if (permitted) StringSwipe.bend(distance / density) * density else 0f
                }
                if (!dragging) return@awaitEachGesture
                if (offset != 0 && allowed(offset)) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    commit(offset)
                }
                release = scope.launch {
                    animate(bend, 0f, animationSpec = spring(
                        dampingRatio = if (offset == 0) 0.7f else 0.45f, stiffness = 320f
                    )) { value, _ -> bend = value }
                }
            }
        } finally {
            release?.cancel()
            bend = 0f
        }
    }.drawWithContent {
        drawContent()
        val depth = bend
        if (depth <= 0f || scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@drawWithContent
        val length = if (vertical) size.width else size.height
        val edge = if (fromStart) 0f else if (vertical) size.height else size.width
        val peak = if (fromStart) depth else edge - depth
        val along = anchor.coerceIn(0f, length)
        val rest = length - along
        val path = Path().apply {
            if (vertical) {
                moveTo(0f, edge)
                cubicTo(along / 2, edge, along * 0.75f, peak, along, peak)
                cubicTo(along + rest / 4, peak, along + rest / 2, edge, length, edge)
            } else {
                moveTo(edge, 0f)
                cubicTo(edge, along / 2, peak, along * 0.75f, peak, along)
                cubicTo(peak, along + rest / 4, edge, along + rest / 2, edge, length)
            }
        }
        val opacity = (depth / 6.dp.toPx()).coerceIn(0f, 1f)
        drawPath(path, color, alpha = 0.15f * opacity)
        drawPath(path, color, alpha = opacity, style = Stroke(1.dp.toPx()))
    }
}
