package com.example.ui.drawing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomGridConfig
import com.example.data.local.GridDiagonalMode
import com.example.data.local.GridLabelFormatter
import com.example.data.local.GridLineStyle
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class GridSurfaceKind {
  REFERENCE,
  CANVAS,
}

@Composable
fun CustomGridOverlay(
  config: CustomGridConfig,
  surfaceKind: GridSurfaceKind,
  modifier: Modifier = Modifier,
  compactLabels: Boolean = false,
) {
  val shouldShow =
    when (surfaceKind) {
      GridSurfaceKind.REFERENCE -> config.shouldDisplayOnReference()
      GridSurfaceKind.CANVAS -> config.shouldDisplayOnCanvas()
    }
  val effectiveAlpha = config.effectiveAlpha()
  if (!shouldShow || effectiveAlpha <= 0.01f) return

  val textMeasurer = rememberTextMeasurer()
  val labelStyle =
    remember(compactLabels) {
      TextStyle(
        fontSize = if (compactLabels) 9.sp else 11.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }

  Canvas(
    modifier =
      modifier
        .fillMaxSize()
        .testTag(
          if (surfaceKind == GridSurfaceKind.REFERENCE) "custom_grid_overlay_reference"
          else "custom_grid_overlay_canvas"
        )
  ) {
    drawCustomGrid(
      config = config,
      effectiveAlpha = effectiveAlpha,
      textMeasurer = textMeasurer,
      labelStyle = labelStyle,
      compactLabels = compactLabels,
    )
  }
}

fun DrawScope.drawCustomGrid(
  config: CustomGridConfig,
  effectiveAlpha: Float,
  textMeasurer: TextMeasurer,
  labelStyle: TextStyle,
  compactLabels: Boolean = false,
) {
  if (size.width <= 1f || size.height <= 1f || effectiveAlpha <= 0.01f) return

  val rows = config.safeRows
  val cols = config.safeColumns
  val baseColor = Color(config.colorArgb)
  val primaryColor = baseColor.copy(alpha = effectiveAlpha)
  val secondaryColor = baseColor.copy(alpha = (effectiveAlpha * 0.65f).coerceIn(0.03f, 1f))
  val haloColor =
    if (luminanceOf(baseColor) > 0.6f) Color.Black.copy(alpha = effectiveAlpha * 0.35f)
    else Color.White.copy(alpha = effectiveAlpha * 0.32f)

  val strokePx = config.thicknessDp.coerceIn(0.5f, 4.0f).dp.toPx()
  val dashEffect =
    if (config.lineStyle == GridLineStyle.DASHED) {
      val dash = (6.dp.toPx()).coerceAtLeast(strokePx * 3f)
      val gap = (4.dp.toPx()).coerceAtLeast(strokePx * 2f)
      PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f)
    } else {
      null
    }

  fun drawStyledLine(start: Offset, end: Offset, color: Color, width: Float) {
    // Subtle contrast halo under main line so grids remain readable over dark & light values
    drawLine(
      color = haloColor,
      start = start,
      end = end,
      strokeWidth = width + 0.8.dp.toPx(),
      pathEffect = dashEffect,
    )
    drawLine(
      color = color,
      start = start,
      end = end,
      strokeWidth = width,
      pathEffect = dashEffect,
    )
  }

  clipRect {
    // 1. Orthogonal Column & Row Divisions
    for (c in 1 until cols) {
      val x = size.width * (c.toFloat() / cols.toFloat())
      drawStyledLine(Offset(x, 0f), Offset(x, size.height), primaryColor, strokePx)
    }
    for (r in 1 until rows) {
      val y = size.height * (r.toFloat() / rows.toFloat())
      drawStyledLine(Offset(0f, y), Offset(size.width, y), primaryColor, strokePx)
    }

    // 2. Diagonal Grid Geometry
    if (config.effectiveShowDiagonals()) {
      val diagWidth = (strokePx * 0.9f).coerceAtLeast(0.75.dp.toPx())
      when (config.diagonalMode) {
        GridDiagonalMode.NONE -> Unit
        GridDiagonalMode.MAIN -> {
          drawStyledLine(Offset(0f, 0f), Offset(size.width, size.height), secondaryColor, diagWidth)
        }
        GridDiagonalMode.OPPOSITE -> {
          drawStyledLine(Offset(size.width, 0f), Offset(0f, size.height), secondaryColor, diagWidth)
        }
        GridDiagonalMode.BOTH -> {
          drawStyledLine(Offset(0f, 0f), Offset(size.width, size.height), secondaryColor, diagWidth)
          drawStyledLine(Offset(size.width, 0f), Offset(0f, size.height), secondaryColor, diagWidth)
        }
        GridDiagonalMode.CELL_DIAGONALS -> {
          drawCellDiagonals(
            rows = rows,
            cols = cols,
            color = secondaryColor,
            width = (diagWidth * 0.85f).coerceAtLeast(0.6.dp.toPx()),
            drawLineFn = ::drawStyledLine,
          )
        }
        GridDiagonalMode.CUSTOM_ANGLE -> {
          val rad = Math.toRadians(config.customAngleDegrees.coerceIn(-85f, 85f).toDouble())
          val dx = cos(rad).toFloat()
          val dy = sin(rad).toFloat()
          val nx = -dy
          val ny = dx
          val cx = size.width / 2f
          val cy = size.height / 2f
          val cellW = size.width / cols.coerceAtLeast(1)
          val cellH = size.height / rows.coerceAtLeast(1)
          val spacing = minOf(cellW, cellH).coerceAtLeast(20.dp.toPx())
          val maxReach = hypot(size.width, size.height)
          val count = (maxReach / spacing).toInt().coerceIn(1, 36)
          for (k in -count..count) {
            val px = cx + nx * k * spacing
            val py = cy + ny * k * spacing
            val start = Offset(px - dx * maxReach, py - dy * maxReach)
            val end = Offset(px + dx * maxReach, py + dy * maxReach)
            drawStyledLine(start, end, secondaryColor, diagWidth)
          }
        }
        GridDiagonalMode.COMBINED -> {
          // Primary X armature
          drawStyledLine(Offset(0f, 0f), Offset(size.width, size.height), primaryColor, diagWidth)
          drawStyledLine(Offset(size.width, 0f), Offset(0f, size.height), primaryColor, diagWidth)
          // Combined cell diagonals at lighter weight
          drawCellDiagonals(
            rows = rows,
            cols = cols,
            color = secondaryColor.copy(alpha = (effectiveAlpha * 0.45f).coerceIn(0.03f, 0.85f)),
            width = (diagWidth * 0.72f).coerceAtLeast(0.5.dp.toPx()),
            drawLineFn = ::drawStyledLine,
          )
        }
      }
    }

    // 3. Outer Grid Border
    drawLine(primaryColor, Offset(0f, 0f), Offset(size.width, 0f), strokePx)
    drawLine(primaryColor, Offset(0f, size.height), Offset(size.width, size.height), strokePx)
    drawLine(primaryColor, Offset(0f, 0f), Offset(0f, size.height), strokePx)
    drawLine(primaryColor, Offset(size.width, 0f), Offset(size.width, size.height), strokePx)

    // 4. Row & Column Coordinate Labels
    if (config.effectiveShowLabels() && !compactLabels) {
      drawGridCoordinateLabels(
        config = config,
        rows = rows,
        cols = cols,
        effectiveAlpha = effectiveAlpha,
        baseColor = baseColor,
        textMeasurer = textMeasurer,
        labelStyle = labelStyle,
      )
    }
  }
}

