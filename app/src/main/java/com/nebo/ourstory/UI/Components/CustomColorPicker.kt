package com.nebo.ourstory.UI.Components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Extensions.pickerColors
import com.nebo.ourstory.Extensions.toHex
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n

private val spectrum = (0..6).map { Color.hsv(it * 60f, 1f, 1f) }

@Composable
fun CustomColorPicker(
    selectedColor: Color,
    onSelect: (Color) -> Unit,
    onOpenCustom: () -> Unit = {}
) {
    val ink = LocalColors.current.textMulticolor
    val strings = LocalL10n.current
    val colors = Color.pickerColors
    var showCustom by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(2) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(6) cell@{ column ->
                    val index = row * 6 + column
                    if (index > colors.size) {
                        Spacer(Modifier.weight(1f))
                        return@cell
                    }
                    val color = colors.getOrNull(index)
                    val selected = if (color == null) selectedColor !in colors else color == selectedColor
                    val ring by animateFloatAsState(if (selected) 1f else 0f, tween(200), label = "Selection")
                    val label = if (color == null) strings.otherColor else "#${color.toHex()}"
                    Box(
                        Modifier.weight(1f).height(48.dp)
                            .semantics { contentDescription = label }
                            .selectable(selected, role = Role.RadioButton) {
                                if (color == null) {
                                    onOpenCustom()
                                    showCustom = true
                                } else onSelect(color)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.size(36.dp)) {
                            if (ring > 0f) drawCircle(ink.copy(alpha = 0.85f), style = Stroke(1.5.dp.toPx() * ring))
                            if (color != null) {
                                drawCircle(color, 13.dp.toPx())
                            } else {
                                drawCircle(Brush.sweepGradient(spectrum), 13.dp.toPx())
                                if (selected) drawCircle(selectedColor, 9.dp.toPx())
                            }
                        }
                    }
                }
            }
        }
    }
    if (showCustom) {
        ColorDialog(selectedColor, onDismiss = { showCustom = false }) {
            onSelect(it)
            showCustom = false
        }
    }
}

private fun Modifier.colorGesture(onChange: (Float, Float) -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        fun update(position: Offset) {
            onChange(
                (position.x / size.width).coerceIn(0f, 1f),
                (position.y / size.height).coerceIn(0f, 1f)
            )
        }
        val down = awaitFirstDown()
        update(down.position)
        down.consume()
        drag(down.id) {
            update(it.position)
            it.consume()
        }
    }
}

@Composable
private fun ColorDialog(color: Color, onDismiss: () -> Unit, onApply: (Color) -> Unit) {
    val strings = LocalL10n.current
    val initial = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) } }
    var hue by rememberSaveable { mutableFloatStateOf(initial[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(initial[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(initial[2]) }
    fun currentColor() = Color.hsv(hue, saturation, brightness)
    val preview = currentColor()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalColors.current.backgroundFill,
        title = { Text(strings.otherColor, style = Font.mySemiBold(20)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Canvas(
                    Modifier.fillMaxWidth().height(160.dp).testTag("saturationBrightness").colorGesture { x, y ->
                        saturation = x
                        brightness = 1f - y
                    }
                ) {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val inset = 11.dp.toPx()
                    val marker = Offset(
                        (saturation * size.width).coerceIn(inset, size.width - inset),
                        ((1f - brightness) * size.height).coerceIn(inset, size.height - inset)
                    )
                    drawCircle(Color.Black, 9.dp.toPx(), marker, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.White, 9.dp.toPx(), marker, style = Stroke(2.dp.toPx()))
                }
                Canvas(Modifier.fillMaxWidth().height(32.dp).testTag("hue").colorGesture { x, _ -> hue = x * 360f }) {
                    drawRect(Brush.horizontalGradient(spectrum))
                    val inset = 12.dp.toPx()
                    val x = (hue / 360f * size.width).coerceIn(inset, size.width - inset)
                    val marker = Offset(x, center.y)
                    drawCircle(Color.Black, 10.dp.toPx(), marker, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.White, 10.dp.toPx(), marker, style = Stroke(2.dp.toPx()))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).background(preview, CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Text("#${preview.toHex()}", style = Font.myMedium(16))
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(Color(currentColor().toArgb())) }) { Text(strings.apply) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
