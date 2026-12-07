/*
 * FE Desktop Launcher - PC-Style Floating Window Container
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.luncher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlin.math.roundToInt

@Composable
fun FloatingModuleWindow(
    windowState: FloatingWindowState,
    isFocused: Boolean,
    maxWidthPx: Float,
    maxHeightPx: Float,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onResize: (dWidthDp: Float, dHeightDp: Float) -> Unit,
    content: @Composable () -> Unit
) {
    if (windowState.mode == WindowDisplayMode.MINIMIZED) return

    val density = LocalDensity.current
    val visualConfig = rememberNextVisualConfig()
    val cardBorder = rememberNextBorder()
    val isMaximized = windowState.mode == WindowDisplayMode.MAXIMIZED

    val windowShape = if (isMaximized) RoundedCornerShape(0.dp) else RoundedCornerShape(18.dp)
    val activeBorder = if (isMaximized) {
        null
    } else if (isFocused) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        cardBorder ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }

    val containerModifier = if (isMaximized) {
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    } else {
        Modifier
            .offset {
                IntOffset(
                    x = windowState.offsetX.roundToInt(),
                    y = windowState.offsetY.roundToInt()
                )
            }
            .width(windowState.widthDp.dp)
            .height(windowState.heightDp.dp)
    }

    Surface(
        onClick = onFocus,
        shape = windowShape,
        border = activeBorder,
        shadowElevation = if (isMaximized) 0.dp else if (isFocused) 14.dp else 6.dp,
        color = if (visualConfig.hasCustomBg) {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = containerModifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Desktop Window Title Bar: [Icon + Title] ........... [ - ] [ □ ] [ ✕ ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isFocused) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
                            }
                        )
                        .pointerInput(isMaximized, maxWidthPx, maxHeightPx) {
                            if (!isMaximized) {
                                detectDragGestures(
                                    onDragStart = { onFocus() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onDrag(dragAmount.x, dragAmount.y)
                                    }
                                )
                            }
                        }
                        .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = windowState.spec.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )

                    Text(
                        text = windowState.spec.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // [-] Minimize ke Taskbar/Dock
                    WindowCaptionButton(
                        icon = Icons.Filled.Remove,
                        contentDescription = "Minimize",
                        tint = MaterialTheme.colorScheme.onSurface,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                        onClick = onMinimize
                    )

                    // [□] Maximize / Restore
                    WindowCaptionButton(
                        icon = if (isMaximized) Icons.Filled.FilterNone else Icons.Filled.CropSquare,
                        contentDescription = if (isMaximized) "Restore" else "Maximize",
                        tint = MaterialTheme.colorScheme.onSurface,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                        onClick = onToggleMaximize
                    )

                    // [✕] Close Window
                    WindowCaptionButton(
                        icon = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color(0xFFFF5252),
                        containerColor = Color(0xFFFF5252).copy(alpha = 0.16f),
                        onClick = onClose
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                // Isi Modul Composable
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(
                            if (isMaximized) {
                                RoundedCornerShape(0.dp)
                            } else {
                                RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
                            }
                        )
                ) {
                    content()
                }
            }

            // Resize Handle di pojok kanan bawah saat mode FLOATING
            if (!isMaximized) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dW = with(density) { dragAmount.x.toDp().value }
                                    val dH = with(density) { dragAmount.y.toDp().value }
                                    onResize(dW, dH)
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowCaptionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier.size(26.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
