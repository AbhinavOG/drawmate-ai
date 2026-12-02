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
