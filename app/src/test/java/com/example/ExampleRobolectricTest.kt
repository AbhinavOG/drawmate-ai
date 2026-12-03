package com.example

import android.app.Application
import android.content.Context
import com.example.R
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CanvasBackgroundPreset
import com.example.data.local.CanvasExporter
import com.example.data.local.CropAspectPreset
import com.example.data.local.CropRectNormalized
import com.example.data.local.CustomGridConfig
import com.example.data.local.DrawMateDatabase
import com.example.data.local.DrawingJsonCodec
import com.example.data.local.DrawingLayerType
import com.example.data.local.DrawingProjectData
import com.example.data.local.DrawingStroke
import com.example.data.local.DrawingTool
import com.example.data.local.DrawingWorkspaceEntity
import com.example.data.local.FolderAccent
import com.example.data.local.FolderEntity
import com.example.data.local.GridDiagonalMode
import com.example.data.local.GridDisplayTarget
import com.example.data.local.GridLabelMode
import com.example.data.local.GridLearningStage
import com.example.data.local.GridLineStyle
import com.example.data.local.GridPreset
import com.example.data.local.ImagePrepConfig
import com.example.data.local.ImagePrepRenderer
import com.example.data.local.LearningGuideStage
import com.example.data.local.LocalImageStorage
import com.example.data.local.PracticeMode
import com.example.data.local.PracticeStatus
import com.example.data.local.ReferenceCategory
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.StrokePoint
import com.example.data.local.StudioGridColorPalette
import com.example.data.local.ThemeMode
import com.example.ui.screens.DrawMateApp
import com.example.ui.state.StudioDestination
import com.example.ui.state.StudioViewModel
import com.example.ui.theme.DrawMateTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun waitUntilIdleWithCondition(timeoutMillis: Long = 15_000, condition: () -> Boolean) {
    composeTestRule.waitUntil(timeoutMillis = timeoutMillis) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      condition()
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `read app_name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val resId = context.resources.getIdentifier("app_name", "string", context.packageName)
    val appName = context.getString(resId)
    assertEquals("DrawMate AI", appName)
  }

  @Test
  fun `room database persists folders, references, notes, and status updates`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, DrawMateDatabase::class.java).build()
    try {
      val folderDao = db.folderDao()
      val refDao = db.referenceDao()

      val folderId =
        folderDao.insertFolder(
          FolderEntity(
            name = "Gesture Studies",
            description = "Quick 2-minute poses",
            accentName = FolderAccent.TERRACOTTA.name,
          )
        )

      val refId =
        refDao.insertReference(
          ReferenceItemEntity(
            title = "Contraposto Pose",
            imagePath = "drawable://img_ref_portrait",
            category = ReferenceCategory.GESTURE.label,
            status = PracticeStatus.NOT_STARTED,
            folderId = folderId,
            notes = "Check shoulder-hip tilt",
          )
        )

      refDao.updateStatus(
        id = refId,
        status = PracticeStatus.COMPLETED,
        updatedAt = System.currentTimeMillis(),
        practicedAt = System.currentTimeMillis(),
      )
      refDao.updateNotes(
        id = refId,
        notes = "Line of action nailed",
        updatedAt = System.currentTimeMillis(),
      )

      val stored = refDao.getReferenceById(refId)!!
      assertEquals(PracticeStatus.COMPLETED, stored.status)
      assertEquals("Line of action nailed", stored.notes)
      assertEquals(folderId, stored.folderId)

      folderDao.deleteFolderById(folderId)
      val afterFolderDelete = refDao.getReferenceById(refId)!!
      assertNull(afterFolderDelete.folderId)
      assertEquals(1, refDao.observeAllReferences().first().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `local image storage downsamples, saves offline, and cleans up deleted files`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = LocalImageStorage(context)

    val tempSource = File(context.cacheDir, "test_import_source.jpg")
    val largeBitmap = Bitmap.createBitmap(3000, 1500, Bitmap.Config.ARGB_8888)
    FileOutputStream(tempSource).use { out ->
      largeBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    largeBitmap.recycle()

    val savedPath = storage.saveUriToLocalStudio(Uri.fromFile(tempSource))
    assertNotNull("Expected image to be saved locally", savedPath)
    val savedFile = File(savedPath!!)
    assertTrue("Saved file should exist", savedFile.exists())

    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(savedFile.absolutePath, opts)
    assertTrue("Width should be <= 2048px", opts.outWidth <= 2048)
    assertTrue("Height should be <= 2048px", opts.outHeight <= 2048)

    storage.deleteLocalFileIfOwned(savedPath)
    assertFalse("Deleted owned file should be removed", savedFile.exists())
    tempSource.delete()
  }

  @Test
  @Config(sdk = [34], qualifiers = "w390dp-h844dp")
  fun `mobile portrait navigation, search, view toggle, folder creation, and studio tools work`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = StudioViewModel(app)

    composeTestRule.setContent {
      val current by viewModel.uiState.collectAsState()
      DrawMateTheme(themeMode = current.themeMode) {
        DrawMateApp(uiState = current, viewModel = viewModel)
      }
    }

    waitUntilIdleWithCondition { viewModel.uiState.value.allReferences.isNotEmpty() }

    // Bottom navigation displayed on phone portrait
    composeTestRule.onNodeWithTag("bottom_nav_gallery").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_nav_collections").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_nav_studio").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_nav_favorites").assertIsDisplayed()

    // Theme mode cycle works (System -> Light -> Dark)
    if (viewModel.uiState.value.themeMode != ThemeMode.SYSTEM) {
      viewModel.setThemeMode(ThemeMode.SYSTEM)
      waitUntilIdleWithCondition { viewModel.uiState.value.themeMode == ThemeMode.SYSTEM }
    }
    composeTestRule.onNodeWithTag("theme_toggle_button").performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.themeMode == ThemeMode.LIGHT }
    composeTestRule.onNodeWithTag("theme_toggle_button").performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.themeMode == ThemeMode.DARK }

    // Grid <-> List switch
    if (viewModel.uiState.value.viewMode != com.example.data.local.GalleryViewMode.GRID) {
      composeTestRule.onNodeWithTag("view_mode_toggle").performClick()
      waitUntilIdleWithCondition {
        viewModel.uiState.value.viewMode == com.example.data.local.GalleryViewMode.GRID
      }
    }
    composeTestRule.onNodeWithTag("gallery_grid").assertIsDisplayed()
    composeTestRule.onNodeWithTag("view_mode_toggle").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.viewMode == com.example.data.local.GalleryViewMode.LIST
    }
    composeTestRule.onNodeWithTag("gallery_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("view_mode_toggle").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.viewMode == com.example.data.local.GalleryViewMode.GRID
    }

    // Sort menu switches sort option
    composeTestRule.onNodeWithTag("sort_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sort_option_TITLE_ASC").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.sortOption == com.example.data.local.SortOption.TITLE_ASC
    }
    val sortedTitles = viewModel.uiState.value.filteredReferences.map { it.title.lowercase() }
    assertEquals(sortedTitles.sorted(), sortedTitles)
    composeTestRule.onNodeWithTag("sort_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sort_option_NEWEST").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.sortOption == com.example.data.local.SortOption.NEWEST
    }

    // Search and chip filters work live
    composeTestRule.onNodeWithTag("gallery_search_input").performTextReplacement("Rembrandt")
    composeTestRule.waitForIdle()
    assertEquals(1, viewModel.uiState.value.filteredReferences.size)
    composeTestRule.onNodeWithTag("gallery_search_input").performTextReplacement("")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("filter_category_PORTRAIT").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(
      viewModel.uiState.value.filteredReferences.all {
        it.category == ReferenceCategory.PORTRAIT.label
      }
    )
    composeTestRule.onNodeWithTag("filter_category_PORTRAIT").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("filter_favorites_chip").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(viewModel.uiState.value.filteredReferences.all { it.isFavorite })
    composeTestRule.onNodeWithTag("filter_favorites_chip").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Navigate to Collections and create, edit, then delete a new folder
    composeTestRule.onNodeWithTag("bottom_nav_collections").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("new_collection_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("folder_name_input").performTextInput("Watercolor Landscapes")
    composeTestRule.onNodeWithTag("folder_accent_VIRIDIAN").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("save_folder_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.folders.any { it.name == "Watercolor Landscapes" }
    }
    val createdFolder =
      viewModel.uiState.value.folders.first { it.name == "Watercolor Landscapes" }
    composeTestRule.onNodeWithTag("folder_menu_${createdFolder.id}").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("edit_folder_${createdFolder.id}").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("folder_name_input").performTextReplacement("Gouache Studies")
    composeTestRule.onNodeWithTag("save_folder_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.folders.any { it.id == createdFolder.id && it.name == "Gouache Studies" }
    }
    composeTestRule.onNodeWithTag("folder_menu_${createdFolder.id}").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("delete_folder_${createdFolder.id}").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.folders.none { it.id == createdFolder.id }
    }

    // End-to-end image import dialog -> local Room + file persistence
    val importSource = File(app.cacheDir, "ui_import_test.jpg")
    val sampleBitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
    FileOutputStream(importSource).use { out ->
      sampleBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    sampleBitmap.recycle()
    viewModel.onPhotosPicked(listOf(Uri.fromFile(importSource)))
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("import_title_input").performTextReplacement("Charcoal Apple")
    composeTestRule.onNodeWithTag("confirm_import_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.allReferences.any { it.title == "Charcoal Apple" }
    }
    val importedRef = viewModel.uiState.value.allReferences.first { it.title == "Charcoal Apple" }
    val importedFile = File(importedRef.imagePath)
    assertTrue(importedFile.exists())
    importSource.delete()

    // Navigate to Studio tab and test tools + fullscreen + rename + timer + status + delete
    composeTestRule.onNodeWithTag("bottom_nav_studio").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_grid_toggle").performClick()
    composeTestRule.onNodeWithTag("studio_grayscale_toggle").performClick()
    composeTestRule.onNodeWithTag("studio_flip_toggle").performClick()
    composeTestRule.waitForIdle()
    assertTrue(viewModel.uiState.value.studyTools.isGrayscale)
    assertTrue(viewModel.uiState.value.studyTools.isFlippedHorizontally)

    // Fullscreen open & close
    composeTestRule.onNodeWithTag("studio_fullscreen_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(viewModel.uiState.value.isFullscreenStudy)
    composeTestRule.onNodeWithTag("fullscreen_done_button").performClick()
    composeTestRule.waitForIdle()
    assertFalse(viewModel.uiState.value.isFullscreenStudy)

    // Practice timer start & pause
    composeTestRule.onNodeWithTag("studio_timer_toggle").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(viewModel.uiState.value.timerState.isRunning)
    composeTestRule.onNodeWithTag("studio_timer_toggle").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertFalse(viewModel.uiState.value.timerState.isRunning)

    // Rename study
    composeTestRule.onNodeWithTag("studio_rename_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("rename_title_input").performTextReplacement("Charcoal Still Life")
    composeTestRule.onNodeWithTag("confirm_rename_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.selectedReference?.title == "Charcoal Still Life"
    }

    composeTestRule.onNodeWithTag("studio_status_COMPLETED").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.selectedReference?.status == PracticeStatus.COMPLETED
    }

    // Delete imported study & verify offline image file is cleaned up
    composeTestRule.onNodeWithTag("studio_delete_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.allReferences.none { it.id == importedRef.id }
    }
    assertFalse("Deleted reference image file should be removed from disk", importedFile.exists())

    // Navigate to Favorites tab and verify search + reset works there too
    composeTestRule.onNodeWithTag("bottom_nav_favorites").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gallery_search_input").performTextReplacement("Hands")
    composeTestRule.waitForIdle()
    assertEquals(1, viewModel.uiState.value.favoriteReferences.size)
    composeTestRule.onNodeWithTag("gallery_reset_filters_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("", viewModel.uiState.value.filterState.searchQuery)
  }

  @Test
  @Config(sdk = [34], qualifiers = "w360dp-h780dp")
  fun `narrow phone top bar and bottom navigation render cleanly`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = StudioViewModel(app)

    composeTestRule.setContent {
      val current by viewModel.uiState.collectAsState()
      DrawMateTheme {
        DrawMateApp(uiState = current, viewModel = viewModel)
      }
    }

    waitUntilIdleWithCondition { viewModel.uiState.value.allReferences.isNotEmpty() }
    composeTestRule.onNodeWithText("DrawMate AI").assertIsDisplayed()
    composeTestRule.onNodeWithTag("topbar_import_btn").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_toggle_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_nav_gallery").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [34], qualifiers = "w844dp-h390dp")
  fun `phone landscape switches to navigation rail`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = StudioViewModel(app)

    composeTestRule.setContent {
      val current by viewModel.uiState.collectAsState()
      DrawMateTheme {
        DrawMateApp(uiState = current, viewModel = viewModel)
      }
    }

    waitUntilIdleWithCondition { viewModel.uiState.value.allReferences.isNotEmpty() }

    composeTestRule.onNodeWithTag("rail_nav_gallery").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rail_nav_studio").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [34], qualifiers = "w800dp-h1280dp")
  fun `tablet portrait adapts cleanly with navigation rail`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = StudioViewModel(app)

    composeTestRule.setContent {
      val current by viewModel.uiState.collectAsState()
      DrawMateTheme {
        DrawMateApp(uiState = current, viewModel = viewModel)
      }
    }

    waitUntilIdleWithCondition { viewModel.uiState.value.allReferences.isNotEmpty() }
    if (viewModel.uiState.value.viewMode != com.example.data.local.GalleryViewMode.GRID) {
      viewModel.toggleViewMode()
      waitUntilIdleWithCondition {
        viewModel.uiState.value.viewMode == com.example.data.local.GalleryViewMode.GRID
      }
    }

    composeTestRule.onNodeWithTag("rail_nav_gallery").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gallery_grid").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [34], qualifiers = "w1280dp-h800dp")
  fun `tablet landscape renders 3-panel resizable studio layout and saves notes on switch`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = StudioViewModel(app)

    composeTestRule.setContent {
      val current by viewModel.uiState.collectAsState()
      DrawMateTheme {
        DrawMateApp(uiState = current, viewModel = viewModel)
      }
    }

    waitUntilIdleWithCondition { viewModel.uiState.value.allReferences.isNotEmpty() }
    if (viewModel.uiState.value.viewMode != com.example.data.local.GalleryViewMode.GRID) {
      viewModel.toggleViewMode()
      waitUntilIdleWithCondition {
        viewModel.uiState.value.viewMode == com.example.data.local.GalleryViewMode.GRID
      }
    }

    composeTestRule.onNodeWithTag("tablet_left_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("resize_handle_left").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tablet_center_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("resize_handle_right").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tablet_right_panel").assertIsDisplayed()

    composeTestRule.onNodeWithText("Artist Study Notes").performScrollTo().assertIsDisplayed()

    // Edit note on selected reference, then switch immediately to another reference
    val firstId = viewModel.uiState.value.selectedReference!!.id
    val secondRef = viewModel.uiState.value.allReferences.first { it.id != firstId }
    composeTestRule
      .onNodeWithTag("studio_notes_input")
      .performScrollTo()
      .performTextReplacement("Flushed offline note")
    composeTestRule.onNodeWithTag("reference_grid_card_${secondRef.id}").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    waitUntilIdleWithCondition {
      viewModel.uiState.value.allReferences.find { it.id == firstId }?.notes == "Flushed offline note"
    }

    // Sidebar Favorites & All References switches work on tablet studio
    composeTestRule.onNodeWithTag("nav_favorites_filter").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(viewModel.uiState.value.filterState.favoritesOnly)
    assertTrue(viewModel.uiState.value.filteredReferences.all { it.isFavorite })
    composeTestRule.onNodeWithTag("nav_all_references").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertFalse(viewModel.uiState.value.filterState.favoritesOnly)
  }

  @Test
  fun `drawing workspace codec, prep bitmap pipeline, Room v2 persistence, and PNG export work`() =
    runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val prep =
        ImagePrepConfig(
          cropRect = CropRectNormalized(0.1f, 0.1f, 0.9f, 0.9f),
          rotationDegrees = 90f,
          flipHorizontal = true,
          flipVertical = true,
          zoomScale = 1.8f,
          brightness = 0.15f,
          contrast = 1.25f,
          isGrayscale = true,
          opacity = 0.7f,
        )
      val encodedPrep = DrawingJsonCodec.encodePrepConfig(prep)
      val decodedPrep = DrawingJsonCodec.decodePrepConfig(encodedPrep)
      assertEquals(90f, decodedPrep.rotationDegrees, 0.01f)
      assertTrue(decodedPrep.flipHorizontal && decodedPrep.flipVertical && decodedPrep.isGrayscale)
      assertEquals(0.7f, decodedPrep.opacity, 0.01f)

      val preparedBmp =
        ImagePrepRenderer.loadPreparedBitmap(
          context = context,
          imagePath = "drawable://img_ref_portrait",
          prep = prep,
          maxEdge = 512,
        )
      assertNotNull("Expected prepared bitmap from starter drawable", preparedBmp)
      assertTrue(preparedBmp!!.width > 0 && preparedBmp.height > 0)
      preparedBmp.recycle()

      val sampleStroke =
        DrawingStroke(
          id = 101L,
          layer = DrawingLayerType.CONSTRUCTION,
          tool = DrawingTool.CHARCOAL,
          colorArgb = 0xFF1C1B19,
          sizeDp = 16f,
          opacity = 0.75f,
          texture = 0.85f,
          points = listOf(StrokePoint(0.2f, 0.2f, 0.5f), StrokePoint(0.8f, 0.7f, 0.9f)),
        )
      val project =
        DrawingProjectData(
          referenceId = 7L,
          strokes = listOf(sampleStroke),
          backgroundPreset = CanvasBackgroundPreset.TONED_TAN,
          canvasRotationDegrees = 90,
          practiceMode = PracticeMode.LEARNING,
          learningStage = LearningGuideStage.ANCHORS_ONLY,
        )
      val roundTripped = DrawingJsonCodec.decodeProject(7L, DrawingJsonCodec.encodeProject(project))
      assertEquals(1, roundTripped.strokes.size)
      assertEquals(DrawingTool.CHARCOAL, roundTripped.strokes.first().tool)
      assertEquals(CanvasBackgroundPreset.TONED_TAN, roundTripped.backgroundPreset)
      assertEquals(PracticeMode.LEARNING, roundTripped.practiceMode)
      assertEquals(LearningGuideStage.ANCHORS_ONLY, roundTripped.learningStage)

      val db = Room.inMemoryDatabaseBuilder(context, DrawMateDatabase::class.java).build()
      try {
        val refId =
          db.referenceDao()
            .insertReference(
              ReferenceItemEntity(
                title = "Head Planes",
                imagePath = "drawable://img_ref_portrait",
                category = ReferenceCategory.PORTRAIT.label,
              )
            )
        db.drawingWorkspaceDao()
          .upsertWorkspace(
            DrawingWorkspaceEntity(
              referenceId = refId,
              prepConfigJson = encodedPrep,
              canvasDataJson = DrawingJsonCodec.encodeProject(project.copy(referenceId = refId)),
            )
          )
        val stored = db.drawingWorkspaceDao().getWorkspace(refId)
        assertNotNull(stored)
        assertEquals(
          CanvasBackgroundPreset.TONED_TAN,
          DrawingJsonCodec.decodeProject(refId, stored!!.canvasDataJson).backgroundPreset,
        )
      } finally {
        db.close()
      }

      val exportRes =
        CanvasExporter.exportProjectToPng(
          context = context,
          project = project,
          title = "Head Planes",
          widthPx = 400,
          heightPx = 500,
        )
      assertNotNull(exportRes)
      val exportedFile = File(exportRes!!.localFilePath)
      assertTrue("Exported PNG should exist on disk", exportedFile.exists() && exportedFile.length() > 0)
      exportedFile.delete()
    }

  @Test
  @Config(sdk = [34], qualifiers = "w412dp-h915dp")
  fun `image preparation and drawing canvas UI flow supports tools, layers, modes, undo redo, and export`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = StudioViewModel(app)

    composeTestRule.setContent {
      val current by viewModel.uiState.collectAsState()
      DrawMateTheme {
        DrawMateApp(uiState = current, viewModel = viewModel)
      }
    }

    waitUntilIdleWithCondition { viewModel.uiState.value.allReferences.isNotEmpty() }

    // Open Studio tab -> Prepare Image
    composeTestRule.onNodeWithTag("bottom_nav_studio").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_prepare_image_button").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.destination == StudioDestination.IMAGE_PREP
    }

    // Exercise Crop preset, Rotate, Flip H/V, and Grayscale
    composeTestRule.onNodeWithTag("prep_crop_SQUARE").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("prep_rotate_cw").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("prep_flip_h").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("prep_flip_v").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("prep_grayscale_toggle").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    val prep = viewModel.uiState.value.drawing.prepConfig
    assertEquals(90f, prep.rotationDegrees, 0.1f)
    assertTrue(prep.flipHorizontal)
    assertTrue(prep.flipVertical)
    assertTrue(prep.isGrayscale)
    assertFalse(prep.cropRect.isDefault)

    // Save prep and transition to Drawing Canvas
    composeTestRule.onNodeWithTag("prep_save_button").performClick()
    composeTestRule.onNodeWithTag("prep_open_canvas_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.destination == StudioDestination.DRAWING_CANVAS
    }

    // Switch through all 9 tools in the strip
    DrawingTool.entries.forEach { tool ->
      composeTestRule.onNodeWithTag("tool_${tool.name}").performScrollTo().performClick()
      waitUntilIdleWithCondition { viewModel.uiState.value.drawing.activeTool == tool }
      assertEquals(tool, viewModel.uiState.value.drawing.activeTool)
    }

    // Expand bottom inspector on phone and inspect Layers & Paper tabs
    composeTestRule.onNodeWithTag("canvas_inspector_toggle").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("canvas_tab_layers").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("layer_row_SHADOW").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.activeLayer == DrawingLayerType.SHADOW
    }
    assertEquals(DrawingLayerType.SHADOW, viewModel.uiState.value.drawing.activeLayer)

    composeTestRule.onNodeWithTag("canvas_tab_paper").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bg_preset_CHARCOAL_BOARD").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.backgroundPreset ==
        CanvasBackgroundPreset.CHARCOAL_BOARD
    }
    assertEquals(
      CanvasBackgroundPreset.CHARCOAL_BOARD,
      viewModel.uiState.value.drawing.project.backgroundPreset,
    )

    // Rotate canvas 90 deg
    composeTestRule.onNodeWithTag("canvas_rotate_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.canvasRotationDegrees == 90
    }
    assertEquals(90, viewModel.uiState.value.drawing.project.canvasRotationDegrees)

    // Toggle Learning Mode vs Accurate Copy Mode & gradual guide stages
    composeTestRule.onNodeWithTag("mode_toggle_LEARNING").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.practiceMode == PracticeMode.LEARNING
    }
    assertEquals(PracticeMode.LEARNING, viewModel.uiState.value.drawing.project.practiceMode)
    composeTestRule.onNodeWithTag("learning_observation_window").assertIsDisplayed()
    composeTestRule.onNodeWithTag("learning_fade_step_button").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.learningStage == LearningGuideStage.LANDMARKS
    }
    assertEquals(
      LearningGuideStage.LANDMARKS,
      viewModel.uiState.value.drawing.project.learningStage,
    )
    composeTestRule.onNodeWithTag("mode_toggle_ACCURATE_COPY").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.practiceMode == PracticeMode.ACCURATE_COPY
    }
    assertEquals(PracticeMode.ACCURATE_COPY, viewModel.uiState.value.drawing.project.practiceMode)

    // Commit a stroke -> Undo -> Redo -> Clear active layer
    viewModel.drawingCoordinator.commitStroke(
      DrawingStroke(
        id = 77L,
        layer = DrawingLayerType.SHADOW,
        tool = DrawingTool.PENCIL,
        colorArgb = 0xFFFAF8F5,
        sizeDp = 8f,
        opacity = 0.85f,
        texture = 0.45f,
        points = listOf(StrokePoint(0.2f, 0.3f, 0.6f), StrokePoint(0.6f, 0.5f, 0.8f)),
      )
    )
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.strokes.size == 1 }
    assertEquals(1, viewModel.uiState.value.drawing.project.strokes.size)

    composeTestRule.onNodeWithTag("canvas_undo_button").performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.strokes.isEmpty() }
    assertEquals(0, viewModel.uiState.value.drawing.project.strokes.size)

    composeTestRule.onNodeWithTag("canvas_redo_button").performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.strokes.size == 1 }
    assertEquals(1, viewModel.uiState.value.drawing.project.strokes.size)

    // Export PNG & close confirmation dialog
    composeTestRule.onNodeWithTag("canvas_export_button").performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.lastExportResult != null }
    composeTestRule.onNodeWithTag("export_done_dialog").assertIsDisplayed()
    val exported = File(viewModel.uiState.value.drawing.lastExportResult!!.localFilePath)
    assertTrue(exported.exists())
    composeTestRule.onNodeWithTag("export_close_button").performClick()
    composeTestRule.waitForIdle()
    exported.delete()

    // Return to main studio
    composeTestRule.onNodeWithTag("canvas_back_button").performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.destination == StudioDestination.MAIN_STUDIO
    }
  }

  @Test
  fun `custom grid config roundtrips through JSON codec and Room workspace persistence`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val grid =
      CustomGridConfig(
        enabled = true,
        preset = GridPreset.CUSTOM,
        rows = 12,
        columns = 16,
        diagonalMode = GridDiagonalMode.CUSTOM_ANGLE,
        customAngleDegrees = -32.5f,
        labelMode = GridLabelMode.COL_LETTERS_ROW_NUMBERS,
        colorArgb = StudioGridColorPalette.colors[1].second,
        opacity = 0.72f,
        thicknessDp = 2.4f,
        lineStyle = GridLineStyle.DASHED,
        isGridLocked = true,
        isImageLocked = true,
        displayTarget = GridDisplayTarget.REFERENCE_ONLY,
        gridLearningEnabled = true,
        gridLearningStage = GridLearningStage.SUBTLE,
        gridLearningAutoFade = false,
      )
    val project = DrawingProjectData(referenceId = 99L, customGrid = grid)
    val encoded = DrawingJsonCodec.encodeProject(project)
    val decoded = DrawingJsonCodec.decodeProject(99L, encoded)

    assertEquals(grid, decoded.customGrid)

    val db = Room.inMemoryDatabaseBuilder(context, DrawMateDatabase::class.java).build()
    try {
      val refId =
        db.referenceDao()
          .insertReference(
            ReferenceItemEntity(
              title = "Perspective Alley",
              imagePath = "drawable://img_ref_architecture",
              category = ReferenceCategory.ARCHITECTURE.label,
            )
          )
      db.drawingWorkspaceDao()
        .upsertWorkspace(
          DrawingWorkspaceEntity(
            referenceId = refId,
            prepConfigJson = DrawingJsonCodec.encodePrepConfig(ImagePrepConfig()),
            canvasDataJson = DrawingJsonCodec.encodeProject(project.copy(referenceId = refId)),
          )
        )
      val loaded =
        DrawingJsonCodec.decodeProject(refId, db.drawingWorkspaceDao().getWorkspace(refId)!!.canvasDataJson)
      assertEquals(12, loaded.customGrid.safeRows)
      assertEquals(16, loaded.customGrid.safeColumns)
      assertEquals(GridDiagonalMode.CUSTOM_ANGLE, loaded.customGrid.diagonalMode)
      assertEquals(-32.5f, loaded.customGrid.customAngleDegrees, 0.05f)
      assertEquals(GridLineStyle.DASHED, loaded.customGrid.lineStyle)
      assertTrue(loaded.customGrid.isGridLocked)
      assertTrue(loaded.customGrid.isImageLocked)
      assertEquals(GridDisplayTarget.REFERENCE_ONLY, loaded.customGrid.displayTarget)
      assertEquals(GridLearningStage.SUBTLE, loaded.customGrid.gridLearningStage)
    } finally {
      db.close()
    }
  }

  @Test
  @Config(sdk = [34], qualifiers = "w412dp-h915dp")
  fun `method 3 customizable grid works across reference studio and drawing canvas with locks and learning mode`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = StudioViewModel(app)

    composeTestRule.setContent {
      val current by viewModel.uiState.collectAsState()
      DrawMateTheme {
        DrawMateApp(uiState = current, viewModel = viewModel)
      }
    }

    waitUntilIdleWithCondition { viewModel.uiState.value.allReferences.isNotEmpty() }

    // Select a dedicated reference for Method 3 testing so other UI tests keep clean defaults
    val method3Ref = viewModel.uiState.value.allReferences.last()
    viewModel.selectReference(method3Ref.id, openStudioOnMobile = true)
    composeTestRule.waitForIdle()

    // 1. Open Grid Studio bottom sheet from Studio tab
    composeTestRule.onNodeWithTag("studio_custom_grid_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_grid_sheet").assertIsDisplayed()

    // 2. Test Grid Presets (2x2, 8x8, 10x10)
    composeTestRule.onNodeWithTag("grid_preset_GRID_2X2").performScrollTo().performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.customGrid.safeRows == 2 }
    composeTestRule.onNodeWithTag("grid_preset_GRID_10X10").performScrollTo().performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.customGrid.safeColumns == 10 }

    // 3. Test Custom Rows & Columns (7x12, 15x20, +/- steppers)
    composeTestRule.onNodeWithTag("grid_custom_7x12").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      val g = viewModel.uiState.value.drawing.project.customGrid
      g.safeRows == 7 && g.safeColumns == 12
    }
    composeTestRule.onNodeWithTag("grid_rows_inc").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("grid_cols_dec").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      val g = viewModel.uiState.value.drawing.project.customGrid
      g.safeRows == 8 && g.safeColumns == 11
    }

    // 4. Test Diagonal Modes, Labels, Dashed Line & Color
    composeTestRule.onNodeWithTag("grid_diag_CELL_DIAGONALS").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("grid_diag_CUSTOM_ANGLE").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("grid_diag_COMBINED").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("grid_label_COL_LETTERS_ROW_NUMBERS").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("grid_style_DASHED").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("grid_color_1").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      val g = viewModel.uiState.value.drawing.project.customGrid
      g.diagonalMode == GridDiagonalMode.COMBINED &&
        g.labelMode == GridLabelMode.COL_LETTERS_ROW_NUMBERS &&
        g.lineStyle == GridLineStyle.DASHED &&
        g.colorArgb == StudioGridColorPalette.colors[1].second
    }

    // 5. Test Display Target options & Lock Grid / Lock Image
    composeTestRule.onNodeWithTag("grid_target_REFERENCE_ONLY").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.customGrid.displayTarget == GridDisplayTarget.REFERENCE_ONLY
    }
    composeTestRule.onNodeWithTag("grid_target_BOTH_SYNCED").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("grid_lock_toggle").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("image_lock_toggle").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      val g = viewModel.uiState.value.drawing.project.customGrid
      g.isGridLocked && g.isImageLocked
    }

    // Attempting to change preset while Grid is Locked must keep existing 8x11 grid intact
    composeTestRule.onNodeWithTag("grid_preset_GRID_2X2").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(8, viewModel.uiState.value.drawing.project.customGrid.safeRows)

    // Unlock Grid & close sheet
    composeTestRule.onNodeWithTag("grid_lock_toggle").performScrollTo().performClick()
    waitUntilIdleWithCondition { !viewModel.uiState.value.drawing.project.customGrid.isGridLocked }
    composeTestRule.onNodeWithTag("studio_grid_sheet_done").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_grid_sheet").assertDoesNotExist()

    // 6. Open Drawing Canvas and verify synced Grid Overlay & Grid Learning Mode
    composeTestRule.onNodeWithTag("studio_draw_canvas_button").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.destination == StudioDestination.DRAWING_CANVAS
    }
    composeTestRule.onNodeWithTag("custom_grid_overlay_canvas").assertIsDisplayed()

    // Jump straight to Grid Inspector tab from PracticeModeControlBar
    composeTestRule.onNodeWithTag("canvas_quick_grid_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("grid_learning_toggle").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.customGrid.gridLearningEnabled
    }

    // Switch to Learning Mode Observation Window -> reference grid overlay also synced!
    composeTestRule.onNodeWithTag("mode_toggle_LEARNING").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.practiceMode == PracticeMode.LEARNING
    }
    composeTestRule.onNodeWithTag("custom_grid_overlay_reference").assertIsDisplayed()

    // Manual Grid Learning fade step + auto-fade across committed strokes
    composeTestRule.onNodeWithTag("grid_learning_step_button").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.customGrid.gridLearningStage == GridLearningStage.MEDIUM
    }

    repeat(12) { idx ->
      viewModel.drawingCoordinator.commitStroke(
        DrawingStroke(
          id = 500L + idx,
          layer = DrawingLayerType.CONSTRUCTION,
          tool = DrawingTool.PENCIL,
          colorArgb = 0xFF1C1B19,
          sizeDp = 6f,
          opacity = 0.8f,
          texture = 0.4f,
          points = listOf(StrokePoint(0.1f, 0.2f), StrokePoint(0.5f, 0.6f)),
        )
      )
    }
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.customGrid.gridLearningStage == GridLearningStage.SUBTLE
    }

    // Verify Display Target = CANVAS_ONLY hides reference overlay while keeping canvas overlay
    composeTestRule.onNodeWithTag("grid_target_CANVAS_ONLY").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.customGrid.displayTarget == GridDisplayTarget.CANVAS_ONLY
    }
    assertFalse(viewModel.uiState.value.drawing.project.customGrid.shouldDisplayOnReference())
    assertTrue(viewModel.uiState.value.drawing.project.customGrid.shouldDisplayOnCanvas())
  }
}
