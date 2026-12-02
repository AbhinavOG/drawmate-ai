package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.ui.drawing.StrokeRenderer
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object DrawingJsonCodec {
  fun encodePrepConfig(config: ImagePrepConfig): String {
    val root = JSONObject()
    root.put("cropLeft", config.cropRect.left.toDouble())
    root.put("cropTop", config.cropRect.top.toDouble())
    root.put("cropRight", config.cropRect.right.toDouble())
    root.put("cropBottom", config.cropRect.bottom.toDouble())
    root.put("rotationDegrees", config.rotationDegrees.toDouble())
    root.put("flipHorizontal", config.flipHorizontal)
    root.put("flipVertical", config.flipVertical)
    root.put("zoomScale", config.zoomScale.toDouble())
    root.put("panX", config.panX.toDouble())
    root.put("panY", config.panY.toDouble())
    root.put("brightness", config.brightness.toDouble())
    root.put("contrast", config.contrast.toDouble())
    root.put("isGrayscale", config.isGrayscale)
    root.put("opacity", config.opacity.toDouble())
    return root.toString()
  }

  fun decodePrepConfig(json: String?): ImagePrepConfig {
    if (json.isNullOrBlank()) return ImagePrepConfig()
    return runCatching {
        val obj = JSONObject(json)
        val crop =
          CropRectNormalized(
            left = obj.optDouble("cropLeft", 0.0).toFloat(),
            top = obj.optDouble("cropTop", 0.0).toFloat(),
            right = obj.optDouble("cropRight", 1.0).toFloat(),
            bottom = obj.optDouble("cropBottom", 1.0).toFloat(),
          ).normalized()
        ImagePrepConfig(
          cropRect = crop,
          rotationDegrees = obj.optDouble("rotationDegrees", 0.0).toFloat(),
          flipHorizontal = obj.optBoolean("flipHorizontal", false),
          flipVertical = obj.optBoolean("flipVertical", false),
          zoomScale = obj.optDouble("zoomScale", 1.0).toFloat().coerceIn(0.5f, 5f),
          panX = obj.optDouble("panX", 0.0).toFloat(),
          panY = obj.optDouble("panY", 0.0).toFloat(),
          brightness = obj.optDouble("brightness", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
          contrast = obj.optDouble("contrast", 1.0).toFloat().coerceIn(0.4f, 2.0f),
          isGrayscale = obj.optBoolean("isGrayscale", false),
          opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0.1f, 1.0f),
        )
      }
      .getOrDefault(ImagePrepConfig())
  }

  fun encodeProject(project: DrawingProjectData): String {
    val root = JSONObject()
    root.put("referenceId", project.referenceId)
    root.put("backgroundPreset", project.backgroundPreset.name)
    root.put("canvasRotationDegrees", project.canvasRotationDegrees)
    root.put("practiceMode", project.practiceMode.name)
    root.put("accurateGuideOpacity", project.accurateGuideOpacity.toDouble())
    root.put("accurateGuideGrid", project.accurateGuideGrid.name)
    root.put("accurateShowReferenceOverlay", project.accurateShowReferenceOverlay)
    root.put("accurateReferenceAboveLayers", project.accurateReferenceAboveLayers)
    root.put("learningStage", project.learningStage.name)
    root.put("learningAutoFade", project.learningAutoFade)
    root.put("updatedAt", project.updatedAt)

    val layersArr = JSONArray()
    project.layers.forEach { layer ->
      layersArr.put(
        JSONObject().apply {
          put("type", layer.type.name)
          put("isVisible", layer.isVisible)
          put("opacity", layer.opacity.toDouble())
          put("isLocked", layer.isLocked)
        }
      )
    }
    root.put("layers", layersArr)

    val strokesArr = JSONArray()
    project.strokes.forEach { stroke ->
      val ptsArr = JSONArray()
      stroke.points.forEach { pt ->
        ptsArr.put(
          JSONObject().apply {
            put("x", pt.x.toDouble())
            put("y", pt.y.toDouble())
            put("p", pt.pressure.toDouble())
          }
        )
      }
      strokesArr.put(
        JSONObject().apply {
          put("id", stroke.id)
          put("layer", stroke.layer.name)
          put("tool", stroke.tool.name)
          put("colorArgb", stroke.colorArgb)
          put("sizeDp", stroke.sizeDp.toDouble())
          put("opacity", stroke.opacity.toDouble())
          put("texture", stroke.texture.toDouble())
          put("points", ptsArr)
        }
      )
    }
    root.put("strokes", strokesArr)
    root.put("customGrid", encodeCustomGrid(project.customGrid))
    project.visionAnalysis?.let { root.put("visionAnalysis", AiTutorJsonCodec.encodeVisionAnalysis(it)) }
    root.put("smartLayers", AiTutorJsonCodec.encodeSmartLayers(project.smartLayers))
    root.put("activeTutorMethod", project.activeTutorMethod.name)
    root.put("activeTutorStepIndex", project.activeTutorStepIndex)
    root.put("tutorShowStepDemo", project.tutorShowStepDemo)
    root.put("tutorShowLightVector", project.tutorShowLightVector)
    root.put("tutorAutoSyncLayers", project.tutorAutoSyncLayers)
    return root.toString()
  }

  fun encodeCustomGrid(grid: CustomGridConfig): JSONObject =
    JSONObject().apply {
      put("enabled", grid.enabled)
      put("preset", grid.preset.name)
      put("rows", grid.safeRows)
      put("columns", grid.safeColumns)
      put("diagonalMode", grid.diagonalMode.name)
      put("customAngleDegrees", grid.customAngleDegrees.toDouble())
      put("labelMode", grid.labelMode.name)
      put("colorArgb", grid.colorArgb)
      put("opacity", grid.opacity.toDouble())
      put("thicknessDp", grid.thicknessDp.toDouble())
      put("lineStyle", grid.lineStyle.name)
      put("isGridLocked", grid.isGridLocked)
      put("isImageLocked", grid.isImageLocked)
      put("displayTarget", grid.displayTarget.name)
      put("gridLearningEnabled", grid.gridLearningEnabled)
      put("gridLearningStage", grid.gridLearningStage.name)
      put("gridLearningAutoFade", grid.gridLearningAutoFade)
    }

  fun decodeCustomGrid(gridObj: JSONObject?): CustomGridConfig {
    if (gridObj == null) return CustomGridConfig()
    val preset =
      runCatching { GridPreset.valueOf(gridObj.optString("preset")) }
        .getOrDefault(GridPreset.GRID_3X3)
    val defaultRows = if (preset.rows > 0) preset.rows else 3
    val defaultCols = if (preset.columns > 0) preset.columns else 3
    return CustomGridConfig(
      enabled = gridObj.optBoolean("enabled", false),
      preset = preset,
      rows =
        gridObj
          .optInt("rows", defaultRows)
          .coerceIn(CustomGridConfig.MIN_GRID_DIVISIONS, CustomGridConfig.MAX_GRID_DIVISIONS),
      columns =
        gridObj
          .optInt("columns", defaultCols)
          .coerceIn(CustomGridConfig.MIN_GRID_DIVISIONS, CustomGridConfig.MAX_GRID_DIVISIONS),
      diagonalMode =
        runCatching { GridDiagonalMode.valueOf(gridObj.optString("diagonalMode")) }
          .getOrDefault(GridDiagonalMode.NONE),
      customAngleDegrees =
        gridObj.optDouble("customAngleDegrees", 45.0).toFloat().coerceIn(-85f, 85f),
      labelMode =
        runCatching { GridLabelMode.valueOf(gridObj.optString("labelMode")) }
          .getOrDefault(GridLabelMode.OFF),
      colorArgb = gridObj.optLong("colorArgb", StudioGridColorPalette.colors.first().second),
      opacity = gridObj.optDouble("opacity", 0.65).toFloat().coerceIn(0.05f, 1.0f),
      thicknessDp = gridObj.optDouble("thicknessDp", 1.2).toFloat().coerceIn(0.5f, 4.0f),
      lineStyle =
        runCatching { GridLineStyle.valueOf(gridObj.optString("lineStyle")) }
          .getOrDefault(GridLineStyle.SOLID),
      isGridLocked = gridObj.optBoolean("isGridLocked", false),
      isImageLocked = gridObj.optBoolean("isImageLocked", false),
      displayTarget =
        runCatching { GridDisplayTarget.valueOf(gridObj.optString("displayTarget")) }
          .getOrDefault(GridDisplayTarget.BOTH_SYNCED),
      gridLearningEnabled = gridObj.optBoolean("gridLearningEnabled", false),
      gridLearningStage =
        runCatching { GridLearningStage.valueOf(gridObj.optString("gridLearningStage")) }
          .getOrDefault(GridLearningStage.FULL),
      gridLearningAutoFade = gridObj.optBoolean("gridLearningAutoFade", true),
    )
  }

  fun decodeProject(referenceId: Long, json: String?): DrawingProjectData {
    if (json.isNullOrBlank()) return DrawingProjectData(referenceId = referenceId)
    return runCatching {
        val obj = JSONObject(json)
        val layersJson = obj.optJSONArray("layers")
        val decodedLayers =
          if (layersJson != null && layersJson.length() > 0) {
            val byType = mutableMapOf<DrawingLayerType, LayerState>()
            for (i in 0 until layersJson.length()) {
              val lObj = layersJson.optJSONObject(i) ?: continue
              val type =
                runCatching { DrawingLayerType.valueOf(lObj.optString("type")) }.getOrNull()
                  ?: continue
              byType[type] =
                LayerState(
                  type = type,
                  isVisible = lObj.optBoolean("isVisible", true),
                  opacity = lObj.optDouble("opacity", type.defaultOpacity.toDouble()).toFloat().coerceIn(0f, 1f),
                  isLocked = lObj.optBoolean("isLocked", false),
                )
            }
            DrawingLayerType.entries.map { type -> byType[type] ?: LayerState(type) }
          } else {
            DrawingLayerType.entries.map { LayerState(it) }
          }

        val strokesJson = obj.optJSONArray("strokes")
        val decodedStrokes = mutableListOf<DrawingStroke>()
        if (strokesJson != null) {
          for (i in 0 until strokesJson.length()) {
            val sObj = strokesJson.optJSONObject(i) ?: continue
            val layer =
              runCatching { DrawingLayerType.valueOf(sObj.optString("layer")) }
                .getOrDefault(DrawingLayerType.CONTOUR)
            val tool =
              runCatching { DrawingTool.valueOf(sObj.optString("tool")) }
                .getOrDefault(DrawingTool.PENCIL)
            val ptsArr = sObj.optJSONArray("points") ?: continue
            val pts = ArrayList<StrokePoint>(ptsArr.length())
            for (j in 0 until ptsArr.length()) {
              val pObj = ptsArr.optJSONObject(j) ?: continue
              pts.add(
                StrokePoint(
                  x = pObj.optDouble("x", 0.0).toFloat(),
                  y = pObj.optDouble("y", 0.0).toFloat(),
                  pressure = pObj.optDouble("p", 0.7).toFloat().coerceIn(0.05f, 1.0f),
                )
              )
            }
            if (pts.isNotEmpty()) {
              decodedStrokes.add(
                DrawingStroke(
                  id = sObj.optLong("id", System.nanoTime()),
                  layer = layer,
                  tool = tool,
                  colorArgb = sObj.optLong("colorArgb", 0xFF1C1B19),
                  sizeDp = sObj.optDouble("sizeDp", 6.0).toFloat().coerceIn(1f, 80f),
                  opacity = sObj.optDouble("opacity", 1.0).toFloat().coerceIn(0.02f, 1f),
                  texture = sObj.optDouble("texture", 0.2).toFloat().coerceIn(0f, 1f),
                  points = pts,
                )
              )
            }
          }
        }

        DrawingProjectData(
          referenceId = referenceId,
          strokes = decodedStrokes,
          layers = decodedLayers,
          backgroundPreset =
            runCatching { CanvasBackgroundPreset.valueOf(obj.optString("backgroundPreset")) }
              .getOrDefault(CanvasBackgroundPreset.WARM_RAG),
          canvasRotationDegrees = obj.optInt("canvasRotationDegrees", 0),
          practiceMode =
            runCatching { PracticeMode.valueOf(obj.optString("practiceMode")) }
              .getOrDefault(PracticeMode.ACCURATE_COPY),
          accurateGuideOpacity =
            obj.optDouble("accurateGuideOpacity", 0.35).toFloat().coerceIn(0.05f, 1f),
          accurateGuideGrid =
            runCatching { GridOverlayMode.valueOf(obj.optString("accurateGuideGrid")) }
              .getOrDefault(GridOverlayMode.THIRDS),
          accurateShowReferenceOverlay = obj.optBoolean("accurateShowReferenceOverlay", true),
          accurateReferenceAboveLayers = obj.optBoolean("accurateReferenceAboveLayers", false),
          learningStage =
            runCatching { LearningGuideStage.valueOf(obj.optString("learningStage")) }
              .getOrDefault(LearningGuideStage.FULL_GUIDES),
          learningAutoFade = obj.optBoolean("learningAutoFade", true),
          customGrid = decodeCustomGrid(obj.optJSONObject("customGrid")),
          visionAnalysis = AiTutorJsonCodec.decodeVisionAnalysis(obj.optJSONObject("visionAnalysis")),
          smartLayers = AiTutorJsonCodec.decodeSmartLayers(obj.optJSONArray("smartLayers")),
          activeTutorMethod =
            runCatching { TutorMethod.valueOf(obj.optString("activeTutorMethod")) }
              .getOrDefault(TutorMethod.LOOMIS),
          activeTutorStepIndex = obj.optInt("activeTutorStepIndex", 0).coerceAtLeast(0),
          tutorShowStepDemo = obj.optBoolean("tutorShowStepDemo", true),
          tutorShowLightVector = obj.optBoolean("tutorShowLightVector", true),
          tutorAutoSyncLayers = obj.optBoolean("tutorAutoSyncLayers", true),
          updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
        )
      }
      .getOrDefault(DrawingProjectData(referenceId = referenceId))
  }
}

