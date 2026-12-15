package com.example.myapplication.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Custom Canvas helper to draw a security shield outline/fill
 */
fun DrawScope.drawShieldPath(
    color: Color,
    isStroke: Boolean = false,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    val path = Path().apply {
        moveTo(w * 0.5f, h * 0.05f) // Top tip
        cubicTo(
            w * 0.75f, h * 0.05f,
            w * 0.95f, h * 0.12f,
            w * 0.95f, h * 0.25f
        )
        cubicTo(
            w * 0.95f, h * 0.60f,
            w * 0.70f, h * 0.85f,
            w * 0.50f, h * 0.98f
        )
        cubicTo(
            w * 0.30f, h * 0.85f,
            w * 0.05f, h * 0.60f,
            w * 0.05f, h * 0.25f
        )
        cubicTo(
            w * 0.05f, h * 0.12f,
            w * 0.25f, h * 0.05f,
            w * 0.50f, h * 0.05f
        )
        close()
    }

    if (isStroke) {
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    } else {
        drawPath(path = path, color = color)
    }
}

/**
 * Custom Canvas helper to draw a checkmark
 */
fun DrawScope.drawCheckmarkPath(
    color: Color,
    strokeWidth: Float = 6f
) {
    val w = size.width
    val h = size.height

    val path = Path().apply {
        moveTo(w * 0.28f, h * 0.50f)
        lineTo(w * 0.45f, h * 0.68f)
        lineTo(w * 0.73f, h * 0.35f)
    }

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/**
 * Custom Canvas helper to draw a 4-point sparkle star
 */
fun DrawScope.drawSparkleStar(
    center: Offset,
    sizePx: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - sizePx)
        quadraticTo(center.x, center.y, center.x + sizePx, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + sizePx)
        quadraticTo(center.x, center.y, center.x - sizePx, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - sizePx)
        close()
    }
    drawPath(path = path, color = color)
}

/**
 * Custom Canvas helper to draw a news document card sheet
 */
