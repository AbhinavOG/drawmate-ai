package com.example.data.local

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class StudioRepository(
  val folderDao: FolderDao,
  val referenceDao: ReferenceDao,
  val workspaceDao: DrawingWorkspaceDao,
  val brushPresetDao: BrushPresetDao,
  val colorPaletteDao: ColorPaletteDao,
  val colorSwatchDao: ColorSwatchDao,
  val canvasConfigDao: CanvasConfigDao,
  val layerStateDaoV2: LayerStateDaoV2,
  val referenceImageDao: ReferenceImageDao,
  val tutorialProgressDao: TutorialProgressDao,
  val practiceSessionDao: PracticeSessionDao,
  val userSettingDao: UserSettingDao,
  val imageStorage: LocalImageStorage,
  val preferences: StudioPreferences,
) {
  private val seedMutex = Mutex()

  val folders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()
  val references: Flow<List<ReferenceItemEntity>> = referenceDao.observeAllReferences()
  val prefs: Flow<StudioPrefsState> = preferences.prefsFlow

  // New flows
  val brushPresets: Flow<List<BrushPresetEntity>> = brushPresetDao.observeAllPresets()
  val customBrushPresets: Flow<List<BrushPresetEntity>> = brushPresetDao.observeCustomPresets()
  val colorPalettes: Flow<List<ColorPaletteEntity>> = colorPaletteDao.observeAllPalettes()
  val practiceSessions: Flow<List<PracticeSessionEntity>> = practiceSessionDao.observeSessionsRange(
    getStartOfYear(), System.currentTimeMillis()
  )

  suspend fun ensureStarterPackSeeded() {
    seedMutex.withLock {
      if (preferences.isStarterPackSeeded()) return
      if (referenceDao.countReferences() == 0 && folderDao.countFolders() == 0) {
        val now = System.currentTimeMillis()
        val figureFolderId =
          folderDao.insertFolder(
            FolderEntity(
              name = "Figure & Portrait",
              description = "Head planes, Rembrandt lighting, and hand structure",
              accentName = FolderAccent.TERRACOTTA.name,
              createdAt = now - 300_000L,
            )
          )
        val atelierFolderId =
          folderDao.insertFolder(
            FolderEntity(
              name = "Atelier Value Studies",
              description = "Still life forms, cast shadows, and perspective arches",
              accentName = FolderAccent.VIRIDIAN.name,
              createdAt = now - 200_000L,
            )
          )

        val starterItems =
          listOf(
            ReferenceItemEntity(
              title = "Rembrandt Three-Quarter Portrait",
              imagePath = "${LocalImageStorage.DRAWABLE_PREFIX}img_ref_portrait",
              category = ReferenceCategory.PORTRAIT.label,
              status = PracticeStatus.IN_PROGRESS,
              folderId = figureFolderId,
              isFavorite = true,
              notes =
                "Block in the cranial sphere first. Keep the cheek shadow shape unified before rendering the eye socket.",
              practiceMinutes = 25,
              createdAt = now - 180_000L,
              updatedAt = now - 60_000L,
              lastPracticedAt = now - 60_000L,
            ),
            ReferenceItemEntity(
              title = "Terracotta Pitcher & Pears",
              imagePath = "${LocalImageStorage.DRAWABLE_PREFIX}img_ref_still_life",
              category = ReferenceCategory.STILL_LIFE.label,
              status = PracticeStatus.NOT_STARTED,
              folderId = atelierFolderId,
              isFavorite = false,
              notes =
                "Check ellipse symmetry on the pitcher rim. Compare reflected light inside the cast shadow.",
              practiceMinutes = 0,
              createdAt = now - 150_000L,
              updatedAt = now - 150_000L,
            ),
            ReferenceItemEntity(
              title = "Resting Hands Planar Study",
              imagePath = "${LocalImageStorage.DRAWABLE_PREFIX}img_ref_hands",
              category = ReferenceCategory.ANATOMY.label,
              status = PracticeStatus.COMPLETED,
              folderId = figureFolderId,
              isFavorite = true,
              notes =
                "Group the fingers into simple wedge planes. Note the wrist step-down and thumb box.",
              practiceMinutes = 45,
              createdAt = now - 120_000L,
              updatedAt = now - 30_000L,
              lastPracticedAt = now - 30_000L,
            ),
            ReferenceItemEntity(
              title = "Sunlit Colonnade Perspective",
              imagePath = "${LocalImageStorage.DRAWABLE_PREFIX}img_ref_architecture",
              category = ReferenceCategory.ARCHITECTURE.label,
              status = PracticeStatus.NOT_STARTED,
              folderId = atelierFolderId,
              isFavorite = false,
              notes =
                "Establish the eye-level horizon line through the column bases and verify arch foreshortening.",
              practiceMinutes = 0,
              createdAt = now - 90_000L,
              updatedAt = now - 90_000L,
            ),
          )
        referenceDao.insertReferences(starterItems)
      }
      preferences.markStarterPackSeeded()
    }
  }

  // Initialize default brush presets and color palettes
  suspend fun ensureDefaultsSeeded() {
    // Seed brush presets if empty
    val existingPresets = brushPresetDao.observeAllPresets().take(1).firstOrNull() ?: emptyList()
    if (existingPresets.isEmpty()) {
      val defaultPresets = DefaultBrushPresets.presets.map { preset ->
        BrushPresetEntity(
          id = preset.id,
          name = preset.name,
          toolName = preset.tool.name,
          sizeDp = preset.sizeDp,
          opacity = preset.opacity,
          hardness = preset.hardness,
          texture = preset.texture,
          colorArgb = preset.colorArgb,
          categoryName = preset.category.name,
          isCustom = preset.isCustom,
          createdAt = preset.createdAt,
        )
      }
      brushPresetDao.upsertPresets(defaultPresets)
    }

    // Seed color palettes if empty
    val existingPalettes = colorPaletteDao.observeAllPalettes().take(1).firstOrNull() ?: emptyList()
    if (existingPalettes.isEmpty()) {
      val defaultPalettes = DefaultColorPalettes.allDefault
      colorPaletteDao.upsertPalette(ColorPaletteEntity(
        id = defaultPalettes[0].id,
        name = defaultPalettes[0].name,
        isDefault = defaultPalettes[0].isDefault,
        createdAt = defaultPalettes[0].createdAt,
        updatedAt = defaultPalettes[0].updatedAt,
      ))
      colorPaletteDao.upsertPalette(ColorPaletteEntity(
        id = defaultPalettes[1].id,
        name = defaultPalettes[1].name,
        isDefault = defaultPalettes[1].isDefault,
        createdAt = defaultPalettes[1].createdAt,
        updatedAt = defaultPalettes[1].updatedAt,
      ))
      colorPaletteDao.upsertPalette(ColorPaletteEntity(
        id = defaultPalettes[2].id,
        name = defaultPalettes[2].name,
        isDefault = defaultPalettes[2].isDefault,
        createdAt = defaultPalettes[2].createdAt,
        updatedAt = defaultPalettes[2].updatedAt,
      ))
      colorPaletteDao.upsertPalette(ColorPaletteEntity(
        id = defaultPalettes[3].id,
        name = defaultPalettes[3].name,
        isDefault = defaultPalettes[3].isDefault,
        createdAt = defaultPalettes[3].createdAt,
        updatedAt = defaultPalettes[3].updatedAt,
      ))

      // Seed swatches
      val allSwatches = defaultPalettes.flatMap { palette ->
        palette.swatches.map { swatch ->
          ColorSwatchEntity(
            id = swatch.id,
            name = swatch.name,
            colorArgb = swatch.colorArgb,
            paletteId = swatch.paletteId!!,
            order = swatch.order,
            createdAt = swatch.createdAt,
          )
        }
      }
      colorSwatchDao.upsertSwatches(allSwatches)
    }
  }

  fun createTempCameraUri() = imageStorage.createTempCameraUri()

  fun cleanupTempCameraFile(file: java.io.File?) = imageStorage.deleteTempFile(file)

  suspend fun importReferences(
    uris: List<Uri>,
    baseTitle: String,
    category: ReferenceCategory,
    folderId: Long?,
    status: PracticeStatus,
    notes: String,
  ): List<Long> {
    val now = System.currentTimeMillis()
    val insertedIds = mutableListOf<Long>()
    uris.forEachIndexed { index, uri ->
      val savedPath = imageStorage.saveUriToLocalStudio(uri) ?: return@forEachIndexed
      val itemTitle =
        if (uris.size == 1) {
          baseTitle.ifBlank { "Studio Study" }
        } else {
          val prefix = baseTitle.ifBlank { "Studio Study" }
          "$prefix #${index + 1}"
        }
      val id =
        referenceDao.insertReference(
          ReferenceItemEntity(
            title = itemTitle,
            imagePath = savedPath,
            category = category.label,
            status = status,
            folderId = folderId,
            isFavorite = false,
            notes = notes,
            practiceMinutes = 0,
            createdAt = now + index,
            updatedAt = now + index,
            lastPracticedAt = if (status == PracticeStatus.NOT_STARTED) null else now + index,
          )
        )
      insertedIds.add(id)
    }
    return insertedIds
  }

  suspend fun toggleFavorite(item: ReferenceItemEntity) {
    referenceDao.setFavorite(
      id = item.id,
      isFavorite = !item.isFavorite,
      updatedAt = System.currentTimeMillis(),
    )
  }

  suspend fun updateStatus(id: Long, status: PracticeStatus) {
    val now = System.currentTimeMillis()
    val practicedAt = if (status == PracticeStatus.NOT_STARTED) null else now
    referenceDao.updateStatus(id = id, status = status, updatedAt = now, practicedAt = practicedAt)
  }

  suspend fun updateNotes(id: Long, notes: String) {
    referenceDao.updateNotes(id = id, notes = notes, updatedAt = System.currentTimeMillis())
  }

  suspend fun updateFolder(id: Long, folderId: Long?) {
    referenceDao.updateFolder(id = id, folderId = folderId, updatedAt = System.currentTimeMillis())
  }

  suspend fun updateCategory(id: Long, category: String) {
    referenceDao.updateCategory(id = id, category = category, updatedAt = System.currentTimeMillis())
  }

  suspend fun updateTitle(id: Long, title: String) {
    val clean = title.trim()
    if (clean.isNotEmpty()) {
      referenceDao.updateTitle(id = id, title = clean, updatedAt = System.currentTimeMillis())
    }
  }

  suspend fun addPracticeMinutes(id: Long, minutes: Int) {
    if (minutes > 0) {
      referenceDao.addPracticeMinutes(id = id, minutesToAdd = minutes, practicedAt = System.currentTimeMillis())
    }
  }

  suspend fun deleteReference(item: ReferenceItemEntity) {
    referenceDao.deleteReferenceById(item.id)
    imageStorage.deleteLocalFileIfOwned(item.imagePath)
  }

  suspend fun createFolder(name: String, description: String, accent: FolderAccent): Long {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return -1L
    return folderDao.insertFolder(
      FolderEntity(
        name = cleanName,
        description = description.trim(),
        accentName = accent.name,
        createdAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun updateFolderDetails(folder: FolderEntity, name: String, description: String, accent: FolderAccent) {
    val cleanName = name.trim()
    if (cleanName.isNotEmpty()) {
      folderDao.updateFolder(
        folder.copy(name = cleanName, description = description.trim(), accentName = accent.name)
      )
    }
  }

  suspend fun deleteFolder(folderId: Long) {
    folderDao.deleteFolderById(folderId)
  }

  suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

  suspend fun setViewMode(mode: GalleryViewMode) = preferences.setViewMode(mode)

  suspend fun setSortOption(option: SortOption) = preferences.setSortOption(option)

  suspend fun setPanelRatios(leftRatio: Float, rightRatio: Float) =
    preferences.setPanelRatios(leftRatio, rightRatio)

  suspend fun loadWorkspace(referenceId: Long): Pair<ImagePrepConfig, DrawingProjectData> {
    val existing = workspaceDao.getWorkspace(referenceId)
    val prep = DrawingJsonCodec.decodePrepConfig(existing?.prepConfigJson)
    val project = DrawingJsonCodec.decodeProject(referenceId, existing?.canvasDataJson)
    return prep to project
  }

  suspend fun saveImagePrep(referenceId: Long, prep: ImagePrepConfig) {
    val existing = workspaceDao.getWorkspace(referenceId)
    val now = System.currentTimeMillis()
    workspaceDao.upsertWorkspace(
      DrawingWorkspaceEntity(
        referenceId = referenceId,
        prepConfigJson = DrawingJsonCodec.encodePrepConfig(prep),
        canvasDataJson = existing?.canvasDataJson ?: "",
        updatedAt = now,
      )
    )
  }

  suspend fun saveDrawingProject(project: DrawingProjectData) {
    val existing = workspaceDao.getWorkspace(project.referenceId)
    val now = System.currentTimeMillis()
    workspaceDao.upsertWorkspace(
      DrawingWorkspaceEntity(
        referenceId = project.referenceId,
        prepConfigJson = existing?.prepConfigJson ?: "",
        canvasDataJson = DrawingJsonCodec.encodeProject(project.copy(updatedAt = now)),
        updatedAt = now,
      )
    )
  }

  // ============================================================
  // BRUSH PRESETS
  // ============================================================

  suspend fun saveBrushPreset(preset: BrushPresetEntity) {
    brushPresetDao.upsertPreset(preset)
  }

  suspend fun deleteBrushPreset(id: String) {
    brushPresetDao.deletePreset(id)
  }

  suspend fun saveColorPalette(palette: ColorPaletteEntity) {
    colorPaletteDao.upsertPalette(palette)
  }

  suspend fun deleteColorPalette(id: String) {
    colorPaletteDao.deletePalette(id)
  }

  suspend fun saveColorSwatch(swatch: ColorSwatchEntity) {
    colorSwatchDao.upsertSwatch(swatch)
  }

  suspend fun saveColorSwatches(swatches: List<ColorSwatchEntity>) {
    colorSwatchDao.upsertSwatches(swatches)
  }

  suspend fun deleteColorSwatch(id: String) {
    colorSwatchDao.deleteSwatch(id)
  }

  suspend fun reorderColorSwatches(paletteId: String, swatchIds: List<String>) {
    swatchIds.forEachIndexed { index, id ->
      colorSwatchDao.updateSwatchOrder(id, index)
    }
  }

  // ============================================================
  // CANVAS CONFIG
  // ============================================================

  suspend fun saveCanvasConfig(config: CanvasConfigEntity) {
    canvasConfigDao.upsertConfig(config)
  }

  suspend fun getCanvasConfig(referenceId: Long): CanvasConfigEntity? {
    return canvasConfigDao.getConfig(referenceId)
  }

  suspend fun deleteCanvasConfig(referenceId: Long) {
    canvasConfigDao.deleteConfig(referenceId)
  }

  // ============================================================
  // LAYER STATES V2
  // ============================================================

  suspend fun saveLayerState(layer: LayerStateEntity) {
    layerStateDaoV2.upsertLayer(layer)
  }

  suspend fun saveLayerStates(layers: List<LayerStateEntity>) {
    layerStateDaoV2.upsertLayers(layers)
  }

  suspend fun deleteLayerState(referenceId: Long, layerId: String) {
    layerStateDaoV2.deleteLayer(referenceId, layerId)
  }

  suspend fun deleteAllLayerStates(referenceId: Long) {
    layerStateDaoV2.deleteAllLayers(referenceId)
  }

  // ============================================================
  // REFERENCE IMAGES
  // ============================================================

  suspend fun saveReferenceImage(image: ReferenceImageEntity) {
    referenceImageDao.upsertImage(image)
  }

  suspend fun saveReferenceImages(images: List<ReferenceImageEntity>) {
    referenceImageDao.upsertImages(images)
  }

  suspend fun deleteReferenceImage(id: String) {
    referenceImageDao.deleteImage(id)
  }

  suspend fun deleteAllReferenceImages(referenceId: Long) {
    referenceImageDao.deleteAllImages(referenceId)
  }

  // ============================================================
  // TUTORIAL PROGRESS
  // ============================================================

  suspend fun saveTutorialProgress(progress: TutorialProgressEntity) {
    tutorialProgressDao.upsertProgress(progress)
  }

  suspend fun getTutorialProgress(tutorialId: String): TutorialProgressEntity? {
    return tutorialProgressDao.getProgress(tutorialId)
  }

  // ============================================================
  // PRACTICE SESSIONS & ANALYTICS
  // ============================================================

  suspend fun recordPracticeSession(session: PracticeSessionEntity) {
    practiceSessionDao.insertSession(session)
  }

  suspend fun getTotalPracticeMinutes(startDate: Long, endDate: Long): Int {
    return practiceSessionDao.getTotalMinutes(startDate, endDate) ?: 0
  }

  suspend fun getTotalPracticeDays(): Int {
    return practiceSessionDao.getTotalDays()
  }

  suspend fun getLastPracticeDate(): Long? {
    return practiceSessionDao.getLastSessionDate()
  }

  suspend fun getCurrentStreak(): Int {
    val lastDate = getLastPracticeDate() ?: return 0
    val today = getStartOfDay(System.currentTimeMillis())
    val yesterday = today - 86400000

    if (lastDate != today && lastDate != yesterday) return 0

    var streak = 0
    var checkDate = if (lastDate == today) today else yesterday

    while (true) {
      val hasSession = practiceSessionDao.observeSessions(checkDate).take(1).firstOrNull()?.isNotEmpty() == true
      if (!hasSession) break
      streak++
      checkDate -= 86400000
    }
    return streak
  }

  // ============================================================
  // USER SETTINGS
  // ============================================================

  suspend fun getUserSetting(key: String, defaultValue: String = ""): String {
    return userSettingDao.getSetting(key)?.value ?: defaultValue
  }

  suspend fun setUserSetting(key: String, value: String) {
    userSettingDao.upsertSetting(UserSettingEntity(key = key, value = value))
  }

  // Language setting
  suspend fun getLanguage(): Language {
    return Language.valueOf(getUserSetting("language", Language.ENGLISH.name))
  }

  suspend fun setLanguage(language: Language) {
    setUserSetting("language", language.name)
  }

  // Difficulty setting
  suspend fun getDifficulty(): DifficultyLevel {
    return DifficultyLevel.valueOf(getUserSetting("difficulty", DifficultyLevel.INTERMEDIATE.name))
  }

  suspend fun setDifficulty(difficulty: DifficultyLevel) {
    setUserSetting("difficulty", difficulty.name)
  }

  // ============================================================
  // HELPERS
  // ============================================================

  private fun getStartOfDay(timestamp: Long): Long {
    val calendar = java.util.Calendar.getInstance()
    calendar.timeInMillis = timestamp
    calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
    calendar.set(java.util.Calendar.MINUTE, 0)
    calendar.set(java.util.Calendar.SECOND, 0)
    calendar.set(java.util.Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
  }

  private fun getStartOfYear(): Long {
    val calendar = java.util.Calendar.getInstance()
    calendar.set(java.util.Calendar.MONTH, 0)
    calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
    calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
    calendar.set(java.util.Calendar.MINUTE, 0)
    calendar.set(java.util.Calendar.SECOND, 0)
    calendar.set(java.util.Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
  }
}