private fun DrawScope.drawCellDiagonals(
  rows: Int,
  cols: Int,
  color: Color,
  width: Float,
  drawLineFn: (Offset, Offset, Color, Float) -> Unit,
) {
  val cellW = size.width / cols.coerceAtLeast(1)
  val cellH = size.height / rows.coerceAtLeast(1)
  for (r in 0 until rows) {
    val top = r * cellH
    val bottom = top + cellH
    for (c in 0 until cols) {
      val left = c * cellW
      val right = left + cellW
      drawLineFn(Offset(left, top), Offset(right, bottom), color, width)
      drawLineFn(Offset(right, top), Offset(left, bottom), color, width)
    }
  }
}

private fun DrawScope.drawGridCoordinateLabels(
  config: CustomGridConfig,
  rows: Int,
  cols: Int,
  effectiveAlpha: Float,
  baseColor: Color,
  textMeasurer: TextMeasurer,
  labelStyle: TextStyle,
) {
  val pillAlpha = (effectiveAlpha * 0.82f).coerceIn(0.18f, 0.90f)
  val isLightInk = luminanceOf(baseColor) > 0.6f
  val pillBg =
    if (isLightInk) Color(0xFF1A1917).copy(alpha = pillAlpha)
    else Color(0xFFFAF8F5).copy(alpha = pillAlpha)
  val pillTextColor =
    if (isLightInk) Color.White.copy(alpha = effectiveAlpha.coerceAtLeast(0.55f))
    else baseColor.copy(alpha = effectiveAlpha.coerceAtLeast(0.70f))

  val padH = 4.dp.toPx()
  val padV = 1.5.dp.toPx()
  val margin = 4.dp.toPx()
  val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

  val colStep = GridLabelFormatter.stepIntervalForCount(cols, maxLabels = 12)
  val colW = size.width / cols.coerceAtLeast(1)
  for (c in 0 until cols step colStep) {
    val label = GridLabelFormatter.columnLabel(c, config.labelMode) ?: continue
    val layout = textMeasurer.measure(label, style = labelStyle)
    val boxW = layout.size.width + padH * 2
    val boxH = layout.size.height + padV * 2
    val cx = (c + 0.5f) * colW
    val left = (cx - boxW / 2f).coerceIn(margin, (size.width - boxW - margin).coerceAtLeast(margin))
    val top = margin
    if (left + boxW <= size.width && top + boxH <= size.height) {
      drawRoundRect(pillBg, topLeft = Offset(left, top), size = Size(boxW, boxH), cornerRadius = corner)
      drawText(layout, color = pillTextColor, topLeft = Offset(left + padH, top + padV))
    }
  }

  val rowStep = GridLabelFormatter.stepIntervalForCount(rows, maxLabels = 12)
  val rowH = size.height / rows.coerceAtLeast(1)
  for (r in 0 until rows step rowStep) {
    val label = GridLabelFormatter.rowLabel(r, config.labelMode) ?: continue
    val layout = textMeasurer.measure(label, style = labelStyle)
    val boxW = layout.size.width + padH * 2
    val boxH = layout.size.height + padV * 2
    val cy = (r + 0.5f) * rowH
    val left = margin
    val top = (cy - boxH / 2f).coerceIn(margin * 2 + boxH, (size.height - boxH - margin).coerceAtLeast(margin))
    if (left + boxW <= size.width && top + boxH <= size.height) {
      drawRoundRect(pillBg, topLeft = Offset(left, top), size = Size(boxW, boxH), cornerRadius = corner)
      drawText(layout, color = pillTextColor, topLeft = Offset(left + padH, top + padV))
    }
  }
}

private fun luminanceOf(color: Color): Float =
  0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