fun DrawScope.drawDocumentSheet(
    fillColor: Color,
    lineColor: Color
) {
    val w = size.width
    val h = size.height

    drawRoundRect(
        color = fillColor,
        topLeft = Offset(0f, 0f),
        size = Size(w, h),
        cornerRadius = CornerRadius(16f, 16f)
    )

    drawRoundRect(
        color = lineColor.copy(alpha = 0.2f),
        topLeft = Offset(w * 0.25f, h * 0.15f),
        size = Size(w * 0.5f, h * 0.28f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    val lineY1 = h * 0.52f
    val lineY2 = h * 0.66f
    val lineY3 = h * 0.80f

    drawLine(
        color = lineColor,
        start = Offset(w * 0.20f, lineY1),
        end = Offset(w * 0.80f, lineY1),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = lineColor,
        start = Offset(w * 0.20f, lineY2),
        end = Offset(w * 0.70f, lineY2),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = lineColor,
        start = Offset(w * 0.20f, lineY3),
        end = Offset(w * 0.50f, lineY3),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
}

/**
 * Custom Canvas helper to draw AI Brain / Neural Network icon
 */
fun DrawScope.drawBrainIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    val pathLeft = Path().apply {
        moveTo(w * 0.50f, h * 0.18f)
        cubicTo(w * 0.30f, h * 0.15f, w * 0.15f, h * 0.30f, w * 0.15f, h * 0.50f)
        cubicTo(w * 0.15f, h * 0.65f, w * 0.25f, h * 0.80f, w * 0.45f, h * 0.85f)
        lineTo(w * 0.50f, h * 0.85f)
    }

    val pathRight = Path().apply {
        moveTo(w * 0.50f, h * 0.18f)
        cubicTo(w * 0.70f, h * 0.15f, w * 0.85f, h * 0.30f, w * 0.85f, h * 0.50f)
        cubicTo(w * 0.85f, h * 0.65f, w * 0.75f, h * 0.80f, w * 0.55f, h * 0.85f)
        lineTo(w * 0.50f, h * 0.85f)
    }

    val style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(path = pathLeft, color = color, style = style)
    drawPath(path = pathRight, color = color, style = style)

    drawLine(
        color = color,
        start = Offset(w * 0.50f, h * 0.22f),
        end = Offset(w * 0.50f, h * 0.80f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )

    drawCircle(color = color, radius = strokeWidth * 0.8f, center = Offset(w * 0.35f, h * 0.40f))
    drawCircle(color = color, radius = strokeWidth * 0.8f, center = Offset(w * 0.65f, h * 0.40f))
    drawCircle(color = color, radius = strokeWidth * 0.8f, center = Offset(w * 0.32f, h * 0.62f))
    drawCircle(color = color, radius = strokeWidth * 0.8f, center = Offset(w * 0.68f, h * 0.62f))
}

/**
 * Custom Canvas helper to draw Magnifying Glass Search Icon
 */
fun DrawScope.drawSearchIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    drawCircle(
        color = color,
        radius = w * 0.30f,
        center = Offset(w * 0.40f, h * 0.40f),
        style = Stroke(width = strokeWidth)
    )

    drawLine(
        color = color,
        start = Offset(w * 0.62f, h * 0.62f),
        end = Offset(w * 0.85f, h * 0.85f),
        strokeWidth = strokeWidth * 1.2f,
        cap = StrokeCap.Round
    )
}

/**
 * Custom Canvas helper to draw Security Lock Icon
 */
fun DrawScope.drawLockIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    val shacklePath = Path().apply {
        moveTo(w * 0.30f, h * 0.45f)
        lineTo(w * 0.30f, h * 0.30f)
        cubicTo(w * 0.30f, h * 0.12f, w * 0.70f, h * 0.12f, w * 0.70f, h * 0.30f)
        lineTo(w * 0.70f, h * 0.45f)
    }
    drawPath(
        path = shacklePath,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )

    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.20f, h * 0.42f),
        size = Size(w * 0.60f, h * 0.48f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = strokeWidth)
    )

    drawCircle(
        color = color,
        radius = strokeWidth * 1.2f,
        center = Offset(w * 0.50f, h * 0.62f)
    )
}

/**
 * Custom Canvas helper to draw Email Envelope Icon
 */
