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

  private data class TransientUiData(
    val mobileTab: MobileTab,
    val isFullscreenStudy: Boolean,
    val studyTools: StudyToolsState,
    val timerState: TimerState,
    val pendingImportUris: List<Uri>,
    val isImporting: Boolean,
    val showImportSourceSheet: Boolean,
    val statusMessage: String?,
    val drawing: DrawingUiState,
  )

  private data class TabUiState(
    val mobileTab: MobileTab,
    val isFullscreenStudy: Boolean,
    val studyTools: StudyToolsState,
    val timerState: TimerState,
  )

  private data class ImportUiState(
    val pendingImportUris: List<Uri>,
    val isImporting: Boolean,
    val showImportSourceSheet: Boolean,
    val statusMessage: String?,
  )

  private val transientUiFlow =
    combine(
      combine(mobileTab, isFullscreenStudy, studyTools, timerState) { tab, full, tools, timer ->
        TabUiState(tab, full, tools, timer)
      },
      combine(pendingImportUris, isImporting, showImportSourceSheet, statusMessage) {
        pending, importing, sheet, msg ->
        ImportUiState(pending, importing, sheet, msg)
      },
      drawingCoordinator.state,
    ) { tab, importState, drawing ->
      TransientUiData(
        mobileTab = tab.mobileTab,
        isFullscreenStudy = tab.isFullscreenStudy,
        studyTools = tab.studyTools,
        timerState = tab.timerState,
        pendingImportUris = importState.pendingImportUris,
        isImporting = importState.isImporting,
        showImportSourceSheet = importState.showImportSourceSheet,
        statusMessage = importState.statusMessage,
        drawing = drawing,
      )
    }

  private val baseUiState =
    combine(
      repository.references,
      repository.folders,
      repository.prefs,
      filterState,
      selectedReferenceId,
    ) { refs, folders, prefs, filters, selId ->
      val filtered = applyFiltersAndSort(refs, filters, prefs.sortOption)
      val favoriteFiltered =
        applyFiltersAndSort(
          items = refs,
          filters = filters.copy(favoritesOnly = true, folderFilterId = null),
          sortOption = prefs.sortOption,
        )
      val countsByFolder =
        refs.mapNotNull { it.folderId }.groupingBy { it }.eachCount()
      val selected =
        refs.find { it.id == selId }
          ?: filtered.firstOrNull()
          ?: refs.firstOrNull()
      val stats =
        StudioStats(
          totalCount = refs.size,
          favoritesCount = refs.count { it.isFavorite },
          notStartedCount = refs.count { it.status == PracticeStatus.NOT_STARTED },
          inProgressCount = refs.count { it.status == PracticeStatus.IN_PROGRESS },
          completedCount = refs.count { it.status == PracticeStatus.COMPLETED },
          totalPracticeMinutes = refs.sumOf { it.practiceMinutes.toInt() },
        )
      StudioUiState(
        isLoading = false,
        allReferences = refs,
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
        stats = stats,
      )
    }

  val uiState: StateFlow<StudioUiState> =
    combine(baseUiState, transientUiFlow) { base, transient ->
      base.copy(
        mobileTab = transient.mobileTab,
        isFullscreenStudy = transient.isFullscreenStudy,
        studyTools = transient.studyTools,
        timerState = transient.timerState,
        pendingImportUris = transient.pendingImportUris,
        isImporting = transient.isImporting,
        showImportSourceSheet = transient.showImportSourceSheet,
        statusMessage = transient.statusMessage,
        drawing = transient.drawing.copy(),
      )
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = StudioUiState(),
    )

  private fun applyFiltersAndSort(
    items: List<ReferenceItemEntity>,
    filters: FilterState,
    sortOption: SortOption,
  ): List<ReferenceItemEntity> {
    var result = items
    if (filters.searchQuery.isNotBlank()) {
      result = result.filter { it.title.contains(filters.searchQuery, ignoreCase = true) }
    }
    filters.categoryFilter?.let { cat -> result = result.filter { it.category == cat.label } }
    filters.statusFilter?.let { status -> result = result.filter { it.status == status } }
    filters.folderFilterId?.let { folderId -> result = result.filter { it.folderId == folderId } }
    if (filters.favoritesOnly) {
      result = result.filter { it.isFavorite }
    }
    return when (sortOption) {
      SortOption.NEWEST -> result.sortedByDescending { it.id }
      SortOption.OLDEST -> result.sortedBy { it.id }
      SortOption.TITLE_ASC -> result.sortedBy { it.title }
      SortOption.RECENTLY_PRACTICED -> result.sortedByDescending { it.lastPracticedAt ?: 0L }
      SortOption.STATUS -> result.sortedBy { it.status.toString() }
    }
  }

  private fun postStatus(message: String?) {
    statusMessage.value = message
  }

  fun setMobileTab(tab: MobileTab) {
    mobileTab.value = tab
  }

  fun setFullscreenStudy(isFullscreen: Boolean) {
    isFullscreenStudy.value = isFullscreen
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      repository.setThemeMode(mode)
    }
  }

  fun cycleThemeMode() {
    val current = uiState.value.themeMode
    val next =
      when (current) {
        ThemeMode.SYSTEM -> ThemeMode.LIGHT
        ThemeMode.LIGHT -> ThemeMode.DARK
        ThemeMode.DARK -> ThemeMode.SYSTEM
      }
    setThemeMode(next)
  }

  fun toggleViewMode() {
    val current = uiState.value.viewMode
    val next = if (current == GalleryViewMode.GRID) GalleryViewMode.LIST else GalleryViewMode.GRID
    viewModelScope.launch {
      repository.setViewMode(next)
    }
  }

  fun setSortOption(sortOption: SortOption) {
    viewModelScope.launch {
      repository.setSortOption(sortOption)
    }
  }

  fun updatePanelRatios(leftRatio: Float, rightRatio: Float) {
    viewModelScope.launch {
      repository.setPanelRatios(leftRatio, rightRatio)
    }
  }

  fun setSearchQuery(query: String) {
    filterState.update { it.copy(searchQuery = query) }
  }

  fun setCategoryFilter(category: ReferenceCategory?) {
    filterState.update { it.copy(categoryFilter = category) }
  }

  fun setStatusFilter(status: PracticeStatus?) {
    filterState.update { it.copy(statusFilter = status) }
  }

  fun toggleFavoritesOnlyFilter() {
    filterState.update { it.copy(favoritesOnly = !it.favoritesOnly) }
  }

  fun clearAllFilters() {
    filterState.update { FilterState() }
  }

  fun selectAllReferencesFilter() {
    filterState.update {
      it.copy(
        searchQuery = "",
        categoryFilter = null,
        statusFilter = null,
        folderFilterId = null,
        favoritesOnly = false,
      )
    }
  }

  fun selectFavoritesLibrary() {
    filterState.update {
      it.copy(
        favoritesOnly = true,
        folderFilterId = null,
      )
    }
  }

  fun setFolderFilter(folderId: Long?) {
    filterState.update { it.copy(folderFilterId = folderId) }
  }

  fun openFolderInGallery(folderId: Long) {
    filterState.update {
      it.copy(
        folderFilterId = folderId,
        searchQuery = "",
        categoryFilter = null,
        statusFilter = null,
        favoritesOnly = false,
      )
    }
    setMobileTab(MobileTab.GALLERY)
  }

  fun selectReference(id: Long, openStudioOnMobile: Boolean = false) {
    selectedReferenceId.value = id
    val item = uiState.value.allReferences.find { it.id == id }
    drawingCoordinator.onSelectedReferenceChanged(item)
    if (openStudioOnMobile) {
      mobileTab.value = MobileTab.STUDIO
    }
  }

  fun toggleFavorite(reference: ReferenceItemEntity) {
    viewModelScope.launch {
      repository.toggleFavorite(reference)
    }
  }

  fun toggleFavorite(id: Long) {
    val item = uiState.value.allReferences.find { it.id == id } ?: return
    toggleFavorite(item)
  }

  fun updateStatus(id: Long, status: PracticeStatus) {
    viewModelScope.launch {
      repository.updateStatus(id, status)
    }
  }

  fun updateTitle(id: Long, title: String) {
    viewModelScope.launch {
      repository.updateTitle(id, title)
    }
  }

  fun updateCategory(id: Long, category: ReferenceCategory) {
    viewModelScope.launch {
      repository.updateCategory(id, category.label)
    }
  }

  fun updateFolder(id: Long, folderId: Long?) {
    viewModelScope.launch {
      repository.updateFolder(id, folderId)
    }
  }

  fun updateNotes(id: Long, notes: String) {
    viewModelScope.launch {
      repository.updateNotes(id, notes)
    }
  }

  fun deleteReference(reference: ReferenceItemEntity) {
    viewModelScope.launch {
      repository.deleteReference(reference)
      postStatus("Reference deleted")
    }
  }

  fun createFolder(name: String, description: String?, accent: FolderAccent) {
    viewModelScope.launch {
      repository.createFolder(name, description ?: "", accent)
      postStatus("Collection created")
    }
  }

  fun updateFolderDetails(
    folder: FolderEntity,
    name: String,
    description: String?,
    accent: FolderAccent,
  ) {
    viewModelScope.launch {
      repository.updateFolderDetails(folder, name, description ?: "", accent)
      postStatus("Collection updated")
    }
  }

  fun deleteFolder(folder: FolderEntity) {
    viewModelScope.launch {
      repository.deleteFolder(folder.id)
      postStatus("Collection deleted")
    }
  }

  fun cycleGridOverlay() {
    studyTools.update { current ->
      val nextMode =
        when (current.gridMode) {
          GridOverlayMode.NONE -> GridOverlayMode.THIRDS
          GridOverlayMode.THIRDS -> GridOverlayMode.GRID_4X4
          GridOverlayMode.GRID_4X4 -> GridOverlayMode.CROSSHAIR
          GridOverlayMode.CROSSHAIR -> GridOverlayMode.NONE
        }
      current.copy(gridMode = nextMode)
    }
  }

  fun toggleGrayscale() {
    studyTools.update { it.copy(isGrayscale = !it.isGrayscale) }
  }

  fun toggleFlipHorizontal() {
    studyTools.update { it.copy(isFlippedHorizontally = !it.isFlippedHorizontally) }
  }

  fun togglePracticeTimer() {
    val currentTimer = timerState.value
    if (currentTimer.isRunning) {
      timerJob?.cancel()
      timerJob = null
      timerState.update { it.copy(isRunning = false) }
    } else {
      val selectedId = uiState.value.selectedReference?.id ?: return
      timerState.update { it.copy(referenceId = selectedId, isRunning = true) }
      timerJob?.cancel()
      timerJob =
        viewModelScope.launch {
          while (true) {
            delay(1000L)
            timerState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
          }
        }
    }
  }

  fun togglePracticeTimer(referenceId: Long) {
    togglePracticeTimer()
  }

  fun saveAndResetTimer() {
    val currentTimer = timerState.value
    val seconds = currentTimer.elapsedSeconds
    val refId = currentTimer.referenceId ?: uiState.value.selectedReference?.id
    timerJob?.cancel()
    timerJob = null
    timerState.value = TimerState()
    if (seconds >= 60 && refId != null) {
      val minutes = seconds / 60
      viewModelScope.launch {
        repository.addPracticeMinutes(refId, minutes)
        postStatus("Logged $minutes min practice session")
      }
    }
  }

  fun saveAndResetTimer(referenceId: Long) {
    saveAndResetTimer()
  }

  fun openImportSourceSheet(show: Boolean) {
    showImportSourceSheet.value = show
  }

  fun onPhotosPicked(uris: List<Uri>) {
    showImportSourceSheet.value = false
    pendingImportUris.value = uris
  }

  fun prepareCameraCapture(): Uri {
    showImportSourceSheet.value = false
    val (uri, file) = repository.createTempCameraUri()
    pendingCameraUri = uri
    tempCameraFile = file
    return uri
  }

  fun onCameraCaptureResult(success: Boolean) {
    if (success && pendingCameraUri != null) {
      pendingImportUris.value = listOf(pendingCameraUri!!)
    } else {
      cleanupCameraTemp()
    }
  }

  fun onCameraLaunchFailed() {
    cleanupCameraTemp()
    postStatus("Could not launch camera")
  }

  private fun cleanupCameraTemp() {
    repository.cleanupTempCameraFile(tempCameraFile)
    tempCameraFile = null
    pendingCameraUri = null
  }

  fun cancelPendingImport() {
    pendingImportUris.value = emptyList()
    cleanupCameraTemp()
  }

  fun confirmImport(
    title: String = "Untitled Reference",
    category: ReferenceCategory = ReferenceCategory.SKETCH,
    folderId: Long? = filterState.value.folderFilterId,
    status: PracticeStatus = PracticeStatus.NOT_STARTED,
    notes: String = "",
  ) {
    val uris = pendingImportUris.value
    if (uris.isEmpty()) return
    isImporting.value = true
    viewModelScope.launch {
      val importedIds =
        repository.importReferences(
          uris = uris,
          baseTitle = title,
          category = category,
          folderId = folderId,
          status = status,
          notes = notes,
        )
      isImporting.value = false
      pendingImportUris.value = emptyList()
      cleanupCameraTemp()
      if (importedIds.isNotEmpty()) {
        selectReference(importedIds.first(), openStudioOnMobile = false)
        postStatus("Imported ${importedIds.size} image(s)")
      } else {
        postStatus("Failed to import images")
      }
    }
  }

  fun postUserNotice(message: String) {
    postStatus(message)
  }

  fun clearStatusMessage() {
    statusMessage.value = null
  }

  fun applyBrushPreset(preset: BrushPresetEntity) {
    drawingCoordinator.applyBrushPreset(preset)
  }

  fun saveCustomBrushPreset(
    name: String,
    category: com.example.data.local.BrushCategory,
  ): BrushPresetEntity {
    return drawingCoordinator.saveCustomBrushPreset(name, category)
  }

  fun deleteBrushPreset(id: String) {
    drawingCoordinator.deleteBrushPreset(id)
  }

  fun setActiveColor(swatch: ColorSwatch) {
    drawingCoordinator.setActiveColor(swatch)
  }

  fun addColorToPalette(paletteId: String, swatch: ColorSwatch) {
    drawingCoordinator.addColorToPalette(paletteId, swatch)
  }

  fun createColorPalette(name: String): ColorPalette {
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
}