object ImagePrepRenderer {
  fun buildComposeColorMatrix(
    brightness: Float,
    contrast: Float,
    isGrayscale: Boolean,
  ): androidx.compose.ui.graphics.ColorMatrix {
    val c = contrast.coerceIn(0.4f, 2.0f)
    val bOffset = brightness.coerceIn(-0.5f, 0.5f) * 255f
    val translate = ((1f - c) * 127.5f) + bOffset
    val matrix =
      androidx.compose.ui.graphics.ColorMatrix(
        floatArrayOf(
          c, 0f, 0f, 0f, translate,
          0f, c, 0f, 0f, translate,
          0f, 0f, c, 0f, translate,
          0f, 0f, 0f, 1f, 0f,
        )
      )
    if (isGrayscale) {
      val sat = androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }
      matrix.timesAssign(sat)
    }
    return matrix
  }

  fun buildAndroidColorMatrix(
    brightness: Float,
    contrast: Float,
    isGrayscale: Boolean,
  ): ColorMatrix {
    val c = contrast.coerceIn(0.4f, 2.0f)
    val bOffset = brightness.coerceIn(-0.5f, 0.5f) * 255f
    val translate = ((1f - c) * 127.5f) + bOffset
    val matrix =
      ColorMatrix(
        floatArrayOf(
          c, 0f, 0f, 0f, translate,
          0f, c, 0f, 0f, translate,
          0f, 0f, c, 0f, translate,
          0f, 0f, 0f, 1f, 0f,
        )
      )
    if (isGrayscale) {
      val sat = ColorMatrix().apply { setSaturation(0f) }
      matrix.postConcat(sat)
    }
    return matrix
  }

  suspend fun loadPreparedBitmap(
    context: Context,
    imagePath: String,
    prep: ImagePrepConfig,
    maxEdge: Int = 1440,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      runCatching {
          val drawableId = LocalImageStorage.resolveDrawableResId(imagePath)
          val source =
            if (drawableId != null) {
              BitmapFactory.decodeResource(context.resources, drawableId)
            } else {
              val file = File(imagePath)
              if (!file.exists()) return@withContext null
              val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
              BitmapFactory.decodeFile(file.absolutePath, bounds)
              var sample = 1
              while ((bounds.outWidth / sample) > maxEdge || (bounds.outHeight / sample) > maxEdge) {
                sample *= 2
              }
              val opts = BitmapFactory.Options().apply { inSampleSize = sample }
              BitmapFactory.decodeFile(file.absolutePath, opts)
            } ?: return@withContext null

          // 1. Crop normalized rect first
          val normCrop = prep.cropRect.normalized()
          val cropX = (normCrop.left * source.width).roundToInt().coerceIn(0, source.width - 1)
          val cropY = (normCrop.top * source.height).roundToInt().coerceIn(0, source.height - 1)
          val cropW = (normCrop.width * source.width).roundToInt().coerceIn(1, source.width - cropX)
          val cropH = (normCrop.height * source.height).roundToInt().coerceIn(1, source.height - cropY)
          val cropped =
            if (normCrop.isDefault) source
            else Bitmap.createBitmap(source, cropX, cropY, cropW, cropH)

          // 2. Apply flip & rotation transform
          val matrix = Matrix()
          val sx = if (prep.flipHorizontal) -1f else 1f
          val sy = if (prep.flipVertical) -1f else 1f
          if (sx != 1f || sy != 1f) {
            matrix.postScale(sx, sy, cropped.width / 2f, cropped.height / 2f)
          }
          if (prep.rotationDegrees != 0f) {
            matrix.postRotate(prep.rotationDegrees, cropped.width / 2f, cropped.height / 2f)
          }
          val transformed =
            if (matrix.isIdentity) cropped
            else Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true)

          // 3. Apply brightness / contrast / grayscale into output bitmap
          val outMax = maxOf(transformed.width, transformed.height)
          val scaleRatio = if (outMax > maxEdge) maxEdge.toFloat() / outMax.toFloat() else 1f
          val finalW = (transformed.width * scaleRatio).roundToInt().coerceAtLeast(1)
          val finalH = (transformed.height * scaleRatio).roundToInt().coerceAtLeast(1)
          val result = Bitmap.createBitmap(finalW, finalH, Bitmap.Config.ARGB_8888)
          val canvas = Canvas(result)
          val paint =
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
              colorFilter =
                ColorMatrixColorFilter(
                  buildAndroidColorMatrix(prep.brightness, prep.contrast, prep.isGrayscale)
                )
            }
          val destRect = android.graphics.Rect(0, 0, finalW, finalH)
          canvas.drawBitmap(transformed, null, destRect, paint)

          if (transformed !== cropped) transformed.recycle()
          if (cropped !== source) cropped.recycle()
          source.recycle()
          result
        }
        .getOrNull()
    }
}

