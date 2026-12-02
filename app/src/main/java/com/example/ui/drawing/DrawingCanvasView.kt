package com.example.ui.drawing

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.local.DrawingLayerType
import com.example.data.local.DrawingProjectData
import com.example.data.local.DrawingStroke
import com.example.data.local.DrawingTool
import com.example.data.local.GridOverlayMode
import com.example.data.local.ImagePrepConfig
import com.example.data.local.PracticeMode
import com.example.data.local.StrokePoint
import com.example.ui.theme.LocalStudioColors
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DrawingCanvasView(
  project: DrawingProjectData,
  preparedRefBitmap: Bitmap?,
  prepConfig: ImagePrepConfig,
  activeLayer: DrawingLayerType,
  activeTool: DrawingTool,
  activeColorArgb: Long,
  brushSizeDp: Float,
  brushOpacity: Float,
  brushTexture: Float,
  zoomScale: Float,
  panOffset: Offset,
  isPanZoomMode: Boolean,
  isQuickPeekingReference: Boolean,
  onTransformChange: (Float, Offset) -> Unit,
  onCommitStroke: (DrawingStroke) -> Unit,
  onPointerSample: (String, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  val density = LocalDensity.current

  val latestProject by rememberUpdatedState(project)
  val latestActiveLayer by rememberUpdatedState(activeLayer)
  val latestActiveTool by rememberUpdatedState(activeTool)
  val latestColor by rememberUpdatedState(activeColorArgb)
  val latestSize by rememberUpdatedState(brushSizeDp)
  val latestOpacity by rememberUpdatedState(brushOpacity)
  val latestTexture by rememberUpdatedState(brushTexture)
  val latestZoom by rememberUpdatedState(zoomScale)
  val latestPan by rememberUpdatedState(panOffset)
  val latestPanMode by rememberUpdatedState(isPanZoomMode)
  val latestOnCommit by rememberUpdatedState(onCommitStroke)
  val latestOnTransform by rememberUpdatedState(onTransformChange)
  val latestOnSample by rememberUpdatedState(onPointerSample)

  var paperSizePx by remember { mutableStateOf(IntSize.Zero) }
  var draftStroke by remember { mutableStateOf<DrawingStroke?>(null) }
  var draftTick by remember { mutableIntStateOf(0) }

  // Offscreen layer bitmaps cached per layer and re-rendered only when layer strokes change
  val layerBitmaps = remember { mutableStateMapOf<DrawingLayerType, Bitmap>() }
  val layerImageBitmaps = remember { mutableStateMapOf<DrawingLayerType, ImageBitmap>() }

  DisposableEffect(Unit) {
    onDispose {
      layerBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
      layerBitmaps.clear()
      layerImageBitmaps.clear()
    }
  }

  val layerStrokesMap =
    remember(project.strokes) { project.strokes.groupBy { it.layer } }

  LaunchedEffect(paperSizePx, layerStrokesMap) {
    val w = paperSizePx.width
    val h = paperSizePx.height
    if (w <= 0 || h <= 0) return@LaunchedEffect
    val bitmapDensityScale = w / 420f
    DrawingLayerType.entries.forEach { layerType ->
      val existing = layerBitmaps[layerType]
      val bmp =
        if (existing != null && existing.width == w && existing.height == h && !existing.isRecycled) {
          existing
        } else {
          existing?.recycle()
          Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { layerBitmaps[layerType] = it }
        }
      StrokeRenderer.renderLayerToBitmap(
        bitmap = bmp,
        layerType = layerType,
        strokes = layerStrokesMap[layerType].orEmpty(),
        densityScale = bitmapDensityScale,
      )
      layerImageBitmaps[layerType] = bmp.asImageBitmap()
    }
  }

  // Scratch bitmap for real-time active stroke rendering (especially Eraser live preview)
  val draftBitmap = remember(paperSizePx) {
    if (paperSizePx.width > 0 && paperSizePx.height > 0) {
      Bitmap.createBitmap(paperSizePx.width, paperSizePx.height, Bitmap.Config.ARGB_8888)
    } else null
  }
  DisposableEffect(draftBitmap) {
    onDispose {
      if (draftBitmap != null && !draftBitmap.isRecycled) {
        draftBitmap.recycle()
      }
    }
  }

  val refImageBitmap =
    remember(preparedRefBitmap) { preparedRefBitmap?.asImageBitmap() }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .clipToBounds()
        .background(studioColors.canvasBackdrop)
        .pointerInput(Unit) {
          // 2-finger Pan/Zoom always works, OR 1-finger Pan/Zoom when Pan mode toggle is enabled
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var prevCentroid: Offset? = null
            do {
              val event = awaitPointerEvent(PointerEventPass.Initial)
              if (latestProject.customGrid.isImageLocked) {
                prevCentroid = null
                continue
              }
              val pressed = event.changes.filter { it.pressed }
              if (pressed.size >= 2 || (latestPanMode && pressed.size == 1)) {
                val zoomChange = if (pressed.size >= 2) event.calculateZoom() else 1f
                val panChange =
                  if (pressed.size >= 2) {
                    event.calculatePan()
                  } else {
                    val curr = pressed.first().position
                    val delta = prevCentroid?.let { curr - it } ?: Offset.Zero
                    prevCentroid = curr
                    delta
                  }
                val nextZoom = (latestZoom * zoomChange).coerceIn(0.6f, 5.0f)
                val maxPan = 900f * nextZoom
                val nextPan =
                  Offset(
                    x = (latestPan.x + panChange.x).coerceIn(-maxPan, maxPan),
                    y = (latestPan.y + panChange.y).coerceIn(-maxPan, maxPan),
                  )
                latestOnTransform(nextZoom, nextPan)
                event.changes.forEach { it.consume() }
                if (draftStroke != null) {
                  draftStroke = null
                }
              } else {
                prevCentroid = null
              }
            } while (event.changes.any { it.pressed })
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    val isLandscapePaper = project.canvasRotationDegrees % 180 != 0
    val viewportRatio = maxWidth / maxHeight.coerceAtLeast(1.dp)
    val paperModifier =
      if (viewportRatio > 0.8f) {
        Modifier.fillMaxHeight(0.92f).aspectRatio(0.8f)
      } else {
        Modifier.fillMaxWidth(0.94f).aspectRatio(0.8f)
      }

    Box(
      modifier =
        Modifier.graphicsLayer {
            translationX = panOffset.x
            translationY = panOffset.y
            scaleX = zoomScale
            scaleY = zoomScale
            rotationZ = project.canvasRotationDegrees.toFloat()
          }
          .then(paperModifier),
      contentAlignment = Alignment.Center,
    ) {
      val bgColor = Color(project.backgroundPreset.colorArgb)

      Surface(
        modifier =
          Modifier.fillMaxSize()
            .onSizeChanged { paperSizePx = it }
            .clip(RoundedCornerShape(6.dp))
            .pointerInput(Unit) {
              awaitEachGesture {
                val firstDown = awaitFirstDown(requireUnconsumed = false)
                if (latestPanMode) return@awaitEachGesture

                val activeLayerState =
                  latestProject.layers.find { it.type == latestActiveLayer }
                if (activeLayerState?.isLocked == true || activeLayerState?.isVisible == false) {
                  return@awaitEachGesture
                }

                val isStylusOrEraser =
                  firstDown.type == PointerType.Stylus || firstDown.type == PointerType.Eraser
                val effectiveTool =
                  if (firstDown.type == PointerType.Eraser) DrawingTool.ERASER
                  else latestActiveTool

                val w = size.width.toFloat().coerceAtLeast(1f)
                val h = size.height.toFloat().coerceAtLeast(1f)

                val initialPressure =
                  resolvePressure(
                    rawPressure = firstDown.pressure,
                    pointerType = firstDown.type,
                    deltaPx = 0f,
                  )
                latestOnSample(
                  when (firstDown.type) {
                    PointerType.Stylus -> "Stylus"
                    PointerType.Eraser -> "Stylus Eraser"
                    PointerType.Mouse -> "Mouse"
                    else -> "Touch"
                  },
                  initialPressure,
                )

                val currentPoints =
                  mutableListOf(
                    StrokePoint(
                      x = (firstDown.position.x / w).coerceIn(-0.05f, 1.05f),
                      y = (firstDown.position.y / h).coerceIn(-0.05f, 1.05f),
                      pressure = initialPressure,
                    )
                  )
                val strokeId = System.nanoTime()
                var lastPos = firstDown.position
                var canceledByMultiTouch = false

                draftStroke =
                  DrawingStroke(
                    id = strokeId,
                    layer = latestActiveLayer,
                    tool = effectiveTool,
                    colorArgb = latestColor,
                    sizeDp = latestSize,
                    opacity = latestOpacity,
                    texture = latestTexture,
                    points = currentPoints.toList(),
                  )
                draftTick++

                do {
                  val event = awaitPointerEvent()
                  val pressedCount = event.changes.count { it.pressed }
                  if (pressedCount > 1) {
                    canceledByMultiTouch = true
                    draftStroke = null
                    break
                  }
                  val change =
                    event.changes.firstOrNull { it.id == firstDown.id } ?: event.changes.first()

                  if (change.pressed && change.position != lastPos) {
                    // Add historical points for smooth stylus/touch capture
                    change.historical.forEach { hist ->
                      val d = hypot(hist.position.x - lastPos.x, hist.position.y - lastPos.y)
                      if (d >= 1.5f) {
                        val p =
                          resolvePressure(
                            rawPressure = change.pressure,
                            pointerType = change.type,
                            deltaPx = d,
                          )
                        currentPoints.add(
                          StrokePoint(
                            x = (hist.position.x / w).coerceIn(-0.05f, 1.05f),
                            y = (hist.position.y / h).coerceIn(-0.05f, 1.05f),
                            pressure = p,
                          )
                        )
                        lastPos = hist.position
                      }
                    }

                    val dist = hypot(change.position.x - lastPos.x, change.position.y - lastPos.y)
                    if (dist >= 1.5f) {
                      val p =
                        resolvePressure(
                          rawPressure = change.pressure,
                          pointerType = change.type,
                          deltaPx = dist,
                        )
                      currentPoints.add(
                        StrokePoint(
                          x = (change.position.x / w).coerceIn(-0.05f, 1.05f),
                          y = (change.position.y / h).coerceIn(-0.05f, 1.05f),
                          pressure = p,
                        )
                      )
                      lastPos = change.position
                      latestOnSample(
                        if (isStylusOrEraser) "Stylus" else "Touch",
                        p,
                      )
                      draftStroke =
                        draftStroke?.copy(points = currentPoints.toList())
                      draftTick++
                    }
                    change.consume()
                  }
                } while (event.changes.any { it.pressed })

                if (!canceledByMultiTouch && currentPoints.isNotEmpty()) {
                  val completed =
                    DrawingStroke(
                      id = strokeId,
                      layer = latestActiveLayer,
                      tool = effectiveTool,
                      colorArgb = latestColor,
                      sizeDp = latestSize,
                      opacity = latestOpacity,
                      texture = latestTexture,
                      points = currentPoints.toList(),
                    )
                  draftStroke = null
                  latestOnCommit(completed)
                } else {
                  draftStroke = null
                }
              }
            }
            .testTag("drawing_paper_surface"),
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          // Force draw invalidation when live draft stroke ticks
          val currentDraft = draftStroke
          @Suppress("UNUSED_EXPRESSION")
          draftTick

          val canvasW = size.width.roundToInt().coerceAtLeast(1)
          val canvasH = size.height.roundToInt().coerceAtLeast(1)

          // 1. Reference underlay in Accurate Copy mode (or Learning peek/stage <= Landmarks)
          val refOverlayAlpha =
            when {
              isQuickPeekingReference -> 0.45f * prepConfig.opacity
              project.practiceMode == PracticeMode.ACCURATE_COPY &&
                project.accurateShowReferenceOverlay &&
                !project.accurateReferenceAboveLayers ->
                project.accurateGuideOpacity * prepConfig.opacity
              project.practiceMode == PracticeMode.LEARNING ->
                project.learningStage.guideAlphaMultiplier * prepConfig.opacity
              else -> 0f
            }

          if (refOverlayAlpha > 0.01f && refImageBitmap != null) {
            drawFittedReferenceBitmap(refImageBitmap, refOverlayAlpha)
          }

          // 2. Render each of the 4 user layers in strict order: Construction -> Contour -> Shadow -> Details
          project.layers.forEach { layerState ->
            if (!layerState.isVisible) return@forEach
            val layerBmp = layerImageBitmaps[layerState.type]
            val layerBacking = layerBitmaps[layerState.type]

            if (currentDraft != null &&
              currentDraft.layer == layerState.type &&
              draftBitmap != null &&
              !draftBitmap.isRecycled &&
              layerBacking != null &&
              !layerBacking.isRecycled
            ) {
              // Composite committed layer bitmap + active draft stroke onto scratch bitmap so Eraser looks exact live
              val scratchCanvas = android.graphics.Canvas(draftBitmap)
              scratchCanvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
              scratchCanvas.drawBitmap(layerBacking, 0f, 0f, null)
              val paint = Paint(Paint.ANTI_ALIAS_FLAG)
              StrokeRenderer.drawStroke(
                canvas = scratchCanvas,
                paint = paint,
                stroke = currentDraft,
                canvasWidth = draftBitmap.width.toFloat(),
                canvasHeight = draftBitmap.height.toFloat(),
                densityScale = draftBitmap.width / 420f,
              )
              drawImage(
                image = draftBitmap.asImageBitmap(),
                dstSize = IntSize(canvasW, canvasH),
                alpha = layerState.opacity,
              )
            } else if (layerBmp != null) {
              drawImage(
                image = layerBmp,
                dstSize = IntSize(canvasW, canvasH),
                alpha = layerState.opacity,
              )
            }
          }

          // 3. Reference overlay ABOVE user layers when "Compare on Top" is active in Accurate Copy
          if (!isQuickPeekingReference &&
            project.practiceMode == PracticeMode.ACCURATE_COPY &&
            project.accurateShowReferenceOverlay &&
            project.accurateReferenceAboveLayers &&
            refImageBitmap != null
          ) {
            drawFittedReferenceBitmap(
              refImageBitmap,
              (project.accurateGuideOpacity * prepConfig.opacity).coerceIn(0.05f, 1f),
            )
          }

          // 4. Measurement & Learning Guides (legacy fallback when CustomGrid is off)
          if (!project.customGrid.enabled) {
            drawStudyGuides(project = project, isDarkPaper = project.backgroundPreset.isDarkSurface)
          }
        }

        // 5. Method 3 Customizable Synced Grid Overlay
        CustomGridOverlay(
          config = project.customGrid,
          surfaceKind = GridSurfaceKind.CANVAS,
          modifier = Modifier.fillMaxSize(),
        )

        // 6. Grounded Gemini Vision 10 Smart Construction Layers & Active Tutor Step Spotlight
        val activeSteps = project.visionAnalysis?.stepsFor(project.activeTutorMethod).orEmpty()
        val currentStep =
          activeSteps.getOrNull(
            project.activeTutorStepIndex.coerceIn(0, (activeSteps.size - 1).coerceAtLeast(0))
          )
        SmartConstructionOverlay(
          analysis = project.visionAnalysis,
          smartLayers = project.smartLayers,
          activeFocusLayers = currentStep?.focusLayers.orEmpty().toSet(),
          showStepDemo = project.tutorShowStepDemo,
          showLightVector = project.tutorShowLightVector,
          compactLabels = false,
          surfaceTag = "smart_overlay_canvas",
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

private fun resolvePressure(rawPressure: Float, pointerType: PointerType, deltaPx: Float): Float {
  if (pointerType == PointerType.Stylus || pointerType == PointerType.Eraser) {
    return rawPressure.coerceIn(0.14f, 1.0f)
  }
  // If touch screen reports genuine variable pressure, respect it; otherwise simulate subtle velocity taper
  if (rawPressure in 0.05f..0.96f) {
    return rawPressure.coerceIn(0.2f, 1.0f)
  }
  val speedMod = (1f - (deltaPx / 52f).coerceIn(0f, 0.45f))
  return (0.45f + speedMod * 0.48f).coerceIn(0.35f, 0.95f)
}

private fun DrawScope.drawFittedReferenceBitmap(bitmap: ImageBitmap, alpha: Float) {
  val bw = bitmap.width.toFloat().coerceAtLeast(1f)
  val bh = bitmap.height.toFloat().coerceAtLeast(1f)
  val scale = minOf(size.width / bw, size.height / bh)
  val drawW = (bw * scale).roundToInt().coerceAtLeast(1)
  val drawH = (bh * scale).roundToInt().coerceAtLeast(1)
  val dx = ((size.width - drawW) / 2f).roundToInt()
  val dy = ((size.height - drawH) / 2f).roundToInt()
  drawImage(
    image = bitmap,
    dstOffset = IntOffset(dx, dy),
    dstSize = IntSize(drawW, drawH),
    alpha = alpha.coerceIn(0f, 1f),
  )
}

private fun DrawScope.drawStudyGuides(project: DrawingProjectData, isDarkPaper: Boolean) {
  val strokeColor =
    if (isDarkPaper) Color(0xFFE0755C).copy(alpha = 0.48f) else Color(0xFF3E5C58).copy(alpha = 0.42f)
  val accentColor =
    if (isDarkPaper) Color.White.copy(alpha = 0.25f) else Color(0xFFB85D3B).copy(alpha = 0.35f)
  val linePx = 1.dp.toPx()

  when (project.practiceMode) {
    PracticeMode.ACCURATE_COPY -> {
      when (project.accurateGuideGrid) {
        GridOverlayMode.NONE -> Unit
        GridOverlayMode.THIRDS -> {
          listOf(1f / 3f, 2f / 3f).forEach { f ->
            drawLine(strokeColor, Offset(size.width * f, 0f), Offset(size.width * f, size.height), linePx)
            drawLine(strokeColor, Offset(0f, size.height * f), Offset(size.width, size.height * f), linePx)
          }
        }
        GridOverlayMode.GRID_4X4 -> {
          listOf(0.25f, 0.5f, 0.75f).forEach { f ->
            drawLine(strokeColor, Offset(size.width * f, 0f), Offset(size.width * f, size.height), linePx)
            drawLine(strokeColor, Offset(0f, size.height * f), Offset(size.width, size.height * f), linePx)
          }
          // Subtle diagonal armature for accurate angle measurement
          drawLine(accentColor, Offset(0f, 0f), Offset(size.width, size.height), linePx * 0.8f)
          drawLine(accentColor, Offset(size.width, 0f), Offset(0f, size.height), linePx * 0.8f)
        }
        GridOverlayMode.CROSSHAIR -> {
          drawLine(strokeColor, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), linePx)
          drawLine(strokeColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), linePx)
        }
      }
      // Subtle edge measurement ticks
      val tickLen = 6.dp.toPx()
      for (i in 1..7) {
        val frac = i / 8f
        drawLine(accentColor, Offset(size.width * frac, 0f), Offset(size.width * frac, tickLen), linePx)
        drawLine(accentColor, Offset(0f, size.height * frac), Offset(tickLen, size.height * frac), linePx)
      }
    }
    PracticeMode.LEARNING -> {
      val stage = project.learningStage
      if (stage.showGrid) {
        listOf(1f / 3f, 2f / 3f).forEach { f ->
          drawLine(strokeColor.copy(alpha = 0.25f), Offset(size.width * f, 0f), Offset(size.width * f, size.height), linePx)
          drawLine(strokeColor.copy(alpha = 0.25f), Offset(0f, size.height * f), Offset(size.width, size.height * f), linePx)
        }
      } else if (stage.showCrosshairOnly) {
        val len = 18.dp.toPx()
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        drawLine(accentColor, Offset(cx - len, cy), Offset(cx + len, cy), linePx * 1.2f)
        drawLine(accentColor, Offset(cx, cy - len), Offset(cx, cy + len), linePx * 1.2f)
      }
    }
  }
}
