package com.example.ui.state

import android.graphics.Bitmap
import android.net.Uri
import com.example.data.local.CanvasExportResult
import com.example.data.local.DrawingLayerType
import com.example.data.local.DrawingProjectData
import com.example.data.local.DrawingTool
import com.example.data.local.FolderEntity
import com.example.data.local.GalleryViewMode
import com.example.data.local.GridOverlayMode
import com.example.data.local.ImagePrepConfig
import com.example.data.local.PracticeStatus
import com.example.data.local.ReferenceCategory
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.SortOption
import com.example.data.local.StudioInkPalette
import com.example.data.local.ThemeMode
import com.example.data.local.TutorAnalysisStatus
import com.example.data.local.SymmetryConfig
import com.example.data.local.BrushPresetEntity
import com.example.data.local.StrokeConfig
import com.example.data.local.ColorPalette
import com.example.data.local.ColorSwatch
import com.example.data.local.CanvasConfig
import com.example.data.local.LayerStateV2
import com.example.data.local.ReferenceImageState
import com.example.data.local.GhostModeConfig
import com.example.data.local.SelectionState
import com.example.data.local.ShapeConfig
import com.example.data.local.RulerConfig

enum class MobileTab(val label: String) {
  GALLERY("Gallery"),
  COLLECTIONS("Collections"),
  STUDIO("Studio"),
  FAVORITES("Favorites"),
}

enum class StudioDestination {
  MAIN_STUDIO,
  IMAGE_PREP,
  DRAWING_CANVAS,
}

enum class AutosaveStatus(val label: String) {
  IDLE("Ready"),
  SAVING("Autosaving..."),
  SAVED("Autosaved offline"),
}

data class FilterState(
  val searchQuery: String = "",
  val categoryFilter: ReferenceCategory? = null,
  val statusFilter: PracticeStatus? = null,
  val folderFilterId: Long? = null,
  val favoritesOnly: Boolean = false,
) {
  val hasActiveFilters: Boolean
    get() =
      searchQuery.isNotBlank() ||
        categoryFilter != null ||
        statusFilter != null ||
        folderFilterId != null ||
        favoritesOnly
}

data class StudioStats(
  val totalCount: Int = 0,
  val favoritesCount: Int = 0,
  val notStartedCount: Int = 0,
  val inProgressCount: Int = 0,
  val completedCount: Int = 0,
  val totalPracticeMinutes: Int = 0,
)

data class StudyToolsState(
  val gridMode: GridOverlayMode = GridOverlayMode.NONE,
  val isGrayscale: Boolean = false,
  val isFlippedHorizontally: Boolean = false,
)

data class TimerState(
  val referenceId: Long? = null,
  val isRunning: Boolean = false,
  val elapsedSeconds: Int = 0,
)

data class DrawingUiState(
  val destination: StudioDestination = StudioDestination.MAIN_STUDIO,
  val prepConfig: ImagePrepConfig = ImagePrepConfig(),
  val preparedBitmap: Bitmap? = null,
  val project: DrawingProjectData = DrawingProjectData(referenceId = 0L),
  val activeTool: DrawingTool = DrawingTool.PENCIL,
  val activeLayer: DrawingLayerType = DrawingLayerType.CONSTRUCTION,
  val activeColorArgb: Long = StudioInkPalette.colors.first().second,
  val brushSizeDp: Float = DrawingTool.PENCIL.defaultSize,
  val brushOpacity: Float = DrawingTool.PENCIL.defaultOpacity,
  val brushTexture: Float = DrawingTool.PENCIL.defaultTexture,
  val brushHardness: Float = 0.5f,
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val autosaveStatus: AutosaveStatus = AutosaveStatus.IDLE,
  val isExporting: Boolean = false,
  val lastExportResult: CanvasExportResult? = null,
  val tutorAnalysisStatus: TutorAnalysisStatus = TutorAnalysisStatus.Idle,

  // New drawing enhancements
  val symmetryConfig: SymmetryConfig = SymmetryConfig(),
  val strokeConfig: StrokeConfig = StrokeConfig(),
  val activeColorSwatch: ColorSwatch? = null,
  val colorPalettes: List<ColorPalette> = emptyList(),
  val activePaletteId: String? = null,
  val canvasConfig: CanvasConfig = CanvasConfig(),
  val layersV2: List<LayerStateV2> = emptyList(),
  val referenceImages: List<ReferenceImageState> = emptyList(),
  val ghostMode: GhostModeConfig = GhostModeConfig(),
  val selectionState: SelectionState = SelectionState(),
  val shapeConfig: ShapeConfig = ShapeConfig(),
  val rulerConfig: RulerConfig = RulerConfig(),
  val activeBrushPresetId: String? = null,
  val brushPresets: List<BrushPresetEntity> = emptyList(),
)

data class StudioUiState(
  val isLoading: Boolean = true,
  val allReferences: List<ReferenceItemEntity> = emptyList(),
  val filteredReferences: List<ReferenceItemEntity> = emptyList(),
  val favoriteReferences: List<ReferenceItemEntity> = emptyList(),
  val folders: List<FolderEntity> = emptyList(),
  val folderItemCounts: Map<Long, Int> = emptyMap(),
  val selectedReference: ReferenceItemEntity? = null,
  val filterState: FilterState = FilterState(),
  val sortOption: SortOption = SortOption.NEWEST,
  val viewMode: GalleryViewMode = GalleryViewMode.GRID,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val leftPanelRatio: Float = 0.22f,
  val rightPanelRatio: Float = 0.34f,
  val mobileTab: MobileTab = MobileTab.GALLERY,
  val isFullscreenStudy: Boolean = false,
  val studyTools: StudyToolsState = StudyToolsState(),
  val timerState: TimerState = TimerState(),
  val stats: StudioStats = StudioStats(),
  val pendingImportUris: List<Uri> = emptyList(),
  val isImporting: Boolean = false,
  val showImportSourceSheet: Boolean = false,
  val statusMessage: String? = null,
  val drawing: DrawingUiState = DrawingUiState(),

  // New features
  val practiceStreak: Int = 0,
  val totalPracticeMinutes: Int = 0,
  val totalPracticeDays: Int = 0,
  val language: com.example.data.local.Language = com.example.data.local.Language.ENGLISH,
  val difficulty: com.example.data.local.DifficultyLevel = com.example.data.local.DifficultyLevel.INTERMEDIATE,
)
