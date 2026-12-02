package com.example.data.local

import kotlin.math.ceil

enum class GridPreset(val label: String, val rows: Int, val columns: Int) {
  OFF("Off", 0, 0),
  GRID_2X2("2×2", 2, 2),
  GRID_3X3("3×3", 3, 3),
  GRID_4X4("4×4", 4, 4),
  GRID_5X5("5×5", 5, 5),
  GRID_8X8("8×8", 8, 8),
  GRID_10X10("10×10", 10, 10),
  CUSTOM("Custom", -1, -1),
}

enum class GridDiagonalMode(val label: String) {
  NONE("None"),
  MAIN("Main \\"),
  OPPOSITE("Opposite /"),
  BOTH("Both X"),
  CELL_DIAGONALS("Cell Diagonals"),
  CUSTOM_ANGLE("Custom Angle"),
  COMBINED("Combined"),
}

enum class GridLabelMode(val label: String) {
  OFF("Off"),
  COL_LETTERS_ROW_NUMBERS("A1 (Cols A / Rows 1)"),
  NUMBERS_ONLY("Numbers (1, 2, 3)"),
  LETTERS_ONLY("Letters (A, B, C)"),
}

enum class GridDisplayTarget(val label: String) {
  BOTH_SYNCED("Both Synced"),
  REFERENCE_ONLY("Reference Only"),
  CANVAS_ONLY("Canvas Only"),
}

enum class GridLineStyle(val label: String) {
  SOLID("Solid"),
  DASHED("Dashed"),
}

enum class GridLearningStage(
  val label: String,
  val shortLabel: String,
  val opacityMultiplier: Float,
  val preserveSecondaryDetails: Boolean,
) {
  FULL("Stage 1 · Full Grid (100%)", "100%", 1.0f, preserveSecondaryDetails = true),
  MEDIUM("Stage 2 · Soft Grid (60%)", "60%", 0.60f, preserveSecondaryDetails = true),
  SUBTLE("Stage 3 · Subtle Grid (28%)", "28%", 0.28f, preserveSecondaryDetails = false),
  GHOST("Stage 4 · Faint Anchors (10%)", "10%", 0.10f, preserveSecondaryDetails = false),
  FREEHAND("Stage 5 · Freehand Eye (0%)", "0%", 0f, preserveSecondaryDetails = false),
}

data class CustomGridConfig(
  val enabled: Boolean = false,
  val preset: GridPreset = GridPreset.GRID_3X3,
  val rows: Int = 3,
  val columns: Int = 3,
  val diagonalMode: GridDiagonalMode = GridDiagonalMode.NONE,
  val customAngleDegrees: Float = 45f,
  val labelMode: GridLabelMode = GridLabelMode.OFF,
  val colorArgb: Long = StudioGridColorPalette.colors.first().second,
  val opacity: Float = 0.65f,
  val thicknessDp: Float = 1.2f,
  val lineStyle: GridLineStyle = GridLineStyle.SOLID,
  val isGridLocked: Boolean = false,
  val isImageLocked: Boolean = false,
  val displayTarget: GridDisplayTarget = GridDisplayTarget.BOTH_SYNCED,
  val gridLearningEnabled: Boolean = false,
  val gridLearningStage: GridLearningStage = GridLearningStage.FULL,
  val gridLearningAutoFade: Boolean = true,
) {
  val safeRows: Int
    get() = rows.coerceIn(MIN_GRID_DIVISIONS, MAX_GRID_DIVISIONS)

  val safeColumns: Int
    get() = columns.coerceIn(MIN_GRID_DIVISIONS, MAX_GRID_DIVISIONS)

  val summaryLabel: String
    get() =
      if (!enabled || preset == GridPreset.OFF) "Grid Off"
      else "${safeRows}×${safeColumns}"

  fun shouldDisplayOnReference(): Boolean =
    enabled &&
      preset != GridPreset.OFF &&
      (displayTarget == GridDisplayTarget.BOTH_SYNCED ||
        displayTarget == GridDisplayTarget.REFERENCE_ONLY)

  fun shouldDisplayOnCanvas(): Boolean =
    enabled &&
      preset != GridPreset.OFF &&
      (displayTarget == GridDisplayTarget.BOTH_SYNCED ||
        displayTarget == GridDisplayTarget.CANVAS_ONLY)

  fun effectiveAlpha(): Float {
    if (!enabled || preset == GridPreset.OFF) return 0f
    val base = opacity.coerceIn(0.05f, 1.0f)
    val multiplier =
      if (gridLearningEnabled) gridLearningStage.opacityMultiplier else 1.0f
    return (base * multiplier).coerceIn(0f, 1.0f)
  }

  fun effectiveShowDiagonals(): Boolean =
    diagonalMode != GridDiagonalMode.NONE &&
      (!gridLearningEnabled || gridLearningStage.preserveSecondaryDetails)

  fun effectiveShowLabels(): Boolean =
    labelMode != GridLabelMode.OFF &&
      (!gridLearningEnabled || gridLearningStage.preserveSecondaryDetails)

  companion object {
    const val MIN_GRID_DIVISIONS = 1
    const val MAX_GRID_DIVISIONS = 24

    val customAspectPresets: List<Pair<Int, Int>> = listOf(7 to 12, 12 to 16, 15 to 20)
  }
}

object StudioGridColorPalette {
  val colors: List<Pair<String, Long>> =
    listOf(
      "Studio Teal" to 0xFF3E5C58,
      "Terracotta" to 0xFFB85D3B,
      "Chalk White" to 0xFFFDFCF9,
      "Charcoal" to 0xFF1F1E1B,
      "Cobalt" to 0xFF2B5288,
      "Warm Amber" to 0xFFC68A24,
    )
}

object GridLabelFormatter {
  fun columnLabel(index: Int, mode: GridLabelMode): String? =
    when (mode) {
      GridLabelMode.OFF -> null
      GridLabelMode.COL_LETTERS_ROW_NUMBERS,
      GridLabelMode.LETTERS_ONLY -> indexToLetters(index)
      GridLabelMode.NUMBERS_ONLY -> (index + 1).toString()
    }

  fun rowLabel(index: Int, mode: GridLabelMode): String? =
    when (mode) {
      GridLabelMode.OFF -> null
      GridLabelMode.COL_LETTERS_ROW_NUMBERS,
      GridLabelMode.NUMBERS_ONLY -> (index + 1).toString()
      GridLabelMode.LETTERS_ONLY -> indexToLetters(index)
    }

  fun indexToLetters(index: Int): String {
    var n = index.coerceAtLeast(0)
    val sb = StringBuilder()
    do {
      val rem = n % 26
      sb.append(('A'.code + rem).toChar())
      n = (n / 26) - 1
    } while (n >= 0)
    return sb.reverse().toString()
  }

  fun stepIntervalForCount(count: Int, maxLabels: Int = 12): Int =
    if (count <= maxLabels) 1 else ceil(count.toDouble() / maxLabels.toDouble()).toInt().coerceAtLeast(2)
}
