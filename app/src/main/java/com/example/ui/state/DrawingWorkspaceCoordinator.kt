package com.example.ui.state

import android.app.Application
import android.graphics.Bitmap
import com.example.data.local.CanvasBackgroundPreset
import com.example.data.local.CanvasExporter
import com.example.data.local.CropAspectPreset
import com.example.data.local.CropRectNormalized
import com.example.data.local.CustomGridConfig
import com.example.data.local.DrawingLayerType
import com.example.data.local.DrawingProjectData
import com.example.data.local.DrawingStroke
import com.example.data.local.DrawingTool
import com.example.data.local.GridDiagonalMode
import com.example.data.local.GridDisplayTarget
import com.example.data.local.GridLabelMode
import com.example.data.local.GridLearningStage
import com.example.data.local.GridLineStyle
import com.example.data.local.GridOverlayMode
import com.example.data.local.GridPreset
import com.example.data.local.ImagePrepConfig
import com.example.data.local.ImagePrepRenderer
import com.example.data.local.LearningGuideStage
import com.example.data.local.PracticeMode
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.StudioRepository
import com.example.data.ai.FirebaseVisionTutorService
import com.example.data.ai.VisionTutorService
import com.example.data.local.SmartLayerType
import com.example.data.local.TutorAnalysisStatus
import com.example.data.local.TutorMethod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DrawingWorkspaceCoordinator(
  private val application: Application,
  private val repository: StudioRepository,
  private val scope: CoroutineScope,
  private val onPostStatus: (String) -> Unit,
  visionTutorService: VisionTutorService = FirebaseVisionTutorService(),
) {
  private val _state = MutableStateFlow(DrawingUiState())
  val state: StateFlow<DrawingUiState> = _state.asStateFlow()

  val aiTutor =
    AiTutorController(
      application = application,
      visionTutorService = visionTutorService,
      scope = scope,
      getState = { _state.value },
      updateUiState = { transform -> _state.update(transform) },
      mutateProject = ::mutateProject,
      onPostStatus = onPostStatus,
    )

  private var loadedReferenceId: Long? = null
  private var loadedImagePath: String? = null
  private var undoStack = mutableListOf<DrawingProjectData>()
  private var redoStack = mutableListOf<DrawingProjectData>()

  private val toolConfigs =
    mutableMapOf<DrawingTool, Triple<Float, Float, Float>>().apply {
      DrawingTool.entries.forEach {
        put(it, Triple(it.defaultSize, it.defaultOpacity, it.defaultTexture))
      }
    }

  private var prepSaveJob: Job? = null
  private var bitmapRenderJob: Job? = null
  private var canvasAutosaveJob: Job? = null

  fun onSelectedReferenceChanged(reference: ReferenceItemEntity?) {
    aiTutor.cancelActiveAnalysis()
    if (reference == null) {
      loadedReferenceId = null
      loadedImagePath = null
      _state.update {
        it.copy(
          prepConfig = ImagePrepConfig(),
          preparedBitmap = null,
          project = DrawingProjectData(referenceId = 0L),
          canUndo = false,
          canRedo = false,
          tutorAnalysisStatus = TutorAnalysisStatus.Idle,
        )
      }
      return
    }
    if (reference.id == loadedReferenceId && reference.imagePath == loadedImagePath) return

    // Flush pending autosave for previous reference before switching
    flushCanvasAutosaveSync()

    loadedReferenceId = reference.id
    loadedImagePath = reference.imagePath
    undoStack.clear()
    redoStack.clear()

    scope.launch {
      val (prep, project) = repository.loadWorkspace(reference.id)
      // Verify still selected
      if (loadedReferenceId != reference.id) return@launch
      _state.update { current ->
        current.copy(
          prepConfig = prep,
          project = project,
          canUndo = false,
          canRedo = false,
          autosaveStatus = AutosaveStatus.IDLE,
        )
      }
      aiTutor.syncStatusFromProject(project)
      refreshPreparedBitmap(reference.imagePath, prep)
    }
  }

  fun openImagePrep(reference: ReferenceItemEntity?) {
    if (reference != null) {
      onSelectedReferenceChanged(reference)
    }
    _state.update { it.copy(destination = StudioDestination.IMAGE_PREP) }
  }

  fun openDrawingCanvas(reference: ReferenceItemEntity?) {
    if (reference != null) {
      onSelectedReferenceChanged(reference)
    }
    _state.update { it.copy(destination = StudioDestination.DRAWING_CANVAS) }
  }

  fun closeToMainStudio() {
    flushCanvasAutosaveSync()
    flushPrepSaveSync()
    _state.update { it.copy(destination = StudioDestination.MAIN_STUDIO) }
  }

  // ---- Image Preparation Controls ----

  fun updatePrepConfig(transform: (ImagePrepConfig) -> ImagePrepConfig) {
    val refId = loadedReferenceId ?: return
    val path = loadedImagePath ?: return
    val nextPrep = transform(_state.value.prepConfig)
    _state.update { it.copy(prepConfig = nextPrep) }
    schedulePrepSave(refId, nextPrep)
    refreshPreparedBitmap(path, nextPrep)
  }

  fun applyAspectPresetCrop(preset: CropAspectPreset) {
    val ratio = preset.ratio
    if (ratio == null) {
      updatePrepConfig { it.copy(cropRect = CropRectNormalized()) }
      return
    }
    val bmp = _state.value.preparedBitmap
    // Base center crop around current image or 1:1 normalized frame
    val currentW = bmp?.width?.toFloat() ?: 4f
    val currentH = bmp?.height?.toFloat() ?: 3f
    val sourceRatio = (currentW / currentH).coerceIn(0.2f, 5f)
    val rect =
      if (ratio > sourceRatio) {
        val h = (sourceRatio / ratio).coerceIn(0.2f, 1f)
        val top = (1f - h) / 2f
        CropRectNormalized(0f, top, 1f, top + h)
      } else {
        val w = (ratio / sourceRatio).coerceIn(0.2f, 1f)
        val left = (1f - w) / 2f
        CropRectNormalized(left, 0f, left + w, 1f)
      }
    updatePrepConfig { it.copy(cropRect = rect.normalized()) }
  }

  fun rotatePrepBy(deltaDegrees: Float) {
    updatePrepConfig {
      val next = ((it.rotationDegrees + deltaDegrees) % 360f + 360f) % 360f
      it.copy(rotationDegrees = if (next > 180f) next - 360f else next)
    }
  }

  fun resetPrepConfig() {
    updatePrepConfig { ImagePrepConfig() }
    onPostStatus("Image adjustments reset")
  }

  fun savePrepNow() {
    val refId = loadedReferenceId ?: return
    val prep = _state.value.prepConfig
    prepSaveJob?.cancel()
    scope.launch {
      repository.saveImagePrep(refId, prep)
      if (_state.value.destination == StudioDestination.IMAGE_PREP) {
        onPostStatus("Reference preparation saved")
      }
    }
  }

  private fun schedulePrepSave(refId: Long, prep: ImagePrepConfig) {
    prepSaveJob?.cancel()
    prepSaveJob =
      scope.launch {
        delay(250L)
        repository.saveImagePrep(refId, prep)
      }
  }

  private fun flushPrepSaveSync() {
    val refId = loadedReferenceId ?: return
    if (prepSaveJob?.isActive == true) {
      prepSaveJob?.cancel()
      val prep = _state.value.prepConfig
      scope.launch { repository.saveImagePrep(refId, prep) }
    }
  }

  private fun refreshPreparedBitmap(imagePath: String, prep: ImagePrepConfig) {
    bitmapRenderJob?.cancel()
    bitmapRenderJob =
      scope.launch {
        val bmp: Bitmap? = ImagePrepRenderer.loadPreparedBitmap(application, imagePath, prep)
        if (loadedImagePath == imagePath) {
          _state.update { it.copy(preparedBitmap = bmp) }
        }
      }
  }

  // ---- Drawing Canvas Tools & Layers ----

  fun selectTool(tool: DrawingTool) {
    val saved = toolConfigs[tool] ?: Triple(tool.defaultSize, tool.defaultOpacity, tool.defaultTexture)
    _state.update {
      it.copy(
        activeTool = tool,
        brushSizeDp = saved.first,
        brushOpacity = saved.second,
        brushTexture = saved.third,
      )
    }
  }

  fun setBrushSize(sizeDp: Float) {
    val clamped = sizeDp.coerceIn(1f, 64f)
    val tool = _state.value.activeTool
    val curr = toolConfigs[tool] ?: Triple(tool.defaultSize, tool.defaultOpacity, tool.defaultTexture)
    toolConfigs[tool] = curr.copy(first = clamped)
    _state.update { it.copy(brushSizeDp = clamped) }
  }

  fun setBrushOpacity(opacity: Float) {
    val clamped = opacity.coerceIn(0.05f, 1f)
    val tool = _state.value.activeTool
    val curr = toolConfigs[tool] ?: Triple(tool.defaultSize, tool.defaultOpacity, tool.defaultTexture)
    toolConfigs[tool] = curr.copy(second = clamped)
    _state.update { it.copy(brushOpacity = clamped) }
  }

  fun setBrushTexture(texture: Float) {
    val clamped = texture.coerceIn(0f, 1f)
    val tool = _state.value.activeTool
    val curr = toolConfigs[tool] ?: Triple(tool.defaultSize, tool.defaultOpacity, tool.defaultTexture)
    toolConfigs[tool] = curr.copy(third = clamped)
    _state.update { it.copy(brushTexture = clamped) }
  }

  fun selectColor(colorArgb: Long) {
    _state.update { state ->
      val nextTool =
        if (state.activeTool == DrawingTool.ERASER) DrawingTool.PENCIL else state.activeTool
      val saved = toolConfigs[nextTool]
      state.copy(
        activeColorArgb = colorArgb,
        activeTool = nextTool,
        brushSizeDp = saved?.first ?: state.brushSizeDp,
        brushOpacity = saved?.second ?: state.brushOpacity,
        brushTexture = saved?.third ?: state.brushTexture,
      )
    }
  }

  fun selectLayer(layer: DrawingLayerType) {
    _state.update { it.copy(activeLayer = layer) }
  }

  fun toggleLayerVisibility(layer: DrawingLayerType) {
    mutateProject(recordUndo = false) { proj ->
      proj.copy(
        layers =
          proj.layers.map { if (it.type == layer) it.copy(isVisible = !it.isVisible) else it }
      )
    }
  }

  fun toggleLayerLock(layer: DrawingLayerType) {
    mutateProject(recordUndo = false) { proj ->
      proj.copy(
        layers = proj.layers.map { if (it.type == layer) it.copy(isLocked = !it.isLocked) else it }
      )
    }
  }

  fun setLayerOpacity(layer: DrawingLayerType, opacity: Float) {
    mutateProject(recordUndo = false) { proj ->
      proj.copy(
        layers =
          proj.layers.map {
            if (it.type == layer) it.copy(opacity = opacity.coerceIn(0.05f, 1f)) else it
          }
      )
    }
  }

  fun commitStroke(stroke: DrawingStroke) {
    mutateProject(recordUndo = true) { proj ->
      val nextStrokes = proj.strokes + stroke
      val nextStage =
        if (proj.practiceMode == PracticeMode.LEARNING && proj.learningAutoFade) {
          when {
            nextStrokes.size >= 24 -> LearningGuideStage.PURE_OBSERVATION
            nextStrokes.size >= 14 -> LearningGuideStage.ANCHORS_ONLY
            nextStrokes.size >= 6 -> LearningGuideStage.LANDMARKS
            else -> proj.learningStage
          }
        } else {
          proj.learningStage
        }
      val grid = proj.customGrid
      val nextGridStage =
        if (grid.enabled && grid.gridLearningEnabled && grid.gridLearningAutoFade) {
          val strokeDriven =
            when {
              nextStrokes.size >= 30 -> GridLearningStage.FREEHAND
              nextStrokes.size >= 20 -> GridLearningStage.GHOST
              nextStrokes.size >= 12 -> GridLearningStage.SUBTLE
              nextStrokes.size >= 5 -> GridLearningStage.MEDIUM
              else -> grid.gridLearningStage
            }
          if (strokeDriven.ordinal > grid.gridLearningStage.ordinal) strokeDriven
          else grid.gridLearningStage
        } else {
          grid.gridLearningStage
        }
      proj.copy(
        strokes = nextStrokes,
        learningStage = nextStage,
        customGrid =
          if (nextGridStage != grid.gridLearningStage) {
            grid.copy(gridLearningStage = nextGridStage)
          } else {
            grid
          },
      )
    }
  }

  fun undo() {
    if (undoStack.isEmpty()) return
    val current = _state.value.project
    val previous = undoStack.removeAt(undoStack.lastIndex)
    redoStack.add(current)
    _state.update {
      it.copy(
        project = previous,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
      )
    }
    scheduleCanvasAutosave(previous)
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    val current = _state.value.project
    val next = redoStack.removeAt(redoStack.lastIndex)
    undoStack.add(current)
    _state.update {
      it.copy(
        project = next,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
      )
    }
    scheduleCanvasAutosave(next)
  }

  fun clearActiveLayer() {
    val active = _state.value.activeLayer
    mutateProject(recordUndo = true) { proj ->
      proj.copy(strokes = proj.strokes.filterNot { it.layer == active })
    }
    onPostStatus("Cleared ${active.label} layer")
  }

  fun clearAllLayers() {
    mutateProject(recordUndo = true) { proj -> proj.copy(strokes = emptyList()) }
    onPostStatus("Canvas cleared")
  }

  fun rotateCanvas90() {
    mutateProject(recordUndo = false) { proj ->
      proj.copy(canvasRotationDegrees = (proj.canvasRotationDegrees + 90) % 360)
    }
  }

  fun setCanvasBackground(preset: CanvasBackgroundPreset) {
    mutateProject(recordUndo = false) { proj -> proj.copy(backgroundPreset = preset) }
  }

  fun setPracticeMode(mode: PracticeMode) {
    mutateProject(recordUndo = false) { proj -> proj.copy(practiceMode = mode) }
  }

  fun setAccurateGuideOpacity(opacity: Float) {
    mutateProject(recordUndo = false) { proj ->
      proj.copy(accurateGuideOpacity = opacity.coerceIn(0.05f, 1f))
    }
  }

  fun cycleAccurateGrid() {
    mutateProject(recordUndo = false) { proj ->
      val modes = GridOverlayMode.entries
      val next = modes[(modes.indexOf(proj.accurateGuideGrid) + 1) % modes.size]
      proj.copy(accurateGuideGrid = next)
    }
  }

  fun toggleAccurateReferenceOverlay() {
    mutateProject(recordUndo = false) { proj ->
      proj.copy(accurateShowReferenceOverlay = !proj.accurateShowReferenceOverlay)
    }
  }

  fun toggleAccurateReferenceAboveLayers() {
    mutateProject(recordUndo = false) { proj ->
      proj.copy(accurateReferenceAboveLayers = !proj.accurateReferenceAboveLayers)
    }
  }

  fun setLearningStage(stage: LearningGuideStage) {
    mutateProject(recordUndo = false) { proj -> proj.copy(learningStage = stage) }
  }

  fun fadeLearningGuideStep() {
    mutateProject(recordUndo = false) { proj ->
      val stages = LearningGuideStage.entries
      val nextIdx = (stages.indexOf(proj.learningStage) + 1) % stages.size
      proj.copy(learningStage = stages[nextIdx])
    }
  }

  fun toggleLearningAutoFade() {
    mutateProject(recordUndo = false) { proj ->
      proj.copy(learningAutoFade = !proj.learningAutoFade)
    }
  }

  // ---- Method 3: Customizable Grid System ----

  fun updateCustomGrid(transform: (CustomGridConfig) -> CustomGridConfig) {
    mutateProject(recordUndo = false) { proj ->
      if (proj.customGrid.isGridLocked) return@mutateProject proj
      proj.copy(customGrid = transform(proj.customGrid))
    }
  }

  fun toggleGridLock() {
    mutateProject(recordUndo = false) { proj ->
      val nextLocked = !proj.customGrid.isGridLocked
      proj.copy(customGrid = proj.customGrid.copy(isGridLocked = nextLocked))
    }
    val locked = _state.value.project.customGrid.isGridLocked
    onPostStatus(if (locked) "Grid settings locked" else "Grid settings unlocked")
  }

  fun toggleImageLock() {
    mutateProject(recordUndo = false) { proj ->
      val nextLocked = !proj.customGrid.isImageLocked
      proj.copy(customGrid = proj.customGrid.copy(isImageLocked = nextLocked))
    }
    val locked = _state.value.project.customGrid.isImageLocked
    onPostStatus(if (locked) "Image pan & zoom locked" else "Image pan & zoom unlocked")
  }

  fun applyGridPreset(preset: GridPreset) {
    updateCustomGrid { grid ->
      when (preset) {
        GridPreset.OFF -> grid.copy(enabled = false, preset = GridPreset.OFF)
        GridPreset.CUSTOM -> grid.copy(enabled = true, preset = GridPreset.CUSTOM)
        else ->
          grid.copy(
            enabled = true,
            preset = preset,
            rows = preset.rows,
            columns = preset.columns,
          )
      }
    }
  }

  fun setCustomGridDimensions(rows: Int, columns: Int) {
    val safeR = rows.coerceIn(CustomGridConfig.MIN_GRID_DIVISIONS, CustomGridConfig.MAX_GRID_DIVISIONS)
    val safeC = columns.coerceIn(CustomGridConfig.MIN_GRID_DIVISIONS, CustomGridConfig.MAX_GRID_DIVISIONS)
    updateCustomGrid { grid ->
      grid.copy(
        enabled = true,
        preset = GridPreset.CUSTOM,
        rows = safeR,
        columns = safeC,
      )
    }
  }

  fun cycleQuickGridPreset() {
    val grid = _state.value.project.customGrid
    if (grid.isGridLocked) {
      onPostStatus("Grid is locked — unlock to change")
      return
    }
    val nextPreset =
      if (!grid.enabled || grid.preset == GridPreset.OFF) GridPreset.GRID_3X3
      else
        when (grid.preset) {
          GridPreset.GRID_3X3 -> GridPreset.GRID_4X4
          GridPreset.GRID_4X4 -> GridPreset.GRID_8X8
          else -> GridPreset.OFF
        }
    applyGridPreset(nextPreset)
  }

  fun setGridDiagonalMode(mode: GridDiagonalMode) {
    updateCustomGrid { it.copy(enabled = true, diagonalMode = mode) }
  }

  fun setGridCustomAngle(degrees: Float) {
    updateCustomGrid {
      it.copy(
        enabled = true,
        diagonalMode = GridDiagonalMode.CUSTOM_ANGLE,
        customAngleDegrees = degrees.coerceIn(-85f, 85f),
      )
    }
  }

  fun setGridLabelMode(mode: GridLabelMode) {
    updateCustomGrid { it.copy(labelMode = mode) }
  }

  fun setGridColor(colorArgb: Long) {
    updateCustomGrid { it.copy(colorArgb = colorArgb) }
  }

  fun setGridOpacity(opacity: Float) {
    updateCustomGrid { it.copy(opacity = opacity.coerceIn(0.05f, 1.0f)) }
  }

  fun setGridThickness(thicknessDp: Float) {
    updateCustomGrid { it.copy(thicknessDp = thicknessDp.coerceIn(0.5f, 4.0f)) }
  }

  fun setGridLineStyle(style: GridLineStyle) {
    updateCustomGrid { it.copy(lineStyle = style) }
  }

  fun setGridDisplayTarget(target: GridDisplayTarget) {
    updateCustomGrid { it.copy(displayTarget = target) }
  }

  fun toggleGridLearningMode() {
    updateCustomGrid { grid ->
      val nextEnabled = !grid.gridLearningEnabled
      grid.copy(
        enabled = if (nextEnabled) true else grid.enabled,
        preset = if (nextEnabled && grid.preset == GridPreset.OFF) GridPreset.GRID_3X3 else grid.preset,
        gridLearningEnabled = nextEnabled,
      )
    }
  }

  fun setGridLearningStage(stage: GridLearningStage) {
    updateCustomGrid {
      it.copy(
        enabled = true,
        preset = if (it.preset == GridPreset.OFF) GridPreset.GRID_3X3 else it.preset,
        gridLearningEnabled = true,
        gridLearningStage = stage,
      )
    }
  }

  fun stepGridLearningStage() {
    updateCustomGrid { grid ->
      val stages = GridLearningStage.entries
      val nextIdx = (stages.indexOf(grid.gridLearningStage) + 1) % stages.size
      grid.copy(
        enabled = true,
        preset = if (grid.preset == GridPreset.OFF) GridPreset.GRID_3X3 else grid.preset,
        gridLearningEnabled = true,
        gridLearningStage = stages[nextIdx],
      )
    }
  }

  fun toggleGridLearningAutoFade() {
    updateCustomGrid { it.copy(gridLearningAutoFade = !it.gridLearningAutoFade) }
  }

  fun exportDrawingPng(referenceTitle: String) {
    val currentProject = _state.value.project
    val refId = if (currentProject.referenceId > 0L) currentProject.referenceId else (loadedReferenceId ?: 0L)
    if (refId <= 0L) return
    val project = if (currentProject.referenceId == refId) currentProject else currentProject.copy(referenceId = refId)
    scope.launch {
      _state.update { it.copy(isExporting = true) }
      val result =
        CanvasExporter.exportProjectToPng(
          context = application,
          project = project,
          title = referenceTitle,
        )
      _state.update { it.copy(isExporting = false, lastExportResult = result) }
      if (result != null) {
        onPostStatus(
          if (result.savedToMediaStore) "Exported PNG to Pictures/DrawMateAI"
          else "Exported PNG offline"
        )
      } else {
        onPostStatus("Export failed")
      }
    }
  }

  fun dismissExportDialog() {
    _state.update { it.copy(lastExportResult = null) }
  }

  private fun mutateProject(recordUndo: Boolean, transform: (DrawingProjectData) -> DrawingProjectData) {
    val current = _state.value.project
    val updated = transform(current)
    if (updated == current) return

    if (recordUndo) {
      undoStack.add(current)
      if (undoStack.size > 40) undoStack.removeAt(0)
      redoStack.clear()
    }
    _state.update {
      it.copy(
        project = updated,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
      )
    }
    scheduleCanvasAutosave(updated)
  }

  private fun scheduleCanvasAutosave(project: DrawingProjectData) {
    if (project.referenceId <= 0L) return
    _state.update { it.copy(autosaveStatus = AutosaveStatus.SAVING) }
    canvasAutosaveJob?.cancel()
    canvasAutosaveJob =
      scope.launch {
        delay(350L)
        repository.saveDrawingProject(project)
        _state.update { it.copy(autosaveStatus = AutosaveStatus.SAVED) }
      }
  }

  fun flushCanvasAutosaveSync() {
    val project = _state.value.project
    if (project.referenceId <= 0L) return
    if (canvasAutosaveJob?.isActive == true || _state.value.autosaveStatus == AutosaveStatus.SAVING) {
      canvasAutosaveJob?.cancel()
      scope.launch {
        repository.saveDrawingProject(project)
        _state.update { it.copy(autosaveStatus = AutosaveStatus.SAVED) }
      }
    }
  }
}
