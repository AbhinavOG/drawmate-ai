package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [FolderEntity::class, ReferenceItemEntity::class, DrawingWorkspaceEntity::class],
  version = 2,
  exportSchema = false,
)
@TypeConverters(StudioConverters::class)
abstract class DrawMateDatabase : RoomDatabase() {
  abstract fun folderDao(): FolderDao

  abstract fun referenceDao(): ReferenceDao

  abstract fun drawingWorkspaceDao(): DrawingWorkspaceDao

  companion object {
    @Volatile private var INSTANCE: DrawMateDatabase? = null

    private val MIGRATION_1_2 =
      object : androidx.room.migration.Migration(1, 2) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `drawing_workspaces` (
              `referenceId` INTEGER NOT NULL,
              `prepConfigJson` TEXT NOT NULL,
              `canvasDataJson` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`referenceId`),
              FOREIGN KEY(`referenceId`) REFERENCES `reference_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
        }
      }

    fun getInstance(context: Context): DrawMateDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                DrawMateDatabase::class.java,
                "drawmate_studio.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { INSTANCE = it }
        }
  }
}
