package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original vector-drawn BHARAT OS emblem combining a 24-spoke Dharma-inspired
 * precision wheel with a modern stylized diamond-window prism in tricolour hues.
 */
@Composable
fun BharatLogo(
    modifier: Modifier = Modifier,
    wheelRotationDeg: Float = 0f,
    glowAlpha: Float = 0.7f
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.45f

        // Ambient glow behind emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF9933).copy(alpha = 0.28f * glowAlpha),
                    Color(0xFF1D4ED8).copy(alpha = 0.18f * glowAlpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = radius * 1.35f
            ),
            radius = radius * 1.35f,
            center = Offset(cx, cy)
        )

        // Outer tricolour precision ring
        rotate(degrees = wheelRotationDeg, pivot = Offset(cx, cy)) {
            drawArc(
                color = Color(0xFFFF9933),
                startAngle = -140f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                style = Stroke(width = radius * 0.11f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFFF8FAFC),
                startAngle = -20f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                style = Stroke(width = radius * 0.11f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFF10B981),
                startAngle = 100f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                style = Stroke(width = radius * 0.11f, cap = StrokeCap.Round)
            )

            // 24 precision spokes inspired by the Ashoka Chakra
            val innerR = radius * 0.46f
            val outerR = radius * 0.78f
            for (i in 0 until 24) {
                val angleRad = Math.toRadians((i * 15.0))
                val start = Offset(
                    cx + (innerR * cos(angleRad)).toFloat(),
                    cy + (innerR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    cx + (outerR * cos(angleRad)).toFloat(),
                    cy + (outerR * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = Color(0xFF60A5FA).copy(alpha = 0.72f),
                    start = start,
                    end = end,
                    strokeWidth = radius * 0.032f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Inner window prism hub (4-pane geometric diamond)
        val hubR = radius * 0.40f
        drawCircle(
            color = Color(0xFF0A1224),
            radius = hubR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF93C5FD).copy(alpha = 0.65f),
            radius = hubR,
            center = Offset(cx, cy),
            style = Stroke(width = radius * 0.035f)
        )

        val paneGap = hubR * 0.11f
        val paneSize = hubR * 0.44f
        // Top-left saffron pane
        drawRoundRect(
            color = Color(0xFFFF9933),
            topLeft = Offset(cx - paneGap - paneSize, cy - paneGap - paneSize),
            size = androidx.compose.ui.geometry.Size(paneSize, paneSize),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(paneSize * 0.22f)
        )
        // Top-right white pane
        drawRoundRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(cx + paneGap, cy - paneGap - paneSize),
            size = androidx.compose.ui.geometry.Size(paneSize, paneSize),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(paneSize * 0.22f)
        )
        // Bottom-left white-blue pane
        drawRoundRect(
            color = Color(0xFF60A5FA),
            topLeft = Offset(cx - paneGap - paneSize, cy + paneGap),
            size = androidx.compose.ui.geometry.Size(paneSize, paneSize),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(paneSize * 0.22f)
        )
        // Bottom-right emerald pane
        drawRoundRect(
            color = Color(0xFF10B981),
            topLeft = Offset(cx + paneGap, cy + paneGap),
            size = androidx.compose.ui.geometry.Size(paneSize, paneSize),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(paneSize * 0.22f)
        )
    }
}

/**
 * Subtle tricolour light-ribbon accent bar used across boot & system headers.
 */
@Composable
fun TricolourLightRibbon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h * 0.6f)
            cubicTo(w * 0.28f, h * 0.1f, w * 0.68f, h * 0.95f, w, h * 0.4f)
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFFFF9933),
                    Color(0xFFF8FAFC),
                    Color(0xFF10B981)
                )
            ),
            style = Stroke(width = h.coerceAtLeast(4f) * 0.35f, cap = StrokeCap.Round)
        )
    }
}
