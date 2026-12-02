package com.example.data.local

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class StudioRepository(
  private val folderDao: FolderDao,
  private val referenceDao: ReferenceDao,
  private val workspaceDao: DrawingWorkspaceDao,
  private val imageStorage: LocalImageStorage,
  private val preferences: StudioPreferences,
) {
  private val seedMutex = Mutex()

  val folders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()
  val references: Flow<List<ReferenceItemEntity>> = referenceDao.observeAllReferences()
  val prefs: Flow<StudioPrefsState> = preferences.prefsFlow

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
}
