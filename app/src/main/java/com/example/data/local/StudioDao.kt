package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
  @Query("SELECT * FROM folders ORDER BY createdAt ASC")
  fun observeAllFolders(): Flow<List<FolderEntity>>

  @Query("SELECT COUNT(*) FROM folders")
  suspend fun countFolders(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFolder(folder: FolderEntity): Long

  @Update
  suspend fun updateFolder(folder: FolderEntity)

  @Query("DELETE FROM folders WHERE id = :folderId")
  suspend fun deleteFolderById(folderId: Long)
}

@Dao
interface ReferenceDao {
  @Query("SELECT * FROM reference_items ORDER BY createdAt DESC")
  fun observeAllReferences(): Flow<List<ReferenceItemEntity>>

  @Query("SELECT * FROM reference_items WHERE id = :id")
  suspend fun getReferenceById(id: Long): ReferenceItemEntity?

  @Query("SELECT COUNT(*) FROM reference_items")
  suspend fun countReferences(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReference(item: ReferenceItemEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReferences(items: List<ReferenceItemEntity>): List<Long>

  @Update
  suspend fun updateReference(item: ReferenceItemEntity)

  @Query("UPDATE reference_items SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
  suspend fun setFavorite(id: Long, isFavorite: Boolean, updatedAt: Long)

  @Query("UPDATE reference_items SET status = :status, updatedAt = :updatedAt, lastPracticedAt = :practicedAt WHERE id = :id")
  suspend fun updateStatus(id: Long, status: PracticeStatus, updatedAt: Long, practicedAt: Long?)

  @Query("UPDATE reference_items SET notes = :notes, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateNotes(id: Long, notes: String, updatedAt: Long)

  @Query("UPDATE reference_items SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateFolder(id: Long, folderId: Long?, updatedAt: Long)

  @Query("UPDATE reference_items SET category = :category, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateCategory(id: Long, category: String, updatedAt: Long)

  @Query("UPDATE reference_items SET title = :title, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateTitle(id: Long, title: String, updatedAt: Long)

  @Query("UPDATE reference_items SET practiceMinutes = practiceMinutes + :minutesToAdd, lastPracticedAt = :practicedAt, updatedAt = :practicedAt WHERE id = :id")
  suspend fun addPracticeMinutes(id: Long, minutesToAdd: Int, practicedAt: Long)

  @Query("DELETE FROM reference_items WHERE id = :id")
  suspend fun deleteReferenceById(id: Long)
}

@Dao
interface DrawingWorkspaceDao {
  @Query("SELECT * FROM drawing_workspaces WHERE referenceId = :referenceId")
  fun observeWorkspace(referenceId: Long): Flow<DrawingWorkspaceEntity?>

  @Query("SELECT * FROM drawing_workspaces WHERE referenceId = :referenceId")
  suspend fun getWorkspace(referenceId: Long): DrawingWorkspaceEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWorkspace(workspace: DrawingWorkspaceEntity)
}
