package com.example.ui.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.model.DesktopWindow
import com.example.core.model.WindowSnapMode
import com.example.ui.theme.LocalBharatGlass
import kotlin.math.roundToInt

@Composable
fun DesktopWindowFrame(
    window: DesktopWindow,
    isFocused: Boolean,
    areaWidthDp: Float,
    areaHeightDp: Float,
    animationsEnabled: Boolean,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onSnap: (WindowSnapMode) -> Unit,
    onClose: () -> Unit,
    onMove: (deltaXDp: Float, deltaYDp: Float) -> Unit,
    onResize: (deltaWDp: Float, deltaHDp: Float) -> Unit,
    content: @Composable () -> Unit
) {
    val glass = LocalBharatGlass.current
    val density = LocalDensity.current
    val isCompactScreen = areaWidthDp < 580f

    val resolvedBounds = remember(window, areaWidthDp, areaHeightDp, isCompactScreen) {
        when (window.snapMode) {
            WindowSnapMode.FULLSCREEN, WindowSnapMode.MAXIMIZED -> {
                WindowBounds(0f, 0f, areaWidthDp, areaHeightDp)
            }
            WindowSnapMode.LEFT_HALF -> {
                if (isCompactScreen) {
                    WindowBounds(0f, 0f, areaWidthDp, areaHeightDp * 0.5f)
                } else {
                    WindowBounds(0f, 0f, areaWidthDp * 0.5f, areaHeightDp)
                }
            }
            WindowSnapMode.RIGHT_HALF -> {
                if (isCompactScreen) {
                    WindowBounds(0f, areaHeightDp * 0.5f, areaWidthDp, areaHeightDp * 0.5f)
                } else {
                    WindowBounds(areaWidthDp * 0.5f, 0f, areaWidthDp * 0.5f, areaHeightDp)
                }
            }
            WindowSnapMode.NONE -> {
                if (isCompactScreen) {
                    // On compact phones, adapt cleanly to available space while keeping slight desktop margin
                    val pad = 4f
                    WindowBounds(
                        x = pad,
                        y = pad,
                        w = (areaWidthDp - pad * 2f).coerceAtLeast(280f),
                        h = (areaHeightDp - pad * 2f).coerceAtLeast(260f)
                    )
                } else {
                    val w = window.widthDp.coerceIn(320f, areaWidthDp)
                    val h = window.heightDp.coerceIn(260f, areaHeightDp)
                    val x = window.xDp.coerceIn(0f, (areaWidthDp - 80f).coerceAtLeast(0f))
                    val y = window.yDp.coerceIn(0f, (areaHeightDp - 60f).coerceAtLeast(0f))
                    WindowBounds(x, y, w, h)
                }
            }
        }
    }

    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnResize by rememberUpdatedState(onResize)
    val currentOnFocus by rememberUpdatedState(onFocus)

    val cornerShape = if (window.isMaximizedOrFullscreen) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(14.dp)
    }

    AnimatedVisibility(
        visible = !window.isMinimized,
        enter = if (animationsEnabled) fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.94f) else fadeIn(tween(0)),
        exit = if (animationsEnabled) fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f) else fadeOut(tween(0)),
        modifier = Modifier
            .zIndex(window.zIndex.toFloat())
            .offset {
                with(density) {
                    IntOffset(resolvedBounds.x.dp.roundToPx(), resolvedBounds.y.dp.roundToPx())
                }
            }
            .width(resolvedBounds.w.dp)
            .height(resolvedBounds.h.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (isFocused) 18.dp else 6.dp,
                    shape = cornerShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .clip(cornerShape)
                .border(
                    width = if (isFocused) 1.4.dp else 1.dp,
                    color = if (isFocused) glass.accentPrimary.copy(alpha = 0.65f) else glass.glassBorder,
                    shape = cornerShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onFocus() }
                )
                .testTag("window_${window.appId.name}"),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = cornerShape
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Window Title Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(
                                if (isFocused) glass.windowChrome else glass.windowChrome.copy(alpha = 0.72f)
                            )
                            .pointerInput(window.instanceId, isCompactScreen) {
                                if (!isCompactScreen) {
                                    detectDragGestures(
                                        onDragStart = { currentOnFocus() },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            with(density) {
                                                currentOnMove(dragAmount.x.toDp().value, dragAmount.y.toDp().value)
                                            }
                                        }
                                    )
                                }
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(window.appId.accentColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = window.appId.icon,
                                contentDescription = null,
                                tint = window.appId.accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = window.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // Window snap & control buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isCompactScreen) {
                                WindowChromeButton(
                                    icon = Icons.Rounded.VerticalSplit,
                                    description = "Snap Left",
                                    tint = if (window.snapMode == WindowSnapMode.LEFT_HALF) glass.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { onSnap(WindowSnapMode.LEFT_HALF) }
                                )
                            }
                            WindowChromeButton(
                                icon = if (window.snapMode == WindowSnapMode.FULLSCREEN) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                description = "Fullscreen",
                                tint = if (window.snapMode == WindowSnapMode.FULLSCREEN) glass.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = onToggleFullscreen
                            )
                            WindowChromeButton(
                                icon = Icons.Rounded.Minimize,
                                description = "Minimize",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = onMinimize,
                                testTag = "minimize_${window.appId.name}"
                            )
                            WindowChromeButton(
                                icon = Icons.Rounded.CropSquare,
                                description = if (window.isMaximizedOrFullscreen) "Restore" else "Maximize",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = onToggleMaximize
                            )
                            WindowChromeButton(
                                icon = Icons.Rounded.Close,
                                description = "Close",
                                tint = Color(0xFFEF4444),
                                hoverBg = Color(0x28EF4444),
                                onClick = onClose,
                                testTag = "close_${window.appId.name}"
                            )
                        }
                    }

                    // Thin focus/accent divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                if (isFocused) glass.accentPrimary.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )

                    // App Content Area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        content()
                    }
                }

                // Bottom-right Resize Handle (desktop/tablet floating mode)
                if (!isCompactScreen && !window.isMaximizedOrFullscreen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .pointerHoverIcon(PointerIcon.Crosshair)
                            .pointerInput(window.instanceId) {
                                detectDragGestures(
                                    onDragStart = { currentOnFocus() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        with(density) {
                                            currentOnResize(dragAmount.x.toDp().value, dragAmount.y.toDp().value)
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(glass.accentPrimary.copy(alpha = 0.45f))
                        )
                    }
                }
            }
        }
    }
}

private data class WindowBounds(val x: Float, val y: Float, val w: Float, val h: Float)

@Composable
private fun WindowChromeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    hoverBg: Color = Color(0x18FFFFFF),
    testTag: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(hoverBg.copy(alpha = 0.15f))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}
