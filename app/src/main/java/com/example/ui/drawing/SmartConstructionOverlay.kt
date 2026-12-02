package com.example.ui.drawing

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ReferenceVisionAnalysis
import com.example.data.local.SmartLayerPrimitive
import com.example.data.local.SmartLayerState
import com.example.data.local.SmartLayerType
import com.example.data.local.SmartPrimitiveKind
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val RENDER_ORDER =
  listOf(
    SmartLayerType.BOUNDING_BOX,
    SmartLayerType.SHADOW_SHAPES,
    SmartLayerType.MIDTONES,
    SmartLayerType.OUTER_ENVELOPE,
    SmartLayerType.MAJOR_SHAPES,
    SmartLayerType.MAJOR_ANGLES,
    SmartLayerType.INTERNAL_DIVISIONS,
    SmartLayerType.REFINED_CONTOUR,
    SmartLayerType.DETAILS,
    SmartLayerType.LANDMARKS,
  )

@Composable
fun SmartConstructionOverlay(
  analysis: ReferenceVisionAnalysis?,
  smartLayers: List<SmartLayerState>,
  activeFocusLayers: Set<SmartLayerType> = emptySet(),
  showStepDemo: Boolean = true,
  showLightVector: Boolean = true,
  compactLabels: Boolean = false,
  surfaceTag: String = "smart_overlay",
  modifier: Modifier = Modifier,
) {
  if (analysis == null) return
  val hasAnyVisible = smartLayers.any { it.isVisible && it.primitives.isNotEmpty() }
  if (!hasAnyVisible && !showLightVector) return

  val pulseAlpha =
    if (showStepDemo && activeFocusLayers.isNotEmpty()) {
      val transition = rememberInfiniteTransition(label = "smart_step_pulse")
      val animated by
        transition.animateFloat(
          initialValue = 0.55f,
          targetValue = 1.0f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 1200),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "pulse_alpha",
        )
      animated
    } else {
      1f
    }

  val labelPaint =
    remember {
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 26f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    }
  val labelBgPaint =
    remember {
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(175, 22, 21, 19)
      }
    }

  val layerByType = remember(smartLayers) { smartLayers.associateBy { it.type } }

  Canvas(modifier = modifier.testTag(surfaceTag)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas

    val aspect = analysis.imageAspectRatio.coerceIn(0.25f, 4f)
    val containerAspect = size.width / size.height
    val drawW: Float
    val drawH: Float
    if (aspect > containerAspect) {
      drawW = size.width
      drawH = size.width / aspect
    } else {
      drawH = size.height
      drawW = size.height * aspect
    }
    val offsetX = (size.width - drawW) / 2f
    val offsetY = (size.height - drawH) / 2f

    fun mapPt(nx: Float, ny: Float): Offset =
      Offset(offsetX + nx * drawW, offsetY + ny * drawH)

    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()), 0f)
    val baseStrokePx = if (compactLabels) 1.2.dp.toPx() else 1.9.dp.toPx()

    RENDER_ORDER.forEach { layerType ->
      val layer = layerByType[layerType] ?: return@forEach
      val isStepSpotlight = showStepDemo && layerType in activeFocusLayers
      if (!layer.isVisible && !isStepSpotlight) return@forEach
      if (layer.primitives.isEmpty()) return@forEach

      val effectiveAlpha =
        if (isStepSpotlight) {
          (layer.opacity.coerceAtLeast(0.65f) * pulseAlpha).coerceIn(0.2f, 1f)
        } else if (showStepDemo && activeFocusLayers.isNotEmpty()) {
          (layer.opacity * 0.42f).coerceIn(0.05f, 1f)
        } else {
          layer.opacity.coerceIn(0.05f, 1f)
        }

      val baseColor = Color(layerType.colorArgb)
      val strokeWidth = if (isStepSpotlight) baseStrokePx * 1.45f else baseStrokePx

      layer.primitives.forEach { primitive ->
        drawSmartPrimitive(
          primitive = primitive,
          layerColor = baseColor,
          alpha = effectiveAlpha,
          strokeWidthPx = strokeWidth,
          isSpotlight = isStepSpotlight,
          dashEffect = dashEffect,
          mapPt = ::mapPt,
          drawW = drawW,
          drawH = drawH,
          compactLabels = compactLabels,
          labelPaint = labelPaint,
          labelBgPaint = labelBgPaint,
        )
      }
    }

    if (showLightVector) {
      val src = mapPt(analysis.lightSourceX, analysis.lightSourceY)
      val dst = mapPt(analysis.lightTargetX, analysis.lightTargetY)
      val lightColor = Color(0xFFF59E0B).copy(alpha = 0.90f)
      drawCircle(
        color = Color(0xFFFEF3C7).copy(alpha = 0.85f),
        radius = if (compactLabels) 4.dp.toPx() else 7.dp.toPx(),
        center = src,
      )
      drawCircle(
        color = lightColor,
        radius = if (compactLabels) 4.dp.toPx() else 7.dp.toPx(),
        center = src,
        style = Stroke(width = 1.6.dp.toPx()),
      )
      drawLine(
        color = lightColor,
        start = src,
        end = dst,
        strokeWidth = if (compactLabels) 1.4.dp.toPx() else 2.2.dp.toPx(),
        pathEffect = dashEffect,
        cap = StrokeCap.Round,
      )
      // Arrowhead near target
      val angle = atan2((dst.y - src.y).toDouble(), (dst.x - src.x).toDouble())
      val arrowLen = if (compactLabels) 6.dp.toPx() else 10.dp.toPx()
      val wing1 =
        Offset(
          dst.x - arrowLen * cos(angle - 0.45).toFloat(),
          dst.y - arrowLen * sin(angle - 0.45).toFloat(),
        )
      val wing2 =
        Offset(
          dst.x - arrowLen * cos(angle + 0.45).toFloat(),
          dst.y - arrowLen * sin(angle + 0.45).toFloat(),
        )
      drawLine(lightColor, dst, wing1, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
      drawLine(lightColor, dst, wing2, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
  }
}

private fun DrawScope.drawSmartPrimitive(
  primitive: SmartLayerPrimitive,
  layerColor: Color,
  alpha: Float,
  strokeWidthPx: Float,
  isSpotlight: Boolean,
  dashEffect: PathEffect,
  mapPt: (Float, Float) -> Offset,
  drawW: Float,
  drawH: Float,
  compactLabels: Boolean,
  labelPaint: Paint,
  labelBgPaint: Paint,
) {
  val strokeColor = layerColor.copy(alpha = alpha)
  val haloColor = Color.White.copy(alpha = (alpha * 0.55f).coerceIn(0f, 0.7f))
  val effect = if (primitive.dashed) dashEffect else null

  when (primitive.kind) {
    SmartPrimitiveKind.RECT -> {
      val pts = primitive.points
      if (pts.size >= 2) {
        val p1 = mapPt(pts[0].x, pts[0].y)
        val p2 = mapPt(pts[1].x, pts[1].y)
        val topLeft = Offset(minOf(p1.x, p2.x), minOf(p1.y, p2.y))
        val rectSize = Size(kotlin.math.abs(p2.x - p1.x), kotlin.math.abs(p2.y - p1.y))
        if (isSpotlight) {
          drawRect(
            color = haloColor,
            topLeft = topLeft,
            size = rectSize,
            style = Stroke(width = strokeWidthPx + 2.dp.toPx(), pathEffect = effect),
          )
        }
        drawRect(
          color = strokeColor,
          topLeft = topLeft,
          size = rectSize,
          style = Stroke(width = strokeWidthPx, pathEffect = effect),
        )
      }
    }
    SmartPrimitiveKind.LINE -> {
      val pts = primitive.points
      if (pts.size >= 2) {
        val start = mapPt(pts[0].x, pts[0].y)
        val end = mapPt(pts[1].x, pts[1].y)
        if (isSpotlight) {
          drawLine(
            color = haloColor,
            start = start,
            end = end,
            strokeWidth = strokeWidthPx + 2.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = effect,
          )
        }
        drawLine(
          color = strokeColor,
          start = start,
          end = end,
          strokeWidth = strokeWidthPx,
          cap = StrokeCap.Round,
          pathEffect = effect,
        )
      }
    }
    SmartPrimitiveKind.ELLIPSE -> {
      val center = mapPt(primitive.cx, primitive.cy)
      val rxPx = (primitive.rx * drawW).coerceAtLeast(2f)
      val ryPx = (primitive.ry * drawH).coerceAtLeast(2f)
      val topLeft = Offset(center.x - rxPx, center.y - ryPx)
      val ovalSize = Size(rxPx * 2f, ryPx * 2f)
      rotate(degrees = primitive.rotationDegrees, pivot = center) {
        if (primitive.filled) {
          drawOval(
            color = layerColor.copy(alpha = (alpha * 0.25f).coerceIn(0.05f, 0.45f)),
            topLeft = topLeft,
            size = ovalSize,
          )
        }
        if (isSpotlight) {
          drawOval(
            color = haloColor,
            topLeft = topLeft,
            size = ovalSize,
            style = Stroke(width = strokeWidthPx + 2.dp.toPx(), pathEffect = effect),
          )
        }
        drawOval(
          color = strokeColor,
          topLeft = topLeft,
          size = ovalSize,
          style = Stroke(width = strokeWidthPx, pathEffect = effect),
        )
      }
    }
    SmartPrimitiveKind.POLYGON -> {
      val pts = primitive.points
      if (pts.size >= 2) {
        val path = Path()
        val first = mapPt(pts.first().x, pts.first().y)
        path.moveTo(first.x, first.y)
        for (i in 1 until pts.size) {
          val p = mapPt(pts[i].x, pts[i].y)
          path.lineTo(p.x, p.y)
        }
        if (primitive.filled || pts.size >= 3) {
          path.close()
        }
        if (primitive.filled) {
          drawPath(
            path = path,
            color = layerColor.copy(alpha = (alpha * 0.30f).coerceIn(0.06f, 0.48f)),
          )
        }
        if (isSpotlight) {
          drawPath(
            path = path,
            color = haloColor,
            style =
              Stroke(
                width = strokeWidthPx + 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = effect,
              ),
          )
        }
        drawPath(
          path = path,
          color = strokeColor,
          style =
            Stroke(
              width = strokeWidthPx,
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
              pathEffect = effect,
            ),
        )
      }
    }
    SmartPrimitiveKind.POINT -> {
      val pt = primitive.points.firstOrNull()
      val px = pt?.x ?: primitive.cx
      val py = pt?.y ?: primitive.cy
      val pos = mapPt(px, py)
      val r = if (compactLabels) 3.dp.toPx() else if (isSpotlight) 6.dp.toPx() else 4.5.dp.toPx()
      drawCircle(color = Color.White.copy(alpha = alpha), radius = r + 1.5.dp.toPx(), center = pos)
      drawCircle(color = strokeColor, radius = r, center = pos)

      if (!compactLabels && primitive.label.isNotBlank()) {
        labelPaint.textSize = 10.dp.toPx()
        labelPaint.color = Color.White.copy(alpha = alpha).toArgb()
        val textW = labelPaint.measureText(primitive.label)
        val pad = 4.dp.toPx()
        val tx = (pos.x + r + 4.dp.toPx()).coerceAtMost((size.width - textW - pad * 2).coerceAtLeast(4f))
        val ty = (pos.y + 3.dp.toPx()).coerceIn(14.dp.toPx(), (size.height - 6.dp.toPx()).coerceAtLeast(16.dp.toPx()))
        drawContext.canvas.nativeCanvas.drawRoundRect(
          tx - pad,
          ty - labelPaint.textSize,
          tx + textW + pad,
          ty + pad * 0.7f,
          6f,
          6f,
          labelBgPaint,
        )
        drawContext.canvas.nativeCanvas.drawText(primitive.label, tx, ty, labelPaint)
      }
    }
  }
}
