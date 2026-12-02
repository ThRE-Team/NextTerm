/*
 * Kieboard - Interactive HSV & Hex Color Picker for ThRE Ecosystem
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.thre.ui.rememberNextBorder
import kotlin.math.roundToInt

fun formatKieboardHexColor(color: Int): String {
    return if (AndroidColor.alpha(color) == 255) {
        String.format("#%06X", 0xFFFFFF and color)
    } else {
        String.format("#%08X", color)
    }
}

@Composable
fun KieboardColorPickerField(
    title: String,
    currentColor: Int,
    fallbackPreviewColor: Int,
    isDefaultMode: Boolean,
    defaultModeLabel: String,
    presets: List<Int>,
    primaryTint: Color,
    secondaryTint: Color,
    onColorChanged: (Int) -> Unit,
    onResetToDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPickerDialog by remember { mutableStateOf(false) }
    val displayColor = if (currentColor != 0) currentColor else fallbackPreviewColor

    var hexText by remember(currentColor, isDefaultMode) {
        mutableStateOf(if (isDefaultMode) "" else formatKieboardHexColor(currentColor))
    }

    if (showPickerDialog) {
        KieboardColorPickerDialog(
            title = title,
            initialColor = displayColor,
            presets = presets,
            onDismiss = { showPickerDialog = false },
            onReset = {
                onResetToDefault()
                showPickerDialog = false
            },
            onConfirm = { pickedColor ->
                onColorChanged(pickedColor)
                showPickerDialog = false
            }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isDefaultMode) {
                    "Current mode: $defaultModeLabel"
                } else {
                    "Current mode: Custom (${formatKieboardHexColor(displayColor)})"
                },
                style = MaterialTheme.typography.bodySmall,
                color = secondaryTint,
                modifier = Modifier.weight(1f)
            )

            OutlinedButton(
                onClick = { showPickerDialog = true },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)),
                modifier = Modifier.height(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Colorize,
                    contentDescription = "Open Color Picker",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Pick Color",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Swatch Preview (Tap to open picker) + Hex Input + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(displayColor))
                    .border(
                        width = 1.75.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
                    .clickable { showPickerDialog = true }
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = "Pick Color",
                    tint = if (AndroidColor.luminance(displayColor) > 0.5f) {
                        Color.Black.copy(alpha = 0.72f)
                    } else {
                        Color.White.copy(alpha = 0.85f)
                    },
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedTextField(
                value = hexText,
                onValueChange = { raw ->
                    hexText = raw
                    val trimmed = raw.trim()
                    if (trimmed.isEmpty()) {
                        onResetToDefault()
                    } else {
                        val normalized = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
                        if (normalized.length == 7 || normalized.length == 9) {
                            runCatching { AndroidColor.parseColor(normalized) }.getOrNull()?.let { parsed ->
                                onColorChanged(parsed)
                            }
                        }
                    }
                },
                singleLine = true,
                label = { Text("Hex Color (empty = Default)") },
                placeholder = { Text(formatKieboardHexColor(fallbackPreviewColor)) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = primaryTint,
                    unfocusedTextColor = primaryTint,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                ),
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = onResetToDefault,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Reset Color",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Quick Preset Swatches
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            presets.forEach { presetColor ->
                val isSelected = !isDefaultMode && (presetColor and 0xFFFFFF) == (displayColor and 0xFFFFFF)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(presetColor))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                            },
                            shape = CircleShape
                        )
                        .clickable { onColorChanged(presetColor) }
                )
            }
        }
    }
}

@Composable
fun KieboardColorPickerDialog(
    title: String,
    initialColor: Int,
    presets: List<Int>,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor, it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var selectedColor by remember { mutableStateOf(initialColor) }
    var hexInput by remember { mutableStateOf(formatKieboardHexColor(initialColor)) }

    val cardBorder = rememberNextBorder()

    fun updateFromHsv(h: Float, s: Float, v: Float) {
        val clampedH = h.coerceIn(0f, 360f)
        val clampedS = s.coerceIn(0f, 1f)
        val clampedV = v.coerceIn(0f, 1f)
        hue = clampedH
        sat = clampedS
        value = clampedV
        val argb = AndroidColor.HSVToColor(floatArrayOf(clampedH, clampedS, clampedV))
        selectedColor = argb
        hexInput = formatKieboardHexColor(argb)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = cardBorder ?: BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    TextButton(
                        onClick = onReset,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "Reset",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // 2D Saturation & Brightness Touch Canvas
                KieboardSaturationValueCanvas(
                    hue = hue,
                    saturation = sat,
                    brightness = value,
                    onSatValueChanged = { nextS, nextV ->
                        updateFromHsv(hue, nextS, nextV)
                    }
                )

                // Spectrum Hue Bar
                KieboardHueBar(
                    hue = hue,
                    onHueChanged = { nextH ->
                        updateFromHsv(nextH, sat, value)
                    }
                )

                // Quick Preset Swatches
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    presets.forEach { presetArgb ->
                        val isMatch = (presetArgb and 0xFFFFFF) == (selectedColor and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(presetArgb))
                                .border(
                                    width = if (isMatch) 2.5.dp else 1.dp,
                                    color = if (isMatch) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                    },
                                    shape = CircleShape
                                )
                                .clickable {
                                    val hsv = FloatArray(3)
                                    AndroidColor.colorToHSV(presetArgb, hsv)
                                    hue = hsv[0]
                                    sat = hsv[1]
                                    value = hsv[2]
                                    selectedColor = presetArgb
                                    hexInput = formatKieboardHexColor(presetArgb)
                                }
                        )
                    }
                }

                // Live Preview Swatch + Hex Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(selectedColor))
                            .border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                    )

                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            var clean = raw.trim()
                            if (!clean.startsWith("#")) clean = "#$clean"
                            if (clean.length == 7 || clean.length == 9) {
                                runCatching { AndroidColor.parseColor(clean) }.getOrNull()?.let { parsed ->
                                    val hsv = FloatArray(3)
                                    AndroidColor.colorToHSV(parsed, hsv)
                                    hue = hsv[0]
                                    sat = hsv[1]
                                    value = hsv[2]
                                    selectedColor = parsed
                                }
                            }
                        },
                        singleLine = true,
                        label = { Text("Hex Code") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Fine-Tune HSV Sliders
                PickerHsvSliderRow(
                    label = "Hue (H)",
                    valueText = "${hue.roundToInt()}°",
                    value = hue,
                    valueRange = 0f..360f,
                    onValueChange = { updateFromHsv(it, sat, value) }
                )

                PickerHsvSliderRow(
                    label = "Saturation (S)",
                    valueText = "${(sat * 100).roundToInt()}%",
                    value = sat * 100f,
                    valueRange = 0f..100f,
                    onValueChange = { updateFromHsv(hue, it / 100f, value) }
                )

                PickerHsvSliderRow(
                    label = "Brightness (V)",
                    valueText = "${(value * 100).roundToInt()}%",
                    value = value * 100f,
                    valueRange = 0f..100f,
                    onValueChange = { updateFromHsv(hue, sat, it / 100f) }
                )

                // Dialog Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = { onConfirm(selectedColor) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = "Apply Color",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerHsvSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun KieboardSaturationValueCanvas(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onSatValueChanged: (Float, Float) -> Unit
) {
    val pureHueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), 1f, 1f)))
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val s = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val v = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onSatValueChanged(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val s = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val v = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onSatValueChanged(s, v)
                }
            }
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White, pureHueColor)
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black)
            )
        )

        val cx = saturation.coerceIn(0f, 1f) * size.width
        val cy = (1f - brightness.coerceIn(0f, 1f)) * size.height
        val point = Offset(cx, cy)

        drawCircle(
            color = Color.Black.copy(alpha = 0.6f),
            radius = 9.dp.toPx(),
            center = point,
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 7.dp.toPx(),
            center = point,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun KieboardHueBar(
    hue: Float,
    onHueChanged: (Float) -> Unit
) {
    val spectrumColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(CircleShape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val nextHue = ((offset.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                    onHueChanged(nextHue)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val nextHue = ((change.position.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                    onHueChanged(nextHue)
                }
            }
    ) {
        drawRect(
            brush = Brush.horizontalGradient(colors = spectrumColors)
        )

        val thumbX = (hue.coerceIn(0f, 360f) / 360f) * size.width
        val thumbCenter = Offset(thumbX, size.height / 2f)
        drawCircle(
            color = Color.Black.copy(alpha = 0.55f),
            radius = 9.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 2.5.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 7.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}
