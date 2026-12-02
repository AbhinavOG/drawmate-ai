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
        imageStorage = imageStorage,
        preferences = prefs,
      )
    viewModelScope.launch { repository.ensureStarterPackSeeded() }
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

  val uiState: StateFlow<StudioUiState> =
    combine(
        repository.references,
        repository.folders,
        repository.prefs,
        filterState,
        selectedReferenceId,
        transientUiFlow,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val references = values[0] as List<ReferenceItemEntity>
        @Suppress("UNCHECKED_CAST")
        val folders = values[1] as List<FolderEntity>
        val prefs = values[2] as StudioPrefsState
        val filters = values[3] as FilterState
        val selId = values[4] as Long?
        @Suppress("UNCHECKED_CAST")
        val transient =
          values[5]
            as
            Triple<
              Quad<MobileTab, Boolean, StudyToolsState, TimerState>,
              Quad<List<Uri>, Boolean, Boolean, String?>,
              DrawingUiState,
            >

        val filtered = applyFiltersAndSort(references, filters, prefs.sortOption)
        val favoriteFiltered =
          applyFiltersAndSort(
            items = references,
            filters = filters.copy(favoritesOnly = true, folderFilterId = null),
            sortOption = prefs.sortOption,
          )
        val countsByFolder =
          references.mapNotNull { it.folderId }.groupingBy { it }.eachCount()

        val selected =
          references.find { it.id == selId }
            ?: filtered.firstOrNull()
            ?: references.firstOrNull()

        val stats =
          StudioStats(
            totalCount = references.size,
            favoritesCount = references.count { it.isFavorite },
            notStartedCount = references.count { it.status == PracticeStatus.NOT_STARTED },
            inProgressCount = references.count { it.status == PracticeStatus.IN_PROGRESS },
            completedCount = references.count { it.status == PracticeStatus.COMPLETED },
            totalPracticeMinutes = references.sumOf { it.practiceMinutes },
          )

        StudioUiState(
          isLoading = false,
          allReferences = references,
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
          drawing = transient.third,
        )
      }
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
