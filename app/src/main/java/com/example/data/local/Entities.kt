package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val description: String = "",
  val accentName: String = FolderAccent.TERRACOTTA.name,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "reference_items",
  foreignKeys =
    [
      ForeignKey(
        entity = FolderEntity::class,
        parentColumns = ["id"],
        childColumns = ["folderId"],
        onDelete = ForeignKey.SET_NULL,
      )
    ],
  indices = [Index(value = ["folderId"]), Index(value = ["status"]), Index(value = ["category"])],
)
data class ReferenceItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val imagePath: String,
  val category: String = ReferenceCategory.SKETCH.label,
  val status: PracticeStatus = PracticeStatus.NOT_STARTED,
  val folderId: Long? = null,
  val isFavorite: Boolean = false,
  val notes: String = "",
  val practiceMinutes: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val lastPracticedAt: Long? = null,
)

@Entity(
  tableName = "drawing_workspaces",
  foreignKeys =
    [
      ForeignKey(
        entity = ReferenceItemEntity::class,
        parentColumns = ["id"],
        childColumns = ["referenceId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
)
data class DrawingWorkspaceEntity(
  @PrimaryKey val referenceId: Long,
  val prepConfigJson: String = "",
  val canvasDataJson: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

// ============================================================
// NEW ENTITIES FOR ENHANCED FEATURES
// ============================================================

@Entity(tableName = "brush_presets")
data class BrushPresetEntity(
  @PrimaryKey val id: String,
  val name: String,
  val toolName: String,
  val sizeDp: Float,
  val opacity: Float,
  val hardness: Float,
  val texture: Float,
  val colorArgb: Long,
  val categoryName: String,
  val isCustom: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "color_palettes")
data class ColorPaletteEntity(
  @PrimaryKey val id: String,
  val name: String,
  val isDefault: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "color_swatches",
  foreignKeys = [ForeignKey(entity = ColorPaletteEntity::class, parentColumns = ["id"], childColumns = ["paletteId"], onDelete = ForeignKey.CASCADE)],
  indices = [Index(value = ["paletteId"])],
)
data class ColorSwatchEntity(
  @PrimaryKey val id: String,
  val name: String,
  val colorArgb: Long,
  val paletteId: String,
  val order: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "canvas_configs")
data class CanvasConfigEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val referenceId: Long,
  val presetName: String,
  val customWidth: Int,
  val customHeight: Int,
  val dpi: Int,
  val backgroundPresetName: String,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "layer_states_v2")
data class LayerStateEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val referenceId: Long,
  val layerId: String,
  val typeName: String,
  val name: String?,
  val isVisible: Boolean = true,
  val opacity: Float = 1f,
  val isLocked: Boolean = false,
  val blendModeName: String = "NORMAL",
  val order: Int = 0,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reference_images")
data class ReferenceImageEntity(
  @PrimaryKey val id: String,
  val referenceId: Long, // parent reference item
  val imagePath: String,
  val title: String,
  val transformJson: String = "{}",
  val opacity: Float = 1f,
  val isVisible: Boolean = true,
  val isLocked: Boolean = false,
  val order: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "tutorial_progress")
data class TutorialProgressEntity(
  @PrimaryKey val id: String,
  val tutorialId: String,
  val stagesJson: String,
  val currentStageIndex: Int = 0,
  val startedAt: Long = System.currentTimeMillis(),
  val completedAt: Long? = null,
  val totalTimeSeconds: Long = 0,
)

@Entity(tableName = "practice_sessions")
data class PracticeSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val date: Long, // date at midnight
  val minutes: Int,
  val referenceId: Long?,
  val sessionType: String, // "gesture", "anatomy", "perspective", "free", "tutorial"
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_settings")
data class UserSettingEntity(
  @PrimaryKey val key: String,
  val value: String,
  val updatedAt: Long = System.currentTimeMillis(),
)
