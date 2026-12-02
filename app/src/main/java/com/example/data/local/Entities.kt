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