data class CanvasExportResult(
  val localFilePath: String,
  val shareUri: Uri,
  val savedToMediaStore: Boolean,
)

object CanvasExporter {
  @Volatile var lastError: String? = null

  suspend fun exportProjectToPng(
    context: Context,
    project: DrawingProjectData,
    title: String,
    widthPx: Int = 1080,
    heightPx: Int = 1350,
  ): CanvasExportResult? =
    withContext(Dispatchers.IO) {
      lastError = null
      runCatching {
          val exportDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
          val safeTitle =
            title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(28).ifBlank { "DrawMate_Study" }
          val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
          val outFile = File(exportDir, "${safeTitle}_$timestamp.png")

          val outBitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
          val densityScale = widthPx / 420f
          StrokeRenderer.compositeLayers(
            targetBitmap = outBitmap,
            backgroundColorArgb = project.backgroundPreset.colorArgb,
            layers = project.layers,
            strokes = project.strokes,
            densityScale = densityScale,
          )

          FileOutputStream(outFile).use { stream ->
            outBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
          }
          outBitmap.recycle()

          var savedToGallery = false
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
              val values =
                ContentValues().apply {
                  put(MediaStore.Images.Media.DISPLAY_NAME, outFile.name)
                  put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                  put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/DrawMateAI",
                  )
                  put(MediaStore.Images.Media.IS_PENDING, 1)
                }
              val uri =
                context.contentResolver.insert(
                  MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                  values,
                )
              if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { mediaOut ->
                  outFile.inputStream().use { input -> input.copyTo(mediaOut) }
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                savedToGallery = true
              }
            }
          }

          val shareUri =
            runCatching {
              FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            }
              .getOrElse { Uri.fromFile(outFile) }
          CanvasExportResult(
            localFilePath = outFile.absolutePath,
            shareUri = shareUri,
            savedToMediaStore = savedToGallery,
          )
        }
        .onFailure { err ->
          lastError = "${err.javaClass.simpleName}: ${err.message}"
          android.util.Log.e("CanvasExporter", "PNG export failed", err)
        }
        .getOrNull()
    }
}
