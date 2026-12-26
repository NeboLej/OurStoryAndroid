package com.nebo.ourstory.UI.Components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.Resources.Font.Font

@Composable
fun NewNoteToolbar(circleColors: List<Color>, onAddFriend: () -> Unit, onCalendar: () -> Unit) {
    val ink = LocalColors.current.textMulticolor
    val fill = Color.White.copy(alpha = if (ink == Color.Black) 0.6f else 0.15f)
    val strings = LocalL10n.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f, fill = false).glass(fill)
            .clickable(role = Role.Button, onClick = onAddFriend)
            .heightIn(min = 36.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(16.dp)) {
                scale(size.width / 16, pivot = Offset.Zero) {
                    drawCircle(ink, 3f, Offset(6f, 4f), style = Stroke(1.4f))
                    drawArc(ink, 180f, 180f, false, Offset(1f, 9f), Size(10f, 9f), style = Stroke(1.4f))
                    drawLine(ink, Offset(13f, 6f), Offset(13f, 12f), 1.4f)
                    drawLine(ink, Offset(10f, 9f), Offset(16f, 9f), 1.4f)
                }
            }
            Text(strings.tagFriendAction, Modifier.weight(1f, fill = false).padding(horizontal = 6.dp),
                style = Font.myMedium(14), color = ink)
            Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                circleColors.take(4).forEach { Box(Modifier.size(20.dp).background(it, CircleShape)) }
            }
        }
        Box(Modifier.size(36.dp).glass(fill).semantics { contentDescription = strings.calendar }
            .clickable(role = Role.Button, onClick = onCalendar), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(16.dp)) {
                scale(size.width / 16, pivot = Offset.Zero) { calendarIcon(ink) }
            }
        }
    }
}
