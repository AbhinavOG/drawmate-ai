package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class BackupResult(
  val filePath: String,
  val uri: Uri,
  val success: Boolean,
  val error: String? = null
)

data class RestoreResult(
  val success: Boolean,
  val error: String? = null,
  val restoredCount: Int = 0
)

object BackupManager {

  suspend fun createFullBackup(
    context: Context,
    repository: StudioRepository,
    imageStorage: LocalImageStorage
  ): BackupResult = withContext(Dispatchers.IO) {
    try {
      val exportDir = File(context.filesDir, "exports")
      if (!exportDir.exists()) exportDir.mkdirs()

      val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
      val backupFile = File(exportDir, "drawmate_backup_$timestamp.zip")

      ZipOutputStream(FileOutputStream(backupFile)).use { zipOut ->
        zipOut.setLevel(9)

        // 1. Export all references
        val references = repository.references.firstOrNull() ?: emptyList()
        addStringEntry(zipOut, "references.json", org.json.JSONArray(references.map { ref ->
          org.json.JSONObject().apply {
            put("id", ref.id)
            put("title", ref.title)
            put("imagePath", ref.imagePath)
            put("category", ref.category)
            put("status", ref.status.name)
            put("folderId", ref.folderId)
            put("isFavorite", ref.isFavorite)
            put("notes", ref.notes)
            put("practiceMinutes", ref.practiceMinutes)
            put("createdAt", ref.createdAt)
            put("updatedAt", ref.updatedAt)
            put("lastPracticedAt", ref.lastPracticedAt ?: 0)
          }
        }).toString())

        // 2. Export all folders
        val folders = repository.folders.firstOrNull() ?: emptyList()
        addStringEntry(zipOut, "folders.json", org.json.JSONArray(folders.map { folder ->
          org.json.JSONObject().apply {
            put("id", folder.id)
            put("name", folder.name)
            put("description", folder.description)
            put("accentName", folder.accentName)
            put("createdAt", folder.createdAt)
          }
        }).toString())

        // 3. Export drawing workspaces (prep config + canvas data)
        val workspaces = references.mapNotNull { ref ->
          repository.workspaceDao.getWorkspace(ref.id)?.let { workspace ->
            org.json.JSONObject().apply {
              put("referenceId", ref.id)
              put("prepConfigJson", workspace.prepConfigJson)
              put("canvasDataJson", workspace.canvasDataJson)
              put("updatedAt", workspace.updatedAt)
            }
          }
        }
        addStringEntry(zipOut, "workspaces.json", org.json.JSONArray(workspaces).toString())

        // 4. Export practice sessions
        val sessions = repository.practiceSessionDao.observeSessionsRange(
          0, System.currentTimeMillis()
        ).firstOrNull() ?: emptyList()
        addStringEntry(zipOut, "practice_sessions.json", org.json.JSONArray(sessions.map { session ->
          org.json.JSONObject().apply {
            put("id", session.id)
            put("date", session.date)
            put("minutes", session.minutes)
            put("referenceId", session.referenceId)
            put("sessionType", session.sessionType)
            put("createdAt", session.createdAt)
          }
        }).toString())

        // 5. Export user settings
        val settings = repository.userSettingDao.observeAllSettings().firstOrNull() ?: emptyList()
        addStringEntry(zipOut, "user_settings.json", org.json.JSONArray(settings.map { setting ->
          org.json.JSONObject().apply {
            put("key", setting.key)
            put("value", setting.value)
            put("updatedAt", setting.updatedAt)
          }
        }).toString())

        // 6. Export reference images (non-drawable only)
        val referenceImages = references.flatMap { ref ->
          if (!ref.imagePath.startsWith(LocalImageStorage.DRAWABLE_PREFIX)) {
            listOf(ref.imagePath)
          } else {
            emptyList()
          }
        }.distinct()

        for (imagePath in referenceImages) {
          val file = File(imagePath)
          if (file.exists()) {
            val entryName = "images/${file.name}"
            ZipEntry(entryName).also { zipOut.putNextEntry(it) }
            FileInputStream(file).use { input ->
              input.copyTo(zipOut)
            }
            zipOut.closeEntry()
          }
        }
      }

      val shareUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        backupFile
      )

      BackupResult(
        filePath = backupFile.absolutePath,
        uri = shareUri,
        success = true
      )
    } catch (e: Exception) {
      BackupResult(
        filePath = "",
        uri = Uri.EMPTY,
        success = false,
        error = "${e.javaClass.simpleName}: ${e.message ?: ""}"
      )
    }
  }

  private fun addStringEntry(zipOut: ZipOutputStream, entryName: String, content: String) {
    val entry = ZipEntry(entryName)
    zipOut.putNextEntry(entry)
    zipOut.write(content.toByteArray())
    zipOut.closeEntry()
  }

  suspend fun restoreFromBackup(
    context: Context,
    uri: Uri,
    repository: StudioRepository,
    imageStorage: LocalImageStorage
  ): RestoreResult = withContext(Dispatchers.IO) {
    try {
      var restoredCount = 0

      // Use a temporary directory for extraction
      val tempDir = File(context.cacheDir, "restore_${System.nanoTime()}").apply { mkdirs() }
      try {
        // Extract ZIP
        val inputStream = context.contentResolver.openInputStream(uri)
        if (inputStream == null) throw IllegalStateException("Cannot open backup URI")

        java.util.zip.ZipInputStream(inputStream).use { zipIn ->
          var entry: ZipEntry? = zipIn.nextEntry
          while (entry != null) {
            val entryName = entry.name
            val outputFile = File(tempDir, entryName)
            outputFile.parentFile?.mkdirs()

            if (!entry.isDirectory) {
              FileOutputStream(outputFile).use { out ->
                zipIn.copyTo(out)
              }
            }

            zipIn.closeEntry()
            entry = zipIn.nextEntry
          }
        }

        // Process extracted files
        restoredCount += restoreReferences(tempDir, repository)
        restoredCount += restoreFolders(tempDir, repository)
        restoreWorkspaces(tempDir, repository)
        restorePracticeSessions(tempDir, repository)
        restoreUserSettings(tempDir, repository)

        // Restore images
        val imagesDir = File(tempDir, "images")
        if (imagesDir.exists()) {
          imagesDir.listFiles()?.forEach { file ->
            val destFile = File(context.getCacheDir(), file.name)
            file.copyTo(destFile)
          }
        }

        RestoreResult(success = true, restoredCount = restoredCount)
      } finally {
        tempDir.deleteRecursively()
      }
    } catch (e: Exception) {
      RestoreResult(success = false, error = "${e.javaClass.simpleName}: ${e.message ?: ""}")
    }
  }

  private suspend fun restoreReferences(tempDir: File, repository: StudioRepository): Int {
    val file = File(tempDir, "references.json")
    if (!file.exists()) return 0
    val content = file.readText()
    val array = org.json.JSONArray(content)
    var count = 0
    for (i in 0 until array.length()) {
      val json = array.getJSONObject(i)
      val entity = com.example.data.local.ReferenceItemEntity(
        id = json.getLong("id"),
        title = json.getString("title"),
        imagePath = json.getString("imagePath"),
        category = json.getString("category"),
        status = com.example.data.local.PracticeStatus.valueOf(json.getString("status")),
        folderId = json.optLong("folderId", 0L).takeIf { it != 0L },
        isFavorite = json.getBoolean("isFavorite"),
        notes = json.getString("notes"),
        practiceMinutes = json.getInt("practiceMinutes"),
        createdAt = json.getLong("createdAt"),
        updatedAt = json.getLong("updatedAt"),
        lastPracticedAt = json.optLong("lastPracticedAt", 0L).takeIf { it != 0L }
      )
      repository.referenceDao.insertReference(entity)
      count++
    }
    return count
  }

  private suspend fun restoreFolders(tempDir: File, repository: StudioRepository): Int {
    val file = File(tempDir, "folders.json")
    if (!file.exists()) return 0
    val content = file.readText()
    val array = org.json.JSONArray(content)
    var count = 0
    for (i in 0 until array.length()) {
      val json = array.getJSONObject(i)
      val entity = com.example.data.local.FolderEntity(
        id = json.getLong("id"),
        name = json.getString("name"),
        description = json.getString("description"),
        accentName = json.getString("accentName"),
        createdAt = json.getLong("createdAt")
      )
      repository.folderDao.insertFolder(entity)
      count++
    }
    return count
  }

  private suspend fun restoreWorkspaces(tempDir: File, repository: StudioRepository) {
    val file = File(tempDir, "workspaces.json")
    if (!file.exists()) return
    val content = file.readText()
    val array = org.json.JSONArray(content)
    for (i in 0 until array.length()) {
      val json = array.getJSONObject(i)
      val workspace = com.example.data.local.DrawingWorkspaceEntity(
        referenceId = json.getLong("referenceId"),
        prepConfigJson = json.getString("prepConfigJson"),
        canvasDataJson = json.getString("canvasDataJson"),
        updatedAt = json.getLong("updatedAt")
      )
      repository.workspaceDao.upsertWorkspace(workspace)
    }
  }

  private suspend fun restorePracticeSessions(tempDir: File, repository: StudioRepository) {
    val file = File(tempDir, "practice_sessions.json")
    if (!file.exists()) return
    val content = file.readText()
    val array = org.json.JSONArray(content)
    for (i in 0 until array.length()) {
      val json = array.getJSONObject(i)
      val session = com.example.data.local.PracticeSessionEntity(
        id = json.getLong("id"),
        date = json.getLong("date"),
        minutes = json.getInt("minutes"),
        referenceId = json.optLong("referenceId", 0L).takeIf { it != 0L },
        sessionType = json.getString("sessionType")
      )
      repository.practiceSessionDao.insertSession(session)
    }
  }

  private suspend fun restoreUserSettings(tempDir: File, repository: StudioRepository) {
    val file = File(tempDir, "user_settings.json")
    if (!file.exists()) return
    val content = file.readText()
    val array = org.json.JSONArray(content)
    for (i in 0 until array.length()) {
      val json = array.getJSONObject(i)
      val setting = com.example.data.local.UserSettingEntity(
        key = json.getString("key"),
        value = json.getString("value"),
        updatedAt = json.getLong("updatedAt")
      )
      repository.userSettingDao.upsertSetting(setting)
    }
  }
}