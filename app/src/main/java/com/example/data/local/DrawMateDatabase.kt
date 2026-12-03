package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [
    FolderEntity::class,
    ReferenceItemEntity::class,
    DrawingWorkspaceEntity::class,
    BrushPresetEntity::class,
    ColorPaletteEntity::class,
    ColorSwatchEntity::class,
    CanvasConfigEntity::class,
    LayerStateEntity::class,
    ReferenceImageEntity::class,
    TutorialProgressEntity::class,
    PracticeSessionEntity::class,
    UserSettingEntity::class,
  ],
  version = 4,
  exportSchema = false,
)
@TypeConverters(StudioConverters::class)
abstract class DrawMateDatabase : RoomDatabase() {
  abstract fun folderDao(): FolderDao

  abstract fun referenceDao(): ReferenceDao

  abstract fun drawingWorkspaceDao(): DrawingWorkspaceDao

  abstract fun brushPresetDao(): BrushPresetDao

  abstract fun colorPaletteDao(): ColorPaletteDao

  abstract fun colorSwatchDao(): ColorSwatchDao

  abstract fun canvasConfigDao(): CanvasConfigDao

  abstract fun layerStateDaoV2(): LayerStateDaoV2

  abstract fun referenceImageDao(): ReferenceImageDao

  abstract fun tutorialProgressDao(): TutorialProgressDao

  abstract fun practiceSessionDao(): PracticeSessionDao

  abstract fun userSettingDao(): UserSettingDao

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

    private val MIGRATION_2_3 =
      object : androidx.room.migration.Migration(2, 3) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
          // Brush presets
        }
      }

    private val MIGRATION_3_4 =
      object : androidx.room.migration.Migration(3, 4) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
          // Brush presets
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `brush_presets` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `name` TEXT NOT NULL,
              `toolName` TEXT NOT NULL,
              `sizeDp` REAL NOT NULL,
              `opacity` REAL NOT NULL,
              `hardness` REAL NOT NULL,
              `texture` REAL NOT NULL,
              `colorArgb` INTEGER NOT NULL,
              `categoryName` TEXT NOT NULL,
              `isCustom` INTEGER NOT NULL DEFAULT 0,
              `createdAt` INTEGER NOT NULL
            )
          """.trimIndent())

          // Color palettes
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `color_palettes` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `name` TEXT NOT NULL,
              `isDefault` INTEGER NOT NULL DEFAULT 0,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
          """.trimIndent())

          // Color swatches
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `color_swatches` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `name` TEXT NOT NULL,
              `colorArgb` INTEGER NOT NULL,
              `paletteId` TEXT NOT NULL,
              `order` INTEGER NOT NULL DEFAULT 0,
              `createdAt` INTEGER NOT NULL,
              FOREIGN KEY(`paletteId`) REFERENCES `color_palettes`(`id`) ON DELETE CASCADE
            )
          """.trimIndent())

          db.execSQL("CREATE INDEX IF NOT EXISTS `index_color_swatches_paletteId` ON `color_swatches` (`paletteId`)")

          // Canvas configs
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `canvas_configs` (
              `id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
              `referenceId` INTEGER NOT NULL,
              `presetName` TEXT NOT NULL,
              `customWidth` INTEGER NOT NULL,
              `customHeight` INTEGER NOT NULL,
              `dpi` INTEGER NOT NULL,
              `backgroundPresetName` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
          """.trimIndent())

          // Layer states v2
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `layer_states_v2` (
              `id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
              `referenceId` INTEGER NOT NULL,
              `layerId` TEXT NOT NULL,
              `typeName` TEXT NOT NULL,
              `name` TEXT,
              `isVisible` INTEGER NOT NULL DEFAULT 1,
              `opacity` REAL NOT NULL DEFAULT 1.0,
              `isLocked` INTEGER NOT NULL DEFAULT 0,
              `blendModeName` TEXT NOT NULL DEFAULT 'NORMAL',
              `order` INTEGER NOT NULL DEFAULT 0,
              `updatedAt` INTEGER NOT NULL
            )
          """.trimIndent())

          // Reference images
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `reference_images` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `referenceId` INTEGER NOT NULL,
              `imagePath` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `transformJson` TEXT NOT NULL DEFAULT '{}',
              `opacity` REAL NOT NULL DEFAULT 1.0,
              `isVisible` INTEGER NOT NULL DEFAULT 1,
              `isLocked` INTEGER NOT NULL DEFAULT 0,
              `order` INTEGER NOT NULL DEFAULT 0,
              `createdAt` INTEGER NOT NULL
            )
          """.trimIndent())

          // Tutorial progress
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `tutorial_progress` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `tutorialId` TEXT NOT NULL,
              `stagesJson` TEXT NOT NULL,
              `currentStageIndex` INTEGER NOT NULL DEFAULT 0,
              `startedAt` INTEGER NOT NULL,
              `completedAt` INTEGER,
              `totalTimeSeconds` INTEGER NOT NULL DEFAULT 0
            )
          """.trimIndent())

          // Practice sessions
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `practice_sessions` (
              `id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
              `date` INTEGER NOT NULL,
              `minutes` INTEGER NOT NULL,
              `referenceId` INTEGER,
              `sessionType` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
          """.trimIndent())

          db.execSQL("CREATE INDEX IF NOT EXISTS `index_practice_sessions_date` ON `practice_sessions` (`date`)")

          // User settings
          db.execSQL("""
            CREATE TABLE IF NOT EXISTS `user_settings` (
              `key` TEXT NOT NULL PRIMARY KEY,
              `value` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
          """.trimIndent())
        }
      }

    fun getInstance(context: Context): DrawMateDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: run {
              val isRobolectric =
                runCatching { Class.forName("org.robolectric.Robolectric") != null }.getOrDefault(false)
              if (isRobolectric) {
                Room.inMemoryDatabaseBuilder(
                  context.applicationContext,
                  DrawMateDatabase::class.java,
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .allowMainThreadQueries()
                .build()
              } else {
                Room.databaseBuilder(
                  context.applicationContext,
                  DrawMateDatabase::class.java,
                  "drawmate_studio.db",
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration()
                .build()
              }
            }
            .also { INSTANCE = it }
        }
  }
}
