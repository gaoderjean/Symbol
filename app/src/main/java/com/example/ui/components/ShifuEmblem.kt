package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws the minimalist geometric "拾符" star-and-crescent emblem (Option 4) using Compose Canvas,
 * allowing instantaneous dynamic customization of both background color and line color.
 */
@Composable
fun ShifuEmblemBadge(
  bgColor: Color,
  lineColor: Color,
  size: Dp,
  shape: Shape = CircleShape,
  border: BorderStroke? = null,
  shadowElevation: Dp = 0.dp,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = shape,
    color = bgColor,
    border = border,
    shadowElevation = shadowElevation,
    modifier = modifier.size(size),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      ShifuEmblemCanvas(lineColor = lineColor, modifier = Modifier.fillMaxSize())
    }
  }
}

@Composable
fun ShifuEmblemCanvas(
  lineColor: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)
    val strokePx = (minDim * 0.032f).coerceAtLeast(1.5f)
    val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Butt, join = StrokeJoin.Miter)

    // 1. Outlined 4-point star at the top
    val starPath =
      Path().apply {
        moveTo(0.50f * w, 0.185f * h) // top tip
        lineTo(0.538f * w, 0.328f * h)
        lineTo(0.680f * w, 0.362f * h) // right tip
        lineTo(0.538f * w, 0.396f * h)
        lineTo(0.50f * w, 0.542f * h) // bottom tip
        lineTo(0.462f * w, 0.396f * h)
        lineTo(0.320f * w, 0.362f * h) // left tip
        lineTo(0.462f * w, 0.328f * h)
        close()
      }
    drawPath(path = starPath, color = lineColor, style = strokeStyle)

    // 2. Upper upward-opening crescent arc
    drawArc(
      color = lineColor,
      startAngle = 0f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(0.205f * w, 0.062f * h),
      size = Size(0.59f * w, 0.59f * h),
      style = strokeStyle,
    )

    // 3. Lower downward-opening intersecting arc
    drawArc(
      color = lineColor,
      startAngle = 180f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(0.205f * w, 0.505f * h),
      size = Size(0.59f * w, 0.59f * h),
      style = strokeStyle,
    )

    // 4. Centered bottom anchor dot
    drawCircle(
      color = lineColor,
      radius = minDim * 0.028f,
      center = Offset(0.50f * w, 0.798f * h),
    )
  }
}

val ShifuRoundedSquareShape = RoundedCornerShape(14.dp)
