package com.nebo.ourstory.UI.Components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n

@Composable
fun HomeScreenToolbar(
    hasMemories: Boolean = false,
    onFriends: () -> Unit,
    onCalendar: () -> Unit,
    onMemories: () -> Unit,
    onSearch: () -> Unit,
    onNewNote: () -> Unit
) {
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val dark = colors.backgroundFill.luminance() < 0.5f
    Row(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                .union(WindowInsets(bottom = 16.dp)))
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(Modifier.weight(1f).padding(end = 12.dp)) {
            val compact = maxWidth < 252.dp
            Row(
                Modifier.heightIn(min = 64.dp)
                    .glass(Color.White.copy(alpha = if (dark) 0.14f else 0.55f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = if (compact) 10.dp else 20.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MenuItem(strings.friends, wide = true, onClick = onFriends) { ink ->
                    for (x in listOf(5f, 15f, 25f)) {
                        drawCircle(ink, 2.6f, Offset(x, 4.5f), style = Stroke(1.35f))
                        val shoulders = Path().apply {
                            moveTo(x - 4.2f, 14f)
                            cubicTo(x - 4.2f, 8f, x + 4.2f, 8f, x + 4.2f, 14f)
                            close()
                        }
                        drawPath(shoulders, ink, style = Stroke(1.25f))
                    }
                }
                MenuItem(strings.calendar, onClick = onCalendar) { ink ->
                    calendarIcon(ink)
                }
                MenuItem(strings.memories, accent = hasMemories, onClick = onMemories) { ink ->
                    sparkle(ink, 10f, 10f, 5.8f)
                    sparkle(ink, 3.2f, 5f, 3f)
                    sparkle(ink, 7.5f, 1.8f, 1.7f)
                }
                MenuItem(strings.search, onClick = onSearch) { ink ->
                    drawCircle(ink, 4.85f, Offset(6.7f, 6.7f), style = Stroke(1.6f))
                    drawLine(ink, Offset(10.3f, 10.3f), Offset(14.4f, 14.4f), 1.8f, StrokeCap.Round)
                }
            }
        }
        Box(
            Modifier.size(64.dp).glass(colors.myPrimaryColor).semantics {
                contentDescription = strings.newStory
            }.clickable(role = Role.Button, onClick = onNewNote),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(20.dp)) {
                val stroke = 2.dp.toPx()
                drawLine(Color.Black, Offset(stroke / 2, center.y), Offset(size.width - stroke / 2, center.y), stroke, StrokeCap.Round)
                drawLine(Color.Black, Offset(center.x, stroke / 2), Offset(center.x, size.height - stroke / 2), stroke, StrokeCap.Round)
            }
        }
    }
}

internal fun Modifier.glass(fill: Color, shape: Shape = CircleShape): Modifier {
    val edge = Brush.verticalGradient(listOf(
        Color.White.copy(alpha = 0.55f), Color.Transparent, Color.Black.copy(alpha = 0.22f)
    ))
    return shadow(3.dp, shape).clip(shape).background(fill).border(0.75.dp, edge, shape)
}

@Composable
private fun MenuItem(
    title: String,
    wide: Boolean = false,
    accent: Boolean = false,
    onClick: (() -> Unit)? = null,
    icon: DrawScope.(Color) -> Unit
) {
    val colors = LocalColors.current
    val ink = if (accent) colors.myAccentColor2 else colors.textMulticolor
    Column(
        if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
        else Modifier.semantics(mergeDescendants = true) { role = Role.Button; disabled() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Canvas(Modifier.size(if (wide) 30.dp else 16.dp, 16.dp)) {
            scale(size.height / 16f, pivot = Offset.Zero) { icon(ink) }
        }
        Text(title, style = Font.myMedium(10), color = colors.textMulticolor, maxLines = 1)
    }
}

private fun DrawScope.sparkle(color: Color, x: Float, y: Float, radius: Float) {
    val path = Path().apply {
        moveTo(x, y - radius)
        quadraticTo(x, y, x + radius, y)
        quadraticTo(x, y, x, y + radius)
        quadraticTo(x, y, x - radius, y)
        quadraticTo(x, y, x, y - radius)
    }
    drawPath(path, color)
}

internal fun DrawScope.calendarIcon(ink: Color) {
    drawRoundRect(ink, Offset(1.3f, 2f), Size(13.4f, 12f), CornerRadius(1.5f), Stroke(1.4f))
    drawRect(ink, Offset(1f, 2f), Size(14f, 2.6f))
    for (x in 0..2) for (y in 0..2) {
        drawCircle(ink, 0.6f, Offset(5f + 3f * x, 7f + 2.4f * y))
    }
}
