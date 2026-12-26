package com.nebo.ourstory.UI.Components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n

@Composable
fun BackButton(enabled: Boolean = true, onBack: () -> Unit) {
    val ink = LocalColors.current.textMulticolor
    val strings = LocalL10n.current
    IconButton(
        onClick = onBack,
        enabled = enabled,
        modifier = Modifier.size(48.dp).semantics { contentDescription = strings.back }
    ) {
        Canvas(Modifier.size(28.dp)) {
            val tip = Offset(size.width * 0.30f, center.y)
            val color = if (!enabled) ink.copy(alpha = 0.4f) else ink
            drawLine(color, tip, Offset(size.width * 0.67f, size.height * 0.13f), 3.dp.toPx(), StrokeCap.Round)
            drawLine(color, tip, Offset(size.width * 0.67f, size.height * 0.87f), 3.dp.toPx(), StrokeCap.Round)
        }
    }
}
