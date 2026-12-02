package com.example.data.local

enum class CropAspectPreset(val label: String, val ratio: Float?) {
  FREE("Free", null),
  SQUARE("1:1", 1f),
  PORTRAIT_3_4("3:4", 3f / 4f),
  LANDSCAPE_4_3("4:3", 4f / 3f),
  WIDE_16_9("16:9", 16f / 9f),
}

data class CropRectNormalized(
  val left: Float = 0f,
  val top: Float = 0f,
  val right: Float = 1f,
  val bottom: Float = 1f,
) {
  val width: Float
    get() = (right - left).coerceIn(0.05f, 1f)

  val height: Float
    get() = (bottom - top).coerceIn(0.05f, 1f)

  val isDefault: Boolean
    get() = left <= 0.005f && top <= 0.005f && right >= 0.995f && bottom >= 0.995f

  fun normalized(): CropRectNormalized {
    val l = left.coerceIn(0f, 0.9f)
    val t = top.coerceIn(0f, 0.9f)
    val r = right.coerceIn(l + 0.1f, 1f)
    val b = bottom.coerceIn(t + 0.1f, 1f)
    return CropRectNormalized(l, t, r, b)
  }
}

data class ImagePrepConfig(
  val cropRect: CropRectNormalized = CropRectNormalized(),
  val rotationDegrees: Float = 0f,
  val flipHorizontal: Boolean = false,
  val flipVertical: Boolean = false,
  val zoomScale: Float = 1f,
  val panX: Float = 0f,
  val panY: Float = 0f,
  val brightness: Float = 0f, // -0.5f..0.5f
  val contrast: Float = 1f, // 0.4f..2.0f
  val isGrayscale: Boolean = false,
  val opacity: Float = 1f, // 0.1f..1f
) {
  val isDefault: Boolean
    get() =
      cropRect.isDefault &&
        rotationDegrees == 0f &&
        !flipHorizontal &&
        !flipVertical &&
        zoomScale == 1f &&
        panX == 0f &&
        panY == 0f &&
        brightness == 0f &&
        contrast == 1f &&
        !isGrayscale &&
        opacity == 1f
}

enum class DrawingTool(
  val label: String,
  val defaultSize: Float,
  val defaultOpacity: Float,
  val defaultTexture: Float,
  val supportsColor: Boolean = true,
) {
  PENCIL("Pencil", defaultSize = 6f, defaultOpacity = 0.85f, defaultTexture = 0.45f),
  PEN("Pen", defaultSize = 4f, defaultOpacity = 1.0f, defaultTexture = 0.05f),
  BALLPOINT("Ballpoint", defaultSize = 3f, defaultOpacity = 0.78f, defaultTexture = 0.15f),
  CHARCOAL("Charcoal", defaultSize = 18f, defaultOpacity = 0.72f, defaultTexture = 0.85f),
  SOFT_PENCIL("Soft Pencil", defaultSize = 12f, defaultOpacity = 0.75f, defaultTexture = 0.68f),
  HARD_PENCIL("Hard Pencil", defaultSize = 2.5f, defaultOpacity = 0.65f, defaultTexture = 0.22f),
  BRUSH("Brush", defaultSize = 22f, defaultOpacity = 0.90f, defaultTexture = 0.25f),
  MARKER("Marker", defaultSize = 26f, defaultOpacity = 0.42f, defaultTexture = 0.08f),
  ERASER("Eraser", defaultSize = 24f, defaultOpacity = 1.0f, defaultTexture = 0.0f, supportsColor = false),
}

enum class DrawingLayerType(val label: String, val subtitle: String, val defaultOpacity: Float) {
  CONSTRUCTION("Construction", "Gesture, proportions & axes", 0.75f),
  CONTOUR("Contour", "Primary silhouettes & linework", 1.0f),
  SHADOW("Shadow", "Core shadows & value blocks", 0.9f),
  DETAILS("Details", "Highlights & fine rendering", 1.0f),
}

data class LayerState(
  val type: DrawingLayerType,
  val isVisible: Boolean = true,
  val opacity: Float = type.defaultOpacity,
  val isLocked: Boolean = false,
)

