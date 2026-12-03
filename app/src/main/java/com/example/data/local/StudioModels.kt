package com.example.data.local

enum class PracticeStatus(val label: String) {
  NOT_STARTED("Not Started"),
  IN_PROGRESS("In Progress"),
  COMPLETED("Completed"),
}

enum class ReferenceCategory(val label: String) {
  PORTRAIT("Portrait"),
  ANATOMY("Anatomy"),
  STILL_LIFE("Still Life"),
  ARCHITECTURE("Architecture"),
  LANDSCAPE("Landscape"),
  GESTURE("Gesture"),
  SKETCH("Sketch"),
  CUSTOM("Custom"),
}

enum class SortOption(val label: String) {
  NEWEST("Newest First"),
  OLDEST("Oldest First"),
  TITLE_ASC("Title A–Z"),
  RECENTLY_PRACTICED("Recently Practiced"),
  STATUS("Practice Status"),
}

enum class GalleryViewMode {
  GRID,
  LIST,
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light Studio"),
  DARK("Dark Charcoal"),
}

enum class GridOverlayMode(val label: String) {
  NONE("No Grid"),
  THIRDS("Rule of Thirds"),
  GRID_4X4("4×4 Study Grid"),
  CROSSHAIR("Center Crosshair"),
}

enum class FolderAccent(val label: String, val hex: Long) {
  TERRACOTTA("Terracotta", 0xFFB85D3B),
  VIRIDIAN("Viridian", 0xFF3E5C58),
  OLIVE("Olive", 0xFF4A6B4D),
  OCHRE("Ochre", 0xFFB58338),
  CHARCOAL("Charcoal", 0xFF4A4742),
}

// ============================================================
// NEW ENUMS FOR ENHANCED FEATURES
// ============================================================

enum class Language(val label: String, val nativeLabel: String, val code: String) {
  ENGLISH("English", "English", "en"),
  HINGLISH("Hinglish", "Hinglish", "hi-Latn"),
  HINDI("Hindi", "हिन्दी", "hi"),
}

enum class DifficultyLevel(val label: String, val description: String) {
  BEGINNER(
    "Beginner",
    "Simplified explanations, more guidance, basic exercises"
  ),
  INTERMEDIATE(
    "Intermediate",
    "Balanced guidance and independence, standard exercises"
  ),
  ADVANCED(
    "Advanced",
    "Minimal guidance, complex exercises, self-directed practice"
  ),
}

// User-facing settings
data class AppSettings(
  val language: Language = Language.ENGLISH,
  val difficulty: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
  val defaultDrawingMethod: TutorMethod = TutorMethod.LOOMIS,
  val galleryLayout: GalleryViewMode = GalleryViewMode.GRID,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val autosaveEnabled: Boolean = true,
  val aiHintFrequency: AiHintFrequency = AiHintFrequency.MEDIUM,
  val exportResolution: ExportResolution = ExportResolution.HIGH,
  val brushPreferences: BrushPreferences = BrushPreferences(),
  val practiceRemindersEnabled: Boolean = false,
  val practiceReminderTime: String = "19:00", // HH:mm
)

enum class AiHintFrequency(val label: String) {
  LOW("Rare"),
  MEDIUM("Balanced"),
  HIGH("Frequent"),
  NONE("Never"),
}

enum class ExportResolution(val label: String, val maxDimension: Int) {
  LOW("Low (1080px)", 1080),
  MEDIUM("Medium (2048px)", 2048),
  HIGH("High (4096px)", 4096),
  ORIGINAL("Original", 8192),
}

data class BrushPreferences(
  val defaultTool: DrawingTool = DrawingTool.PENCIL,
  val pressureSensitivity: Float = 1.0f,
  val smoothing: Float = 0.5f,
)
