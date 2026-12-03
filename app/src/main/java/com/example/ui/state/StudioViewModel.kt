package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.FirebaseVisionTutorService
import com.example.data.ai.VisionTutorService
import com.example.data.local.DrawMateDatabase
import com.example.data.local.FolderAccent
import com.example.data.local.FolderEntity
import com.example.data.local.GalleryViewMode
import com.example.data.local.GridOverlayMode
import com.example.data.local.LocalImageStorage
import com.example.data.local.PracticeStatus
import com.example.data.local.ReferenceCategory
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.SortOption
import com.example.data.local.StudioPreferences
import com.example.data.local.StudioPrefsState
import com.example.data.local.StudioRepository
import com.example.data.local.ThemeMode
import com.example.data.local.BrushPresetEntity
import com.example.data.local.ColorPalette
import com.example.data.local.ColorSwatch
import com.example.data.local.PracticeSessionEntity
import com.example.data.local.Language
import com.example.data.local.DifficultyLevel
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StudioViewModel(
  application: Application,
  visionTutorService: VisionTutorService = FirebaseVisionTutorService(),
) : AndroidViewModel(application) {
  private val repository: StudioRepository

  init {
    val db = DrawMateDatabase.getInstance(application)
    val imageStorage = LocalImageStorage(application)
    val prefs = StudioPreferences(application)
    repository =
      StudioRepository(
        folderDao = db.folderDao(),
        referenceDao = db.referenceDao(),
        workspaceDao = db.drawingWorkspaceDao(),
        brushPresetDao = db.brushPresetDao(),
        colorPaletteDao = db.colorPaletteDao(),
        colorSwatchDao = db.colorSwatchDao(),
        canvasConfigDao = db.canvasConfigDao(),
        layerStateDaoV2 = db.layerStateDaoV2(),
        referenceImageDao = db.referenceImageDao(),
        tutorialProgressDao = db.tutorialProgressDao(),
        practiceSessionDao = db.practiceSessionDao(),
        userSettingDao = db.userSettingDao(),
        imageStorage = imageStorage,
        preferences = prefs,
      )
    viewModelScope.launch {
      repository.ensureStarterPackSeeded()
      repository.ensureDefaultsSeeded()
    }
  }

  private val filterState = MutableStateFlow(FilterState())
  private val selectedReferenceId = MutableStateFlow<Long?>(null)
  private val mobileTab = MutableStateFlow(MobileTab.GALLERY)
  private val isFullscreenStudy = MutableStateFlow(false)
  private val studyTools = MutableStateFlow(StudyToolsState())
  private val timerState = MutableStateFlow(TimerState())
  private val pendingImportUris = MutableStateFlow<List<Uri>>(emptyList())
  private val isImporting = MutableStateFlow(false)
  private val showImportSourceSheet = MutableStateFlow(false)
  private val statusMessage = MutableStateFlow<String?>(null)

  val drawingCoordinator =
    DrawingWorkspaceCoordinator(
      application = application,
      repository = repository,
      scope = viewModelScope,
      onPostStatus = ::postStatus,
      visionTutorService = visionTutorService,
    )

  private var timerJob: Job? = null
  private var tempCameraFile: File? = null
  private var pendingCameraUri: Uri? = null

  private val transientUiFlow =
    combine(
      combine(mobileTab, isFullscreenStudy, studyTools, timerState) { tab, full, tools, timer ->
        Quad(tab, full, tools, timer)
      },
      combine(pendingImportUris, isImporting, showImportSourceSheet, statusMessage) {
        pending,
        importing,
        sheet,
        msg ->
        Quad(pending, importing, sheet, msg)
      },
      drawingCoordinator.state,
    ) { a, b, drawing ->
      Triple(a, b, drawing)
    }

  private val baseUiState =
    repository.references
      .combine(repository.folders) { refs, folders -> Pair(refs, folders) }
      .combine(repository.prefs) { pair, prefs -> Triple(pair.first, pair.second, prefs) }
      .combine(filterState) { triple, filters -> Triple(triple.first, triple.second, triple.third, filters) }
      .combine(selectedReferenceId) { triple, selId -> Triple(triple.first, triple.second, triple.third, filters, selId) }
      val refList = references as List<ReferenceItemEntity>
      val filtered = applyFiltersAndSort(refList, filters, prefs.sortOption)
      val favoriteFiltered =
        applyFiltersAndSort(
          items = refList,
          filters = filters.copy(favoritesOnly = true, folderFilterId = null),
          sortOption = prefs.sortOption,
        )
      val countsByFolder =
        refList.mapNotNull { it.folderId }.groupingBy { it }.eachCount()

      val selected =
        refList.find { it.id == selId }
          ?: filtered.firstOrNull()
          ?: refList.firstOrNull()

      val stats =
        StudioStats(
          totalCount = refList.size,
          favoritesCount = refList.count { it.isFavorite },
          notStartedCount = refList.count { it.status == PracticeStatus.NOT_STARTED },
          inProgressCount = refList.count { it.status == PracticeStatus.IN_PROGRESS },
          completedCount = refList.count { it.status == PracticeStatus.COMPLETED },
          totalPracticeMinutes = refList.sumOf { it.practiceMinutes.toInt() },
        )

        StudioUiState(
          isLoading = false,
          allReferences = refList,
          filteredReferences = filtered,
          favoriteReferences = favoriteFiltered,
          folders = folders,
          folderItemCounts = countsByFolder,
          selectedReference = selected,
          filterState = filters,
          sortOption = prefs.sortOption,
          viewMode = prefs.viewMode,
          themeMode = prefs.themeMode,
          leftPanelRatio = prefs.leftPanelRatio,
          rightPanelRatio = prefs.rightPanelRatio,
          mobileTab = transient.first.first,
          isFullscreenStudy = transient.first.second,
          studyTools = transient.first.third,
          timerState = transient.first.fourth,
          stats = stats,
          pendingImportUris = transient.second.first,
          isImporting = transient.second.second,
          showImportSourceSheet = transient.second.third,
          statusMessage = transient.second.fourth,
          drawing = transient.third.copy(),
        )
      }

  val uiState: StateFlow<StudioUiState> =
    baseUiState
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudioUiState(),
      )

  init {
    viewModelScope.launch {
      uiState
        .map { it.selectedReference }
        .distinctUntilChanged { a, b -> a?.id == b?.id && a?.imagePath == b?.imagePath }
        .collect { ref -> drawingCoordinator.onSelectedReferenceChanged(ref) }
    }
  }

  override fun onCleared() {
    drawingCoordinator.flushCanvasAutosaveSync()
    super.onCleared()
  }

  private fun applyFiltersAndSort(
    items: List<ReferenceItemEntity>,
    filters: FilterState,
    sortOption: SortOption,
  ): List<ReferenceItemEntity> {
    val query = filters.searchQuery.trim().lowercase()
    val filtered =
      items.filter { item ->
        val matchesQuery =
          query.isEmpty() ||
            item.title.lowercase().contains(query) ||
            item.notes.lowercase().contains(query) ||
            item.category.lowercase().contains(query)
        val matchesCategory =
          filters.categoryFilter == null || item.category == filters.categoryFilter.label
        val matchesStatus = filters.statusFilter == null || item.status == filters.statusFilter
        val matchesFolder =
          filters.folderFilterId == null || item.folderId == filters.folderFilterId
        val matchesFav = !filters.favoritesOnly || item.isFavorite

        matchesQuery && matchesCategory && matchesStatus && matchesFolder && matchesFav
      }

    return when (sortOption) {
      SortOption.NEWEST -> filtered.sortedByDescending { it.createdAt }
      SortOption.OLDEST -> filtered.sortedBy { it.createdAt }
      SortOption.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
      SortOption.RECENTLY_PRACTICED ->
        filtered.sortedByDescending { it.lastPracticedAt ?: it.updatedAt }
      SortOption.STATUS ->
        filtered.sortedWith(compareBy<ReferenceItemEntity> { it.status.ordinal }.thenByDescending { it.updatedAt })
    }
  }

  fun setSearchQuery(query: String) {
    filterState.update { it.copy(searchQuery = query) }
  }

  fun setCategoryFilter(category: ReferenceCategory?) {
    filterState.update { current ->
      current.copy(categoryFilter = if (current.categoryFilter == category) null else category)
    }
  }

  fun setStatusFilter(status: PracticeStatus?) {
    filterState.update { current ->
      current.copy(statusFilter = if (current.statusFilter == status) null else status)
    }
  }

  fun setFolderFilter(folderId: Long?) {
    filterState.update { it.copy(folderFilterId = folderId, favoritesOnly = false) }
  }

  fun toggleFavoritesOnlyFilter() {
    filterState.update { it.copy(favoritesOnly = !it.favoritesOnly) }
  }

  fun selectFavoritesLibrary() {
    filterState.update {
      it.copy(folderFilterId = null, favoritesOnly = true, statusFilter = null, categoryFilter = null)
    }
  }

  fun selectAllReferencesFilter() {
    filterState.update {
      it.copy(folderFilterId = null, favoritesOnly = false, statusFilter = null, categoryFilter = null)
    }
  }

  fun clearAllFilters() {
    filterState.value = FilterState()
  }

  fun selectReference(id: Long, openStudioOnMobile: Boolean = false) {
    selectedReferenceId.value = id
    if (openStudioOnMobile) {
      mobileTab.value = MobileTab.STUDIO
    }
  }

  fun setMobileTab(tab: MobileTab) {
    mobileTab.value = tab
  }

  fun openFolderInGallery(folderId: Long?) {
    filterState.update { it.copy(folderFilterId = folderId, favoritesOnly = false) }
    mobileTab.value = MobileTab.GALLERY
  }

  fun setFullscreenStudy(fullscreen: Boolean) {
    isFullscreenStudy.value = fullscreen
  }

  fun cycleGridOverlay() {
    drawingCoordinator.cycleQuickGridPreset()
    val customGrid = drawingCoordinator.state.value.project.customGrid
    studyTools.update { current ->
      val syncedMode =
        if (!customGrid.enabled) GridOverlayMode.NONE
        else
          when {
            customGrid.safeRows == 3 && customGrid.safeColumns == 3 -> GridOverlayMode.THIRDS
            customGrid.safeRows == 4 && customGrid.safeColumns == 4 -> GridOverlayMode.GRID_4X4
            else -> GridOverlayMode.THIRDS
          }
      current.copy(gridMode = syncedMode)
    }
  }

  fun toggleGrayscale() {
    studyTools.update { it.copy(isGrayscale = !it.isGrayscale) }
  }

  fun toggleFlipHorizontal() {
    studyTools.update { it.copy(isFlippedHorizontally = !it.isFlippedHorizontally) }
  }

  fun cycleThemeMode() {
    viewModelScope.launch {
      val current = uiState.value.themeMode
      val next =
        when (current) {
          ThemeMode.SYSTEM -> ThemeMode.LIGHT
          ThemeMode.LIGHT -> ThemeMode.DARK
          ThemeMode.DARK -> ThemeMode.SYSTEM
        }
      repository.setThemeMode(next)
      postStatus("Theme: ${next.label}")
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  fun toggleViewMode() {
    viewModelScope.launch {
      val next =
        if (uiState.value.viewMode == GalleryViewMode.GRID) GalleryViewMode.LIST
        else GalleryViewMode.GRID
      repository.setViewMode(next)
    }
  }

  fun setSortOption(option: SortOption) {
    viewModelScope.launch { repository.setSortOption(option) }
  }

  fun updatePanelRatios(leftRatio: Float, rightRatio: Float) {
    viewModelScope.launch { repository.setPanelRatios(leftRatio, rightRatio) }
  }

  fun openImportSourceSheet(open: Boolean) {
    showImportSourceSheet.value = open
  }

  fun prepareCameraCapture(): Uri {
    val (uri, file) = repository.createTempCameraUri()
    tempCameraFile = file
    pendingCameraUri = uri
    return uri
  }

  fun onCameraCaptureResult(success: Boolean) {
    val uri = pendingCameraUri
    pendingCameraUri = null
    if (success && uri != null) {
      pendingImportUris.value = listOf(uri)
    } else {
      repository.cleanupTempCameraFile(tempCameraFile)
      tempCameraFile = null
    }
  }

  fun onCameraLaunchFailed() {
    pendingCameraUri = null
    repository.cleanupTempCameraFile(tempCameraFile)
    tempCameraFile = null
    postStatus("No camera app available on this device")
  }

  fun postUserNotice(message: String) {
    postStatus(message)
  }

  fun onPhotosPicked(uris: List<Uri>) {
    if (uris.isNotEmpty()) {
      pendingImportUris.value = uris
    }
  }

  fun cancelPendingImport() {
    pendingImportUris.value = emptyList()
    repository.cleanupTempCameraFile(tempCameraFile)
    tempCameraFile = null
  }

  fun confirmImport(
    baseTitle: String,
    category: ReferenceCategory,
    folderId: Long?,
    status: PracticeStatus,
    notes: String,
  ) {
    val uris = pendingImportUris.value
    if (uris.isEmpty()) return
    viewModelScope.launch {
      isImporting.value = true
      val importedIds =
        repository.importReferences(
          uris = uris,
          baseTitle = baseTitle,
          category = category,
          folderId = folderId,
          status = status,
          notes = notes,
        )
      pendingImportUris.value = emptyList()
      repository.cleanupTempCameraFile(tempCameraFile)
      tempCameraFile = null
      isImporting.value = false
      if (importedIds.isNotEmpty()) {
        selectedReferenceId.value = importedIds.first()
        postStatus(
          if (importedIds.size == 1) "Saved locally to studio"
          else "Saved ${importedIds.size} references offline"
        )
      } else {
        postStatus("Could not import image")
      }
    }
  }

  fun toggleFavorite(item: ReferenceItemEntity) {
    viewModelScope.launch { repository.toggleFavorite(item) }
  }

  fun updateStatus(id: Long, status: PracticeStatus) {
    viewModelScope.launch {
      repository.updateStatus(id, status)
      postStatus("Marked as ${status.label}")
    }
  }

  fun updateNotes(id: Long, notes: String) {
    viewModelScope.launch { repository.updateNotes(id, notes) }
  }

  fun updateTitle(id: Long, title: String) {
    viewModelScope.launch {
      repository.updateTitle(id, title)
      postStatus("Title updated")
    }
  }

  fun updateCategory(id: Long, category: ReferenceCategory) {
    viewModelScope.launch { repository.updateCategory(id, category.label) }
  }

  fun updateFolder(id: Long, folderId: Long?) {
    viewModelScope.launch { repository.updateFolder(id, folderId) }
  }

  fun deleteReference(item: ReferenceItemEntity) {
    viewModelScope.launch {
      if (timerState.value.referenceId == item.id) {
        stopAndResetTimer()
      }
      repository.deleteReference(item)
      if (selectedReferenceId.value == item.id) {
        selectedReferenceId.value = null
      }
      postStatus("Reference removed")
    }
  }

  fun createFolder(name: String, description: String, accent: FolderAccent) {
    viewModelScope.launch {
      val id = repository.createFolder(name, description, accent)
      if (id > 0) {
        postStatus("Collection \"$name\" created")
      }
    }
  }

  fun updateFolderDetails(
    folder: FolderEntity,
    name: String,
    description: String,
    accent: FolderAccent,
  ) {
    viewModelScope.launch {
      repository.updateFolderDetails(folder, name, description, accent)
      postStatus("Collection updated")
    }
  }

  fun deleteFolder(folder: FolderEntity) {
    viewModelScope.launch {
      if (filterState.value.folderFilterId == folder.id) {
        filterState.update { it.copy(folderFilterId = null) }
      }
      repository.deleteFolder(folder.id)
      postStatus("Collection deleted")
    }
  }

  fun togglePracticeTimer(referenceId: Long) {
    val current = timerState.value
    if (current.referenceId == referenceId && current.isRunning) {
      timerJob?.cancel()
      timerState.update { it.copy(isRunning = false) }
    } else {
      val previousRefId = current.referenceId
      val previousSeconds = current.elapsedSeconds
      if (previousRefId != null && previousRefId != referenceId && previousSeconds >= 15) {
        val minutesToLog = ((previousSeconds + 30) / 60).coerceAtLeast(1)
        viewModelScope.launch { repository.addPracticeMinutes(previousRefId, minutesToLog) }
      }
      timerJob?.cancel()
      val initialSeconds = if (previousRefId == referenceId) previousSeconds else 0
      timerState.value =
        TimerState(referenceId = referenceId, isRunning = true, elapsedSeconds = initialSeconds)
      timerJob =
        viewModelScope.launch {
          while (true) {
            delay(1000L)
            timerState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
          }
        }
    }
  }

  fun saveAndResetTimer(referenceId: Long) {
    val current = timerState.value
    if (current.referenceId != referenceId || current.elapsedSeconds == 0) {
      stopAndResetTimer()
      return
    }
    val minutesToLog = ((current.elapsedSeconds + 30) / 60).coerceAtLeast(1)
    stopAndResetTimer()
    viewModelScope.launch {
      repository.addPracticeMinutes(referenceId, minutesToLog)
      val ref = uiState.value.allReferences.find { it.id == referenceId }
      if (ref?.status == PracticeStatus.NOT_STARTED) {
        repository.updateStatus(referenceId, PracticeStatus.IN_PROGRESS)
      }
      postStatus("Logged +$minutesToLog min practice")
    }
  }

  private fun stopAndResetTimer() {
    timerJob?.cancel()
    timerState.value = TimerState()
  }

  fun clearStatusMessage() {
    statusMessage.value = null
  }

  private fun postStatus(message: String) {
    statusMessage.value = message
  }

  // ============================================================
  // LANGUAGE & LOCALIZATION
  // ============================================================

  fun setLanguage(language: Language) {
    viewModelScope.launch { repository.setLanguage(language) }
  }

  suspend fun getLanguage(): Language = repository.getLanguage()

  // ============================================================
  // DIFFICULTY LEVELS
  // ============================================================

  fun setDifficulty(difficulty: DifficultyLevel) {
    viewModelScope.launch { repository.setDifficulty(difficulty) }
  }

  suspend fun getDifficulty(): DifficultyLevel = repository.getDifficulty()

  // ============================================================
  // BRUSH PRESETS
  // ============================================================

  fun applyBrushPreset(preset: BrushPresetEntity) {
    drawingCoordinator.applyBrushPreset(preset)
  }

  fun saveCustomBrushPreset(name: String, category: com.example.data.local.BrushCategory): BrushPresetEntity {
    return drawingCoordinator.saveCustomBrushPreset(name, category)
  }

  fun deleteBrushPreset(id: String) {
    drawingCoordinator.deleteBrushPreset(id)
  }

  // ============================================================
  // COLOR PALETTES
  // ============================================================

  fun setActiveColor(swatch: com.example.data.local.ColorSwatch) {
    drawingCoordinator.setActiveColor(swatch)
  }

  fun setActiveColorFromHex(hex: String) {
    drawingCoordinator.setActiveColorFromHex(hex)
  }

  fun setActiveColorFromRgb(r: Int, g: Int, b: Int, a: Int = 255) {
    drawingCoordinator.setActiveColorFromRgb(r, g, b, a)
  }

  fun setActiveColorFromHsl(h: Float, s: Float, l: Float, a: Int = 255) {
    drawingCoordinator.setActiveColorFromHsl(h, s, l, a)
  }

  fun addColorToPalette(paletteId: String, swatch: com.example.data.local.ColorSwatch) {
    drawingCoordinator.addColorToPalette(paletteId, swatch)
  }

  fun createColorPalette(name: String): com.example.data.local.ColorPalette {
    return drawingCoordinator.createColorPalette(name)
  }

  fun deleteColorPalette(paletteId: String) {
    drawingCoordinator.deleteColorPalette(paletteId)
  }

  fun removeColorFromPalette(paletteId: String, swatchId: String) {
    drawingCoordinator.removeColorFromPalette(paletteId, swatchId)
  }

  fun reorderPaletteSwatches(paletteId: String, swatchIds: List<String>) {
    drawingCoordinator.reorderPaletteSwatches(paletteId, swatchIds)
  }

  // ============================================================
  // CANVAS CONFIG
  // ============================================================

  fun setCanvasPreset(preset: com.example.data.local.CanvasPreset) {
    drawingCoordinator.setCanvasPreset(preset)
  }

  fun setCanvasCustomDimensions(width: Int, height: Int) {
    drawingCoordinator.setCanvasCustomDimensions(width, height)
  }

  fun setCanvasDpi(dpi: Int) {
    drawingCoordinator.setCanvasDpi(dpi)
  }

  fun setCanvasBackground(preset: com.example.data.local.CanvasBackgroundPreset) {
    drawingCoordinator.setCanvasBackground(preset)
  }

  fun saveCanvasConfig() {
    drawingCoordinator.saveCanvasConfig()
  }

  // ============================================================
  // ENHANCED LAYERS
  // ============================================================

  fun addLayer(type: com.example.data.local.DrawingLayerType, name: String? = null) {
    drawingCoordinator.addLayer(type, name)
  }

  fun removeLayer(layerId: String) {
    drawingCoordinator.removeLayer(layerId)
  }

  fun updateLayer(layerId: String, transform: (com.example.data.local.LayerStateV2) -> com.example.data.local.LayerStateV2) {
    drawingCoordinator.updateLayer(layerId, transform)
  }

  fun reorderLayers(layerIds: List<String>) {
    drawingCoordinator.reorderLayers(layerIds)
  }

  fun setLayerBlendMode(layerId: String, mode: com.example.data.local.BlendMode) {
    drawingCoordinator.setLayerBlendMode(layerId, mode)
  }

  // ============================================================
  // REFERENCE IMAGES
  // ============================================================

  fun addReferenceImage(imagePath: String, title: String) {
    drawingCoordinator.addReferenceImage(imagePath, title)
  }

  fun removeReferenceImage(imageId: String) {
    drawingCoordinator.removeReferenceImage(imageId)
  }

  fun updateReferenceImage(imageId: String, transform: (com.example.data.local.ReferenceImageState) -> com.example.data.local.ReferenceImageState) {
    drawingCoordinator.updateReferenceImage(imageId, transform)
  }

  // ============================================================
  // GHOST MODE
  // ============================================================

  fun setGhostModeEnabled(enabled: Boolean) {
    drawingCoordinator.setGhostModeEnabled(enabled)
  }

  fun setGhostReferenceOpacity(opacity: Float) {
    drawingCoordinator.setGhostReferenceOpacity(opacity)
  }

  fun setGhostDrawingOpacity(opacity: Float) {
    drawingCoordinator.setGhostDrawingOpacity(opacity)
  }

  fun setGhostSyncTransforms(sync: Boolean) {
    drawingCoordinator.setGhostSyncTransforms(sync)
  }

  fun setGhostShowDifference(show: Boolean) {
    drawingCoordinator.setGhostShowDifference(show)
  }

  // ============================================================
  // SELECTION TOOLS
  // ============================================================

  fun setSelectionMode(mode: com.example.data.local.SelectionMode) {
    drawingCoordinator.setSelectionMode(mode)
  }

  fun setSelectionBounds(bounds: com.example.data.local.RectF?) {
    drawingCoordinator.setSelectionBounds(bounds)
  }

  fun setSelectionPoints(points: List<com.example.data.local.PointF>) {
    drawingCoordinator.setSelectionPoints(points)
  }

  fun clearSelection() {
    drawingCoordinator.clearSelection()
  }

  // ============================================================
  // SHAPE TOOLS
  // ============================================================

  fun setShapeType(type: com.example.data.local.ShapeType) {
    drawingCoordinator.setShapeType(type)
  }

  fun setShapeStroke(width: Float, color: Long) {
    drawingCoordinator.setShapeStroke(width, color)
  }

  fun setShapeFill(color: Long?) {
    drawingCoordinator.setShapeFill(color)
  }

  // ============================================================
  // RULERS & GUIDES
  // ============================================================

  fun setRulerVisibility(visible: Boolean) {
    drawingCoordinator.setRulerVisibility(visible)
  }

  fun setRulerUnit(unit: com.example.data.local.RulerUnit) {
    drawingCoordinator.setRulerUnit(unit)
  }

  // ============================================================
  // SYMMETRY
  // ============================================================

  fun setSymmetryMode(mode: com.example.data.local.SymmetryMode) {
    drawingCoordinator.setSymmetryMode(mode)
  }

  fun setSymmetryCenter(x: Float, y: Float) {
    drawingCoordinator.setSymmetryCenter(x, y)
  }

  fun setSymmetryAngleOffset(degrees: Float) {
    drawingCoordinator.setSymmetryAngleOffset(degrees)
  }

  fun toggleSymmetry() {
    drawingCoordinator.toggleSymmetry()
  }

  // ============================================================
  // BRUSH HARDNESS
  // ============================================================

  fun setBrushHardness(hardness: Float) {
    drawingCoordinator.setBrushHardness(hardness)
  }

  // ============================================================
  // PRACTICE SESSIONS & ANALYTICS
  // ============================================================

  fun recordPracticeSession(minutes: Int, sessionType: String, referenceId: Long?) {
    drawingCoordinator.recordPracticeSession(minutes, sessionType, referenceId)
  }

  suspend fun getPracticeStreak(): Int = repository.getCurrentStreak()

  suspend fun getTotalPracticeMinutes(startDate: Long, endDate: Long): Int = repository.getTotalPracticeMinutes(startDate, endDate)

  suspend fun getTotalPracticeDays(): Int = repository.getTotalPracticeDays()

  // ============================================================
  // TUTORIAL PROGRESSIVE REVEAL
  // ============================================================

  fun startTutorial(tutorialId: String, stages: List<com.example.data.local.TutorialStage>) {
    drawingCoordinator.startTutorial(tutorialId, stages)
  }

  // ============================================================
  // EXPORT ENHANCEMENTS (placeholder - needs implementation in CanvasExporter)
  // ============================================================

  fun exportDrawingPdf(referenceTitle: String) {
    // TODO: Implement PDF export
    postStatus("PDF export coming soon")
  }

  fun exportDrawingWithLayers(referenceTitle: String) {
    // TODO: Implement layered export (PSD/ZIP)
    postStatus("Layered export coming soon")
  }

  fun exportProjectBackup() {
    // TODO: Implement full project backup as ZIP
    postStatus("Project backup coming soon")
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

  companion object {
    fun factory(
      application: Application,
      visionTutorService: VisionTutorService = FirebaseVisionTutorService(),
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
          StudioViewModel(application, visionTutorService) as T
      }
  }
}