data class StrokePoint(
  val x: Float, // normalized 0f..1f of logical canvas width
  val y: Float, // normalized 0f..1f of logical canvas height
  val pressure: Float = 0.7f,
)

data class DrawingStroke(
  val id: Long,
  val layer: DrawingLayerType,
  val tool: DrawingTool,
  val colorArgb: Long,
  val sizeDp: Float,
  val opacity: Float,
  val texture: Float,
  val points: List<StrokePoint>,
)

enum class CanvasBackgroundPreset(val label: String, val colorArgb: Long, val isDarkSurface: Boolean) {
  WARM_RAG("Warm Rag", 0xFFFAF8F5, false),
  PURE_WHITE("Bright Paper", 0xFFFFFFFF, false),
  TONED_TAN("Toned Kraft", 0xFFE8DCC8, false),
  COOL_SLATE("Cool Mist", 0xFFE3E7EC, false),
  CHARCOAL_BOARD("Dark Easel", 0xFF1E1D1B, true),
}

enum class PracticeMode(val label: String, val description: String) {
  ACCURATE_COPY(
    label = "Accurate Copy",
    description = "Direct canvas overlays, reference opacity & measurement guides",
  ),
  LEARNING(
    label = "Learning Mode",
    description = "Gradual guide removal for independent observation by eye",
  ),
}

enum class LearningGuideStage(
  val label: String,
  val guideAlphaMultiplier: Float,
  val showGrid: Boolean,
  val showCrosshairOnly: Boolean,
) {
  FULL_GUIDES("Stage 1 · Full Guides", 0.55f, showGrid = true, showCrosshairOnly = false),
  LANDMARKS("Stage 2 · Light Landmarks", 0.25f, showGrid = true, showCrosshairOnly = false),
  ANCHORS_ONLY("Stage 3 · Axis Anchors", 0.10f, showGrid = false, showCrosshairOnly = true),
  PURE_OBSERVATION("Stage 4 · Independent Eye", 0f, showGrid = false, showCrosshairOnly = false),
}

data class DrawingProjectData(
  val referenceId: Long,
  val strokes: List<DrawingStroke> = emptyList(),
  val layers: List<LayerState> = DrawingLayerType.entries.map { LayerState(it) },
  val backgroundPreset: CanvasBackgroundPreset = CanvasBackgroundPreset.WARM_RAG,
  val canvasRotationDegrees: Int = 0, // 0, 90, 180, 270
  val practiceMode: PracticeMode = PracticeMode.ACCURATE_COPY,
  val accurateGuideOpacity: Float = 0.35f,
  val accurateGuideGrid: GridOverlayMode = GridOverlayMode.THIRDS,
  val accurateShowReferenceOverlay: Boolean = true,
  val accurateReferenceAboveLayers: Boolean = false,
  val learningStage: LearningGuideStage = LearningGuideStage.FULL_GUIDES,
  val learningAutoFade: Boolean = true,
  val customGrid: CustomGridConfig = CustomGridConfig(),
  val visionAnalysis: ReferenceVisionAnalysis? = null,
  val smartLayers: List<SmartLayerState> = SmartLayerType.entries.map { SmartLayerState(it) },
  val activeTutorMethod: TutorMethod = TutorMethod.LOOMIS,
  val activeTutorStepIndex: Int = 0,
  val tutorShowStepDemo: Boolean = true,
  val tutorShowLightVector: Boolean = true,
  val tutorAutoSyncLayers: Boolean = true,
  val updatedAt: Long = System.currentTimeMillis(),
)

object StudioInkPalette {
  val colors: List<Pair<String, Long>> =
    listOf(
      "Charcoal" to 0xFF1C1B19,
      "Graphite" to 0xFF55524C,
      "Sanguine" to 0xFFA8442A,
      "Sepia" to 0xFF5E402D,
      "Indigo" to 0xFF284366,
      "Viridian" to 0xFF2E5751,
      "Ochre" to 0xFFB8832E,
      "Chalk" to 0xFFFAF8F5,
    )
}
