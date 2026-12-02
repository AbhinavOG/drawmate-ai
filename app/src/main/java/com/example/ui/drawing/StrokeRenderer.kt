package com.example.ui.drawing

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import com.example.data.local.DrawingLayerType
import com.example.data.local.DrawingStroke
import com.example.data.local.DrawingTool
import com.example.data.local.LayerState
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

object StrokeRenderer {

  /**
   * Renders all strokes belonging to [layerType] onto an offscreen transparent ARGB_8888 [bitmap].
   * Uses native Android Canvas + Paint so Eraser cleanly clears pixels only on that layer.
   */
  fun renderLayerToBitmap(
    bitmap: Bitmap,
    layerType: DrawingLayerType,
    strokes: List<DrawingStroke>,
    densityScale: Float,
  ) {
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
    val layerStrokes = strokes.filter { it.layer == layerType }
    if (layerStrokes.isEmpty()) return

    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        style = Paint.Style.FILL
      }

    for (stroke in layerStrokes) {
      drawStroke(canvas, paint, stroke, bitmap.width.toFloat(), bitmap.height.toFloat(), densityScale)
    }
  }

  /**
   * Composites background color and visible user layers onto [targetBitmap].
   */
  fun compositeLayers(
    targetBitmap: Bitmap,
    backgroundColorArgb: Long,
    layers: List<LayerState>,
    strokes: List<DrawingStroke>,
    densityScale: Float,
  ) {
    val w = targetBitmap.width
    val h = targetBitmap.height
    val canvas = Canvas(targetBitmap)
    canvas.drawColor(backgroundColorArgb.toInt())
    if (strokes.isEmpty()) return

    var scratch: Bitmap? = null
    val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val directPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    try {
      for (layer in layers) {
        if (!layer.isVisible) continue
        val layerStrokes = strokes.filter { it.layer == layer.type }
        if (layerStrokes.isEmpty()) continue

        val needsIsolation =
          layer.opacity < 0.99f || layerStrokes.any { it.tool == DrawingTool.ERASER }
        if (!needsIsolation) {
          for (stroke in layerStrokes) {
            drawStroke(canvas, directPaint, stroke, w.toFloat(), h.toFloat(), densityScale)
          }
        } else {
          val buf =
            scratch
              ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { scratch = it }
          renderLayerToBitmap(buf, layer.type, layerStrokes, densityScale)
          layerPaint.alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
          canvas.drawBitmap(buf, 0f, 0f, layerPaint)
        }
      }
    } finally {
      scratch?.recycle()
    }
  }

  fun drawStroke(
    canvas: Canvas,
    paint: Paint,
    stroke: DrawingStroke,
    canvasWidth: Float,
    canvasHeight: Float,
    densityScale: Float,
  ) {
    val points = stroke.points
    if (points.isEmpty()) return

    paint.reset()
    paint.isAntiAlias = true
    paint.strokeCap = Paint.Cap.ROUND
    paint.strokeJoin = Paint.Join.ROUND

    val baseWidthPx = (stroke.sizeDp * densityScale).coerceAtLeast(1f)
    val baseAlpha = stroke.opacity.coerceIn(0.02f, 1f)
    val textureAmount = stroke.texture.coerceIn(0f, 1f)

    if (stroke.tool == DrawingTool.ERASER) {
      paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
      paint.color = Color.TRANSPARENT
      paint.style = Paint.Style.STROKE
      if (points.size == 1) {
        val p = points[0]
        paint.style = Paint.Style.FILL
        canvas.drawCircle(p.x * canvasWidth, p.y * canvasHeight, (baseWidthPx * p.pressure).coerceAtLeast(1f) / 2f, paint)
        return
      }
      for (i in 1 until points.size) {
        val p0 = points[i - 1]
        val p1 = points[i]
        val w = baseWidthPx * ((p0.pressure + p1.pressure) * 0.5f).coerceIn(0.25f, 1.3f)
        paint.strokeWidth = w
        canvas.drawLine(
          p0.x * canvasWidth,
          p0.y * canvasHeight,
          p1.x * canvasWidth,
          p1.y * canvasHeight,
          paint,
        )
      }
      return
    }

    val baseColor = stroke.colorArgb.toInt()
    val r = Color.red(baseColor)
    val g = Color.green(baseColor)
    val b = Color.blue(baseColor)

    when (stroke.tool) {
      DrawingTool.CHARCOAL,
      DrawingTool.SOFT_PENCIL -> {
        drawTexturedGrainStroke(
          canvas = canvas,
          paint = paint,
          stroke = stroke,
          canvasWidth = canvasWidth,
          canvasHeight = canvasHeight,
          baseWidthPx = baseWidthPx,
          baseAlpha = baseAlpha,
          textureAmount = textureAmount,
          rgb = Triple(r, g, b),
          isCharcoal = stroke.tool == DrawingTool.CHARCOAL,
        )
      }
      DrawingTool.PENCIL,
      DrawingTool.HARD_PENCIL -> {
        drawGraphitePencilStroke(
          canvas = canvas,
          paint = paint,
          stroke = stroke,
          canvasWidth = canvasWidth,
          canvasHeight = canvasHeight,
          baseWidthPx = baseWidthPx,
          baseAlpha = baseAlpha,
          textureAmount = textureAmount,
          rgb = Triple(r, g, b),
          isHard = stroke.tool == DrawingTool.HARD_PENCIL,
        )
      }
      DrawingTool.MARKER -> {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.SQUARE
        paint.maskFilter = BlurMaskFilter((baseWidthPx * 0.12f).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
        paint.color = Color.argb((baseAlpha * 255f * 0.65f).roundToInt().coerceIn(8, 255), r, g, b)
        if (points.size == 1) {
          val p = points[0]
          val half = baseWidthPx * 0.45f
          canvas.drawRect(
            p.x * canvasWidth - half,
            p.y * canvasHeight - half,
            p.x * canvasWidth + half,
            p.y * canvasHeight + half,
            paint,
          )
        } else {
          for (i in 1 until points.size) {
            val p0 = points[i - 1]
            val p1 = points[i]
            val pAvg = ((p0.pressure + p1.pressure) * 0.5f).coerceIn(0.45f, 1.15f)
            paint.strokeWidth = baseWidthPx * (0.78f + pAvg * 0.25f)
            canvas.drawLine(
              p0.x * canvasWidth,
              p0.y * canvasHeight,
              p1.x * canvasWidth,
              p1.y * canvasHeight,
              paint,
            )
          }
        }
      }
      DrawingTool.BRUSH -> {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        val blurRadius = (baseWidthPx * (0.08f + textureAmount * 0.18f)).coerceAtLeast(0.5f)
        paint.maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
        if (points.size == 1) {
          val p = points[0]
          paint.style = Paint.Style.FILL
          paint.color = Color.argb((baseAlpha * p.pressure.coerceIn(0.25f, 1f) * 255f).roundToInt().coerceIn(8, 255), r, g, b)
          canvas.drawCircle(p.x * canvasWidth, p.y * canvasHeight, (baseWidthPx * p.pressure).coerceAtLeast(1.5f) / 2f, paint)
        } else {
          for (i in 1 until points.size) {
            val p0 = points[i - 1]
            val p1 = points[i]
            val pAvg = ((p0.pressure + p1.pressure) * 0.5f).coerceIn(0.18f, 1.35f)
            val alpha = (baseAlpha * (0.35f + pAvg * 0.65f) * 255f).roundToInt().coerceIn(8, 255)
            paint.color = Color.argb(alpha, r, g, b)
            paint.strokeWidth = (baseWidthPx * pAvg * 1.15f).coerceAtLeast(1.2f)
            canvas.drawLine(
              p0.x * canvasWidth,
              p0.y * canvasHeight,
              p1.x * canvasWidth,
              p1.y * canvasHeight,
              paint,
            )
          }
        }
      }
      DrawingTool.PEN,
      DrawingTool.BALLPOINT -> {
        val isBallpoint = stroke.tool == DrawingTool.BALLPOINT
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        if (points.size == 1) {
          val p = points[0]
          val pressureFactor = if (isBallpoint) p.pressure.coerceIn(0.3f, 1.0f) else p.pressure.coerceIn(0.5f, 1.15f)
          val alphaFactor = if (isBallpoint) (0.45f + p.pressure * 0.5f) else 1.0f
          paint.style = Paint.Style.FILL
          paint.color = Color.argb((baseAlpha * alphaFactor * 255f).roundToInt().coerceIn(10, 255), r, g, b)
          canvas.drawCircle(p.x * canvasWidth, p.y * canvasHeight, (baseWidthPx * pressureFactor).coerceAtLeast(1f) / 2f, paint)
        } else {
          for (i in 1 until points.size) {
            val p0 = points[i - 1]
            val p1 = points[i]
            val pAvg = ((p0.pressure + p1.pressure) * 0.5f)
            val widthFactor = if (isBallpoint) pAvg.coerceIn(0.35f, 1.05f) else pAvg.coerceIn(0.55f, 1.2f)
            val alphaFactor = if (isBallpoint) (0.38f + pAvg.coerceIn(0.1f, 1f) * 0.62f) else (0.78f + pAvg.coerceIn(0f, 1f) * 0.22f)
            paint.color = Color.argb((baseAlpha * alphaFactor * 255f).roundToInt().coerceIn(12, 255), r, g, b)
            paint.strokeWidth = (baseWidthPx * widthFactor).coerceAtLeast(0.9f)
            canvas.drawLine(
              p0.x * canvasWidth,
              p0.y * canvasHeight,
              p1.x * canvasWidth,
              p1.y * canvasHeight,
              paint,
            )
          }
        }
      }
    }
  }

  private fun drawGraphitePencilStroke(
    canvas: Canvas,
    paint: Paint,
    stroke: DrawingStroke,
    canvasWidth: Float,
    canvasHeight: Float,
    baseWidthPx: Float,
    baseAlpha: Float,
    textureAmount: Float,
    rgb: Triple<Int, Int, Int>,
    isHard: Boolean,
  ) {
    val (r, g, b) = rgb
    val points = stroke.points
    paint.style = Paint.Style.STROKE
    val grainSeed = stroke.id
    val rng = Random(grainSeed)

    if (points.size == 1) {
      val p = points[0]
      val alpha = (baseAlpha * p.pressure.coerceIn(0.25f, 1f) * (if (isHard) 0.72f else 0.88f) * 255f).roundToInt().coerceIn(10, 255)
      paint.style = Paint.Style.FILL
      paint.color = Color.argb(alpha, r, g, b)
      canvas.drawCircle(p.x * canvasWidth, p.y * canvasHeight, (baseWidthPx * p.pressure).coerceAtLeast(1f) / 2f, paint)
      return
    }

    for (i in 1 until points.size) {
      val p0 = points[i - 1]
      val p1 = points[i]
      val pAvg = ((p0.pressure + p1.pressure) * 0.5f).coerceIn(0.2f, 1.2f)
      val x0 = p0.x * canvasWidth
      val y0 = p0.y * canvasHeight
      val x1 = p1.x * canvasWidth
      val y1 = p1.y * canvasHeight

      val coreFactor = if (isHard) 0.7f else 0.82f
      val coreAlpha = (baseAlpha * (0.35f + pAvg * 0.6f) * coreFactor * 255f).roundToInt().coerceIn(8, 255)
      paint.style = Paint.Style.STROKE
      paint.strokeWidth = (baseWidthPx * pAvg * (if (isHard) 0.78f else 0.95f)).coerceAtLeast(0.8f)
      paint.color = Color.argb(coreAlpha, r, g, b)
      canvas.drawLine(x0, y0, x1, y1, paint)

      // Subtle graphite paper tooth speckles when texture > 0
      if (textureAmount > 0.05f) {
        val dist = hypot(x1 - x0, y1 - y0)
        val dots = ((dist / (baseWidthPx * 0.75f).coerceAtLeast(2f)) * (1f + textureAmount * 2f)).roundToInt().coerceIn(1, 10)
        paint.style = Paint.Style.FILL
        val grainAlpha = (coreAlpha * (0.35f + textureAmount * 0.4f)).roundToInt().coerceIn(6, 220)
        paint.color = Color.argb(grainAlpha, r, g, b)
        val spread = baseWidthPx * (0.3f + textureAmount * 0.45f)
        for (d in 0 until dots) {
          val t = rng.nextFloat()
          val gx = x0 + (x1 - x0) * t + (rng.nextFloat() - 0.5f) * spread
          val gy = y0 + (y1 - y0) * t + (rng.nextFloat() - 0.5f) * spread
          val dotRadius = (baseWidthPx * (0.12f + rng.nextFloat() * 0.16f)).coerceAtLeast(0.6f)
          canvas.drawCircle(gx, gy, dotRadius, paint)
        }
      }
    }
  }

  private fun drawTexturedGrainStroke(
    canvas: Canvas,
    paint: Paint,
    stroke: DrawingStroke,
    canvasWidth: Float,
    canvasHeight: Float,
    baseWidthPx: Float,
    baseAlpha: Float,
    textureAmount: Float,
    rgb: Triple<Int, Int, Int>,
    isCharcoal: Boolean,
  ) {
    val (r, g, b) = rgb
    val points = stroke.points
    val rng = Random(stroke.id)
    paint.style = Paint.Style.FILL
    if (isCharcoal) {
      paint.maskFilter = BlurMaskFilter((baseWidthPx * 0.12f).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
    }

    if (points.size == 1) {
      val p = points[0]
      val cx = p.x * canvasWidth
      val cy = p.y * canvasHeight
      val radius = (baseWidthPx * p.pressure.coerceIn(0.3f, 1.3f)) * 0.55f
      val count = if (isCharcoal) 12 else 7
      val alpha = (baseAlpha * 0.45f * 255f).roundToInt().coerceIn(8, 200)
      paint.color = Color.argb(alpha, r, g, b)
      repeat(count) {
        val dx = (rng.nextFloat() - 0.5f) * radius * 1.4f
        val dy = (rng.nextFloat() - 0.5f) * radius * 1.4f
        canvas.drawCircle(cx + dx, cy + dy, (radius * (0.25f + rng.nextFloat() * 0.35f)).coerceAtLeast(1f), paint)
      }
      return
    }

    for (i in 1 until points.size) {
      val p0 = points[i - 1]
      val p1 = points[i]
      val x0 = p0.x * canvasWidth
      val y0 = p0.y * canvasHeight
      val x1 = p1.x * canvasWidth
      val y1 = p1.y * canvasHeight
      val pAvg = ((p0.pressure + p1.pressure) * 0.5f).coerceIn(0.2f, 1.3f)
      val dist = hypot(x1 - x0, y1 - y0)
      val stepPx = (baseWidthPx * 0.28f).coerceAtLeast(2f)
      val steps = (dist / stepPx).roundToInt().coerceIn(1, 24)
      val spread = baseWidthPx * pAvg * (if (isCharcoal) 0.65f + textureAmount * 0.45f else 0.42f + textureAmount * 0.3f)
      val grainParticles = if (isCharcoal) (3 + (textureAmount * 6).roundToInt()) else (2 + (textureAmount * 4).roundToInt())

      // Soft under-pass so lines still read continuously
      paint.style = Paint.Style.STROKE
      paint.strokeWidth = (baseWidthPx * pAvg * 0.72f).coerceAtLeast(1.2f)
      val basePassAlpha =
        (baseAlpha * pAvg * (if (isCharcoal) 0.28f else 0.38f) * (1.1f - textureAmount * 0.35f) * 255f)
          .roundToInt()
          .coerceIn(6, 180)
      paint.color = Color.argb(basePassAlpha, r, g, b)
      canvas.drawLine(x0, y0, x1, y1, paint)

      // Organic textured tooth stipples
      paint.style = Paint.Style.FILL
      val speckAlpha = (baseAlpha * pAvg * (if (isCharcoal) 0.42f else 0.34f) * 255f).roundToInt().coerceIn(8, 220)
      paint.color = Color.argb(speckAlpha, r, g, b)
      for (s in 0 until steps) {
        val frac = s.toFloat() / steps.toFloat()
        val bx = x0 + (x1 - x0) * frac
        val by = y0 + (y1 - y0) * frac
        for (k in 0 until grainParticles) {
          val ox = (rng.nextFloat() - 0.5f) * spread
          val oy = (rng.nextFloat() - 0.5f) * spread
          val radius = (baseWidthPx * (0.08f + rng.nextFloat() * (if (isCharcoal) 0.2f else 0.14f))).coerceAtLeast(0.7f)
          canvas.drawCircle(bx + ox, by + oy, radius, paint)
        }
      }
    }
  }
}
