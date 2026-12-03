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

// ============================================================
// NEW DAOS FOR ENHANCED FEATURES
// ============================================================

@Dao
interface BrushPresetDao {
  @Query("SELECT * FROM brush_presets ORDER BY categoryName, name")
  fun observeAllPresets(): Flow<List<BrushPresetEntity>>

  @Query("SELECT * FROM brush_presets WHERE isCustom = 1 ORDER BY createdAt DESC")
  fun observeCustomPresets(): Flow<List<BrushPresetEntity>>

  @Query("SELECT * FROM brush_presets WHERE id = :id")
  suspend fun getPreset(id: String): BrushPresetEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPreset(preset: BrushPresetEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPresets(presets: List<BrushPresetEntity>)

  @Query("DELETE FROM brush_presets WHERE id = :id")
  suspend fun deletePreset(id: String)
}

@Dao
interface ColorPaletteDao {
  @Query("SELECT * FROM color_palettes ORDER BY isDefault DESC, name")
  fun observeAllPalettes(): Flow<List<ColorPaletteEntity>>

  @Query("SELECT * FROM color_palettes WHERE id = :id")
  suspend fun getPalette(id: String): ColorPaletteEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPalette(palette: ColorPaletteEntity)

  @Query("DELETE FROM color_palettes WHERE id = :id")
  suspend fun deletePalette(id: String)
}

@Dao
interface ColorSwatchDao {
  @Query("SELECT * FROM color_swatches WHERE paletteId = :paletteId ORDER BY `order`")
  fun observeSwatches(paletteId: String): Flow<List<ColorSwatchEntity>>

  @Query("SELECT * FROM color_swatches WHERE id = :id")
  suspend fun getSwatch(id: String): ColorSwatchEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSwatch(swatch: ColorSwatchEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSwatches(swatches: List<ColorSwatchEntity>)

  @Query("DELETE FROM color_swatches WHERE id = :id")
  suspend fun deleteSwatch(id: String)

  @Query("DELETE FROM color_swatches WHERE paletteId = :paletteId")
  suspend fun deleteAllSwatches(paletteId: String)

  @Query("UPDATE color_swatches SET `order` = :order WHERE id = :id")
  suspend fun updateSwatchOrder(id: String, order: Int)
}

@Dao
interface CanvasConfigDao {
  @Query("SELECT * FROM canvas_configs WHERE referenceId = :referenceId")
  fun observeConfig(referenceId: Long): Flow<CanvasConfigEntity?>

  @Query("SELECT * FROM canvas_configs WHERE referenceId = :referenceId")
  suspend fun getConfig(referenceId: Long): CanvasConfigEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertConfig(config: CanvasConfigEntity)

  @Query("DELETE FROM canvas_configs WHERE referenceId = :referenceId")
  suspend fun deleteConfig(referenceId: Long)
}

@Dao
interface LayerStateDaoV2 {
  @Query("SELECT * FROM layer_states_v2 WHERE referenceId = :referenceId ORDER BY `order`")
  fun observeLayers(referenceId: Long): Flow<List<LayerStateEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLayer(layer: LayerStateEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLayers(layers: List<LayerStateEntity>)

  @Query("DELETE FROM layer_states_v2 WHERE referenceId = :referenceId AND layerId = :layerId")
  suspend fun deleteLayer(referenceId: Long, layerId: String)

  @Query("DELETE FROM layer_states_v2 WHERE referenceId = :referenceId")
  suspend fun deleteAllLayers(referenceId: Long)
}

@Dao
interface ReferenceImageDao {
  @Query("SELECT * FROM reference_images WHERE referenceId = :referenceId ORDER BY `order`")
  fun observeImages(referenceId: Long): Flow<List<ReferenceImageEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertImage(image: ReferenceImageEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertImages(images: List<ReferenceImageEntity>)

  @Query("DELETE FROM reference_images WHERE id = :id")
  suspend fun deleteImage(id: String)

  @Query("DELETE FROM reference_images WHERE referenceId = :referenceId")
  suspend fun deleteAllImages(referenceId: Long)
}

@Dao
interface TutorialProgressDao {
  @Query("SELECT * FROM tutorial_progress WHERE id = :id")
  suspend fun getProgress(id: String): TutorialProgressEntity?

  @Query("SELECT * FROM tutorial_progress WHERE tutorialId = :tutorialId")
  fun observeProgress(tutorialId: String): Flow<TutorialProgressEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProgress(progress: TutorialProgressEntity)

  @Query("DELETE FROM tutorial_progress WHERE id = :id")
  suspend fun deleteProgress(id: String)
}

@Dao
interface PracticeSessionDao {
  @Query("SELECT * FROM practice_sessions WHERE date = :date")
  fun observeSessions(date: Long): Flow<List<PracticeSessionEntity>>

  @Query("SELECT * FROM practice_sessions WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC")
  fun observeSessionsRange(startDate: Long, endDate: Long): Flow<List<PracticeSessionEntity>>

  @Query("SELECT SUM(minutes) FROM practice_sessions WHERE date >= :startDate AND date <= :endDate")
  suspend fun getTotalMinutes(startDate: Long, endDate: Long): Int?

  @Query("SELECT COUNT(DISTINCT date) FROM practice_sessions")
  suspend fun getTotalDays(): Int

  @Query("SELECT date FROM practice_sessions ORDER BY date DESC LIMIT 1")
  suspend fun getLastSessionDate(): Long?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: PracticeSessionEntity)

  @Query("DELETE FROM practice_sessions WHERE id = :id")
  suspend fun deleteSession(id: Long)
}

@Dao
interface UserSettingDao {
  @Query("SELECT * FROM user_settings WHERE key = :key")
  suspend fun getSetting(key: String): UserSettingEntity?

  @Query("SELECT * FROM user_settings")
  fun observeAllSettings(): Flow<List<UserSettingEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSetting(setting: UserSettingEntity)

  @Query("DELETE FROM user_settings WHERE key = :key")
  suspend fun deleteSetting(key: String)
}