fun DrawScope.drawEmailIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.15f, h * 0.25f),
        size = Size(w * 0.70f, h * 0.50f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = strokeWidth)
    )

    val flapPath = Path().apply {
        moveTo(w * 0.18f, h * 0.28f)
        lineTo(w * 0.50f, h * 0.55f)
        lineTo(w * 0.82f, h * 0.28f)
    }
    drawPath(
        path = flapPath,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

/**
 * Custom Canvas helper to draw User Person Profile Icon
 */
fun DrawScope.drawPersonIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    drawCircle(
        color = color,
        radius = w * 0.22f,
        center = Offset(w * 0.50f, h * 0.32f),
        style = Stroke(width = strokeWidth)
    )

    val shouldersPath = Path().apply {
        moveTo(w * 0.18f, h * 0.82f)
        cubicTo(w * 0.20f, h * 0.60f, w * 0.80f, h * 0.60f, w * 0.82f, h * 0.82f)
    }
    drawPath(
        path = shouldersPath,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

/**
 * Custom Canvas helper to draw Globe / Language Icon
 */
fun DrawScope.drawGlobeIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    drawCircle(
        color = color,
        radius = w * 0.40f,
        center = Offset(w * 0.50f, h * 0.50f),
        style = Stroke(width = strokeWidth)
    )

    drawLine(
        color = color,
        start = Offset(w * 0.10f, h * 0.50f),
        end = Offset(w * 0.90f, h * 0.50f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )

    val ellipsePath = Path().apply {
        moveTo(w * 0.50f, h * 0.10f)
        cubicTo(w * 0.25f, h * 0.25f, w * 0.25f, h * 0.75f, w * 0.50f, h * 0.90f)
        cubicTo(w * 0.75f, h * 0.75f, w * 0.75f, h * 0.25f, w * 0.50f, h * 0.10f)
    }
    drawPath(
        path = ellipsePath,
        color = color,
        style = Stroke(width = strokeWidth)
    )
}

/**
 * Custom Canvas helper to draw Back Arrow Icon
 */
fun DrawScope.drawBackArrowIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    val path = Path().apply {
        moveTo(w * 0.65f, h * 0.25f)
        lineTo(w * 0.35f, h * 0.50f)
        lineTo(w * 0.65f, h * 0.75f)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Custom Canvas helper to draw URL Link Icon
 */
fun DrawScope.drawLinkIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    val path = Path().apply {
        moveTo(w * 0.35f, h * 0.65f)
        lineTo(w * 0.65f, h * 0.35f)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )

    drawCircle(
        color = color,
        radius = w * 0.18f,
        center = Offset(w * 0.30f, h * 0.70f),
        style = Stroke(width = strokeWidth)
    )
    drawCircle(
        color = color,
        radius = w * 0.18f,
        center = Offset(w * 0.70f, h * 0.30f),
        style = Stroke(width = strokeWidth)
    )
}

/**
 * Custom Canvas helper to draw History Counter Icon
 */
fun DrawScope.drawHistoryIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    val w = size.width
    val h = size.height

    drawCircle(
        color = color,
        radius = w * 0.35f,
        center = Offset(w * 0.50f, h * 0.50f),
        style = Stroke(width = strokeWidth)
    )

    val clockPath = Path().apply {
        moveTo(w * 0.50f, h * 0.25f)
        lineTo(w * 0.50f, h * 0.50f)
        lineTo(w * 0.68f, h * 0.50f)
    }
    drawPath(
        path = clockPath,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Custom Canvas helper to draw Shield Chart Analytics Icon
 */
fun DrawScope.drawAnalyticsShieldIcon(
    color: Color,
    strokeWidth: Float = 4f
) {
    drawShieldPath(color = color, isStroke = true, strokeWidth = strokeWidth)

    val w = size.width
    val h = size.height

    val chartPath = Path().apply {
        moveTo(w * 0.30f, h * 0.65f)
        lineTo(w * 0.45f, h * 0.52f)
        lineTo(w * 0.58f, h * 0.58f)
        lineTo(w * 0.72f, h * 0.38f)
    }
    drawPath(
        path = chartPath,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

enum class NavTabIcon {
    HOME,
    SCAN,
    TREND_SCORE,
    PROFILE,
    AI_ASSISTANT,
    HISTORY,
    TIPS
}

/**
 * Draws a modern, dual-tone Canvas vector icon for the bottom navigation bar.
 * One crisp vector emblem per navigation item with distinct active/inactive weights.
 */
fun DrawScope.drawNavTabIcon(
    icon: NavTabIcon,
    color: Color,
    isSelected: Boolean
) {
    val w = size.width
    val h = size.height
    val strokeW = if (isSelected) w * 0.088f else w * 0.076f
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val fillTint = color.copy(alpha = if (isSelected) 0.22f else 0f)

    when (icon) {
        NavTabIcon.HOME -> {
            val houseBody = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.44f)
                lineTo(w * 0.78f, h * 0.44f)
                lineTo(w * 0.78f, h * 0.84f)
                quadraticTo(w * 0.78f, h * 0.87f, w * 0.74f, h * 0.87f)
                lineTo(w * 0.26f, h * 0.87f)
                quadraticTo(w * 0.22f, h * 0.87f, w * 0.22f, h * 0.84f)
                lineTo(w * 0.22f, h * 0.44f)
                lineTo(w * 0.14f, h * 0.44f)
                close()
            }
            if (isSelected) {
                drawPath(path = houseBody, color = fillTint)
            }
            val roofPath = Path().apply {
                moveTo(w * 0.13f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.87f, h * 0.46f)
            }
            drawPath(path = roofPath, color = color, style = stroke)

            val wallPath = Path().apply {
                moveTo(w * 0.23f, h * 0.44f)
                lineTo(w * 0.23f, h * 0.83f)
                quadraticTo(w * 0.23f, h * 0.87f, w * 0.28f, h * 0.87f)
                lineTo(w * 0.72f, h * 0.87f)
                quadraticTo(w * 0.77f, h * 0.87f, w * 0.77f, h * 0.83f)
                lineTo(w * 0.77f, h * 0.44f)
            }
            drawPath(path = wallPath, color = color, style = stroke)

            // Minimal doorway arch
            val doorPath = Path().apply {
                moveTo(w * 0.42f, h * 0.87f)
                lineTo(w * 0.42f, h * 0.64f)
                quadraticTo(w * 0.50f, h * 0.57f, w * 0.58f, h * 0.64f)
                lineTo(w * 0.58f, h * 0.87f)
            }
            drawPath(path = doorPath, color = color, style = stroke)
        }

        NavTabIcon.SCAN -> {
            // Precision corner viewfinder brackets
            val corners = Path().apply {
                // Top-left
                moveTo(w * 0.15f, h * 0.34f)
                lineTo(w * 0.15f, h * 0.20f)
                quadraticTo(w * 0.15f, h * 0.15f, w * 0.20f, h * 0.15f)
                lineTo(w * 0.34f, h * 0.15f)
                // Top-right
                moveTo(w * 0.66f, h * 0.15f)
                lineTo(w * 0.80f, h * 0.15f)
                quadraticTo(w * 0.85f, h * 0.15f, w * 0.85f, h * 0.20f)
                lineTo(w * 0.85f, h * 0.34f)
                // Bottom-right
                moveTo(w * 0.85f, h * 0.66f)
                lineTo(w * 0.85f, h * 0.80f)
                quadraticTo(w * 0.85f, h * 0.85f, w * 0.80f, h * 0.85f)
                lineTo(w * 0.66f, h * 0.85f)
                // Bottom-left
                moveTo(w * 0.34f, h * 0.85f)
                lineTo(w * 0.20f, h * 0.85f)
                quadraticTo(w * 0.15f, h * 0.85f, w * 0.15f, h * 0.80f)
                lineTo(w * 0.15f, h * 0.66f)
            }
            drawPath(path = corners, color = color, style = stroke)

            val center = Offset(w * 0.50f, h * 0.50f)
            if (isSelected) {
                drawCircle(color = fillTint, radius = w * 0.20f, center = center)
            }
            drawCircle(color = color, radius = w * 0.19f, center = center, style = stroke)
            drawCircle(color = color, radius = w * 0.06f, center = center)
        }

        NavTabIcon.TREND_SCORE -> {
            val barW = w * 0.16f
            val r = CornerRadius(w * 0.05f, w * 0.05f)
            val b1 = Pair(Offset(w * 0.17f, h * 0.56f), Size(barW, h * 0.30f))
            val b2 = Pair(Offset(w * 0.42f, h * 0.38f), Size(barW, h * 0.48f))
            val b3 = Pair(Offset(w * 0.67f, h * 0.22f), Size(barW, h * 0.64f))
            if (isSelected) {
                drawRoundRect(color = fillTint, topLeft = b1.first, size = b1.second, cornerRadius = r)
                drawRoundRect(color = fillTint, topLeft = b2.first, size = b2.second, cornerRadius = r)
                drawRoundRect(color = color.copy(alpha = 0.36f), topLeft = b3.first, size = b3.second, cornerRadius = r)
            }
            drawRoundRect(color = color, topLeft = b1.first, size = b1.second, cornerRadius = r, style = stroke)
            drawRoundRect(color = color, topLeft = b2.first, size = b2.second, cornerRadius = r, style = stroke)
            drawRoundRect(color = color, topLeft = b3.first, size = b3.second, cornerRadius = r, style = stroke)

            // Trend curve accent above bars
            val arcPath = Path().apply {
                moveTo(w * 0.18f, h * 0.38f)
                quadraticTo(w * 0.44f, h * 0.22f, w * 0.60f, h * 0.14f)
            }
            drawPath(path = arcPath, color = color, style = stroke)
            drawCircle(color = color, radius = w * 0.05f, center = Offset(w * 0.75f, h * 0.12f))
        }

        NavTabIcon.PROFILE -> {
            val headCenter = Offset(w * 0.50f, h * 0.33f)
            val headRadius = w * 0.18f
            val shouldersPath = Path().apply {
                moveTo(w * 0.18f, h * 0.85f)
                cubicTo(w * 0.18f, h * 0.60f, w * 0.82f, h * 0.60f, w * 0.82f, h * 0.85f)
                close()
            }
            if (isSelected) {
                drawCircle(color = fillTint, radius = headRadius, center = headCenter)
                drawPath(path = shouldersPath, color = fillTint)
            }
            drawCircle(color = color, radius = headRadius, center = headCenter, style = stroke)
            val shouldersStroke = Path().apply {
                moveTo(w * 0.18f, h * 0.85f)
                cubicTo(w * 0.20f, h * 0.60f, w * 0.80f, h * 0.60f, w * 0.82f, h * 0.85f)
            }
            drawPath(path = shouldersStroke, color = color, style = stroke)
        }

        NavTabIcon.AI_ASSISTANT -> {
            // Primary 4-point neural star + secondary top-right micro sparkle
            val cx = w * 0.45f
            val cy = h * 0.54f
            val s = w * 0.32f
            val star = Path().apply {
                moveTo(cx, cy - s)
                quadraticTo(cx, cy, cx + s, cy)
                quadraticTo(cx, cy, cx, cy + s)
                quadraticTo(cx, cy, cx - s, cy)
                quadraticTo(cx, cy, cx, cy - s)
                close()
            }
            if (isSelected) {
                drawPath(path = star, color = fillTint)
            }
            drawPath(path = star, color = color, style = stroke)
            drawSparkleStar(center = Offset(w * 0.77f, h * 0.24f), sizePx = w * 0.13f, color = color)
        }

        NavTabIcon.HISTORY -> {
            val inset = w * 0.17f
            val arcSize = Size(w - inset * 2f, h - inset * 2f)
            if (isSelected) {
                drawCircle(color = fillTint, radius = w * 0.33f, center = Offset(w * 0.50f, h * 0.50f))
            }
            drawArc(
                color = color,
                startAngle = 145f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke
            )
            // Counter-clockwise arrow head near top-left
            val arrow = Path().apply {
                moveTo(w * 0.13f, h * 0.45f)
                lineTo(w * 0.21f, h * 0.31f)
                lineTo(w * 0.33f, h * 0.40f)
            }
            drawPath(path = arrow, color = color, style = stroke)

            // Clock hands
            val hands = Path().apply {
                moveTo(w * 0.50f, h * 0.33f)
                lineTo(w * 0.50f, h * 0.52f)
                lineTo(w * 0.64f, h * 0.59f)
            }
            drawPath(path = hands, color = color, style = stroke)
        }

        NavTabIcon.TIPS -> {
            val bulbCenter = Offset(w * 0.50f, h * 0.40f)
            if (isSelected) {
                drawCircle(color = fillTint, radius = w * 0.24f, center = bulbCenter)
            }
            drawArc(
                color = color,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(w * 0.26f, h * 0.16f),
                size = Size(w * 0.48f, h * 0.48f),
                style = stroke
            )
            val stem = Path().apply {
                moveTo(w * 0.34f, h * 0.58f)
                lineTo(w * 0.39f, h * 0.72f)
                lineTo(w * 0.61f, h * 0.72f)
                lineTo(w * 0.66f, h * 0.58f)
            }
            drawPath(path = stem, color = color, style = stroke)
            drawLine(
                color = color,
                start = Offset(w * 0.41f, h * 0.83f),
                end = Offset(w * 0.59f, h * 0.83f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}
