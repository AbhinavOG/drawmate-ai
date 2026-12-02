package com.example.data.local

enum class SmartLayerType(
  val label: String,
  val subtitle: String,
  val colorArgb: Long,
  val defaultOpacity: Float,
) {
  BOUNDING_BOX("Bounding box", "Overall height-to-width frame", 0xFF2B6CB0, 0.85f),
  OUTER_ENVELOPE("Outer envelope", "Angular perimeter & extreme points", 0xFFD97706, 0.88f),
  MAJOR_ANGLES("Major angles", "Plumb lines, tilts & perspective rays", 0xFF0D9488, 0.85f),
  MAJOR_SHAPES("Major shapes", "Cranial sphere, masses & primary volumes", 0xFF7C3AED, 0.82f),
  INTERNAL_DIVISIONS("Internal divisions", "Thirds, center axis & plane breaks", 0xFF0284C7, 0.85f),
  LANDMARKS("Landmarks", "Key anatomical & structural anchors", 0xFFDC2626, 0.95f),
  REFINED_CONTOUR("Refined contour", "Rhythmic silhouette & overlapping curves", 0xFF15803D, 0.88f),
  SHADOW_SHAPES("Shadow shapes", "Core terminator & cast shadow regions", 0xFF334155, 0.65f),
  MIDTONES("Midtones", "Halftone turns bridging light and core", 0xFF64748B, 0.55f),
  DETAILS("Details", "Focal accents, features & crisp edges", 0xFFB85D3B, 0.90f),
}

enum class SmartPrimitiveKind {
  RECT,
  LINE,
  ELLIPSE,
  POLYGON,
  POINT,
}

data class NormalizedPoint(
  val x: Float,
  val y: Float,
)

data class SmartLayerPrimitive(
  val kind: SmartPrimitiveKind,
  val points: List<NormalizedPoint> = emptyList(),
  val cx: Float = 0.5f,
  val cy: Float = 0.5f,
  val rx: Float = 0.2f,
  val ry: Float = 0.2f,
  val rotationDegrees: Float = 0f,
  val dashed: Boolean = false,
  val filled: Boolean = false,
  val label: String = "",
)

data class SmartLayerState(
  val type: SmartLayerType,
  val isVisible: Boolean = type == SmartLayerType.BOUNDING_BOX ||
    type == SmartLayerType.OUTER_ENVELOPE ||
    type == SmartLayerType.MAJOR_ANGLES ||
    type == SmartLayerType.LANDMARKS,
  val isLocked: Boolean = false,
  val opacity: Float = type.defaultOpacity,
  val primitives: List<SmartLayerPrimitive> = emptyList(),
)

data class VisionLandmark(
  val name: String,
  val x: Float,
  val y: Float,
  val note: String = "",
)

data class VisionShadowRegion(
  val label: String,
  val points: List<NormalizedPoint> = emptyList(),
  val intensity: String = "Core Shadow",
)

enum class TutorMethod(
  val label: String,
  val shortLabel: String,
  val expectedStepCount: Int,
  val subtitle: String,
) {
  LOOMIS(
    label = "Method 1 · Loomis Method",
    shortLabel = "Loomis (11)",
    expectedStepCount = 11,
    subtitle = "11-step constructive sphere, tilt axis & planar refinement",
  ),
  BLOCK_IN(
    label = "Method 2 · Straight-Line Block-In",
    shortLabel = "Block-In (10)",
    expectedStepCount = 10,
    subtitle = "10-step bounding box, envelope, angles & value mapping",
  ),
}

data class TutorStep(
  val stepNumber: Int,
  val title: String,
  val focusLayers: List<SmartLayerType>,
  val visualDemoCaption: String,
  val action: String,
  val explanation: String,
  val hint: String,
  val commonMistake: String,
  val accuracyCheck: String,
)

data class ReferenceVisionAnalysis(
  val subject: String,
  val complexity: String,
  val lightDirection: String,
  val lightSourceX: Float = 0.18f,
  val lightSourceY: Float = 0.15f,
  val lightTargetX: Float = 0.55f,
  val lightTargetY: Float = 0.52f,
  val shadowSummary: String,
  val shadowRegions: List<VisionShadowRegion> = emptyList(),
  val landmarks: List<VisionLandmark> = emptyList(),
  val loomisSteps: List<TutorStep> = emptyList(),
  val blockInSteps: List<TutorStep> = emptyList(),
  val imageAspectRatio: Float = 0.75f,
  val analyzedAt: Long = System.currentTimeMillis(),
) {
  fun stepsFor(method: TutorMethod): List<TutorStep> =
    when (method) {
      TutorMethod.LOOMIS -> loomisSteps
      TutorMethod.BLOCK_IN -> blockInSteps
    }
}

sealed interface TutorAnalysisStatus {
  data object Idle : TutorAnalysisStatus

  data object Analyzing : TutorAnalysisStatus

  data class Ready(val analysis: ReferenceVisionAnalysis) : TutorAnalysisStatus

  data class Error(val message: String) : TutorAnalysisStatus
}
