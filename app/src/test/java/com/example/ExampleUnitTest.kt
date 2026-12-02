package com.example

import com.example.data.local.CanvasBackgroundPreset
import com.example.data.local.CropAspectPreset
import com.example.data.local.CropRectNormalized
import com.example.data.local.CustomGridConfig
import com.example.data.local.DrawingLayerType
import com.example.data.local.DrawingTool
import com.example.data.local.FolderAccent
import com.example.data.local.GridDiagonalMode
import com.example.data.local.GridDisplayTarget
import com.example.data.local.GridLabelFormatter
import com.example.data.local.GridLabelMode
import com.example.data.local.GridLearningStage
import com.example.data.local.GridLineStyle
import com.example.data.local.GridOverlayMode
import com.example.data.local.GridPreset
import com.example.data.local.ImagePrepConfig
import com.example.data.local.LearningGuideStage
import com.example.data.local.LocalImageStorage
import com.example.data.local.PracticeStatus
import com.example.data.local.ReferenceCategory
import com.example.data.local.SortOption
import com.example.data.local.StudioConverters
import com.example.data.local.StudioGridColorPalette
import com.example.data.local.ThemeMode
import com.example.ui.state.FilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun `practice status converter roundtrips and falls back safely`() {
    val converters = StudioConverters()
    PracticeStatus.entries.forEach { status ->
      val encoded = converters.fromPracticeStatus(status)
      assertEquals(status, converters.toPracticeStatus(encoded))
    }
    assertEquals(PracticeStatus.NOT_STARTED, converters.toPracticeStatus("UNKNOWN"))
  }

  @Test
  fun `filter state tracks active filters accurately`() {
    assertFalse(FilterState().hasActiveFilters)
    assertTrue(FilterState(searchQuery = "portrait").hasActiveFilters)
    assertTrue(FilterState(categoryFilter = ReferenceCategory.ANATOMY).hasActiveFilters)
    assertTrue(FilterState(statusFilter = PracticeStatus.IN_PROGRESS).hasActiveFilters)
    assertTrue(FilterState(folderFilterId = 1L).hasActiveFilters)
    assertTrue(FilterState(favoritesOnly = true).hasActiveFilters)
  }

  @Test
  fun `starter drawable paths resolve cleanly and file paths return null`() {
    val starterIds =
      listOf(
        "drawable://img_ref_portrait",
        "drawable://img_ref_still_life",
        "drawable://img_ref_hands",
        "drawable://img_ref_architecture",
      )
    starterIds.forEach { path ->
      assertNotNull("Expected drawable res id for $path", LocalImageStorage.resolveDrawableResId(path))
    }
    assertNull(LocalImageStorage.resolveDrawableResId("/data/user/0/app/files/references/ref_1.jpg"))
    assertNull(LocalImageStorage.resolveDrawableResId("drawable://non_existent"))
  }

  @Test
  fun `studio enums have expected non-empty labels`() {
    assertEquals(3, PracticeStatus.entries.size)
    assertEquals(5, SortOption.entries.size)
    assertEquals(3, ThemeMode.entries.size)
    assertEquals(4, GridOverlayMode.entries.size)
    assertEquals(5, FolderAccent.entries.size)
    ReferenceCategory.entries.forEach { assertTrue(it.label.isNotBlank()) }
  }

  @Test
  fun `drawing tools, 4 layers, paper presets, and learning stages are complete`() {
    assertEquals(9, DrawingTool.entries.size)
    assertEquals(4, DrawingLayerType.entries.size)
    assertEquals(
      listOf("Construction", "Contour", "Shadow", "Details"),
      DrawingLayerType.entries.map { it.label },
    )
    assertEquals(5, CanvasBackgroundPreset.entries.size)
    assertEquals(5, CropAspectPreset.entries.size)
    assertEquals(4, LearningGuideStage.entries.size)
    assertTrue(
      LearningGuideStage.FULL_GUIDES.guideAlphaMultiplier >
        LearningGuideStage.PURE_OBSERVATION.guideAlphaMultiplier
    )
    assertEquals(0f, LearningGuideStage.PURE_OBSERVATION.guideAlphaMultiplier)

    val clampedCrop = CropRectNormalized(-0.4f, 0.95f, 0.01f, 1.8f).normalized()
    assertTrue(clampedCrop.left >= 0f && clampedCrop.right <= 1f)
    assertTrue(clampedCrop.width >= 0.09f)
    assertTrue(ImagePrepConfig().isDefault)
  }

  @Test
  fun `custom grid presets, diagonals, labels, targets, and learning stages behave accurately`() {
    assertEquals(8, GridPreset.entries.size)
    assertEquals(7, GridDiagonalMode.entries.size)
    assertEquals(4, GridLabelMode.entries.size)
    assertEquals(3, GridDisplayTarget.entries.size)
    assertEquals(2, GridLineStyle.entries.size)
    assertEquals(5, GridLearningStage.entries.size)
    assertTrue(StudioGridColorPalette.colors.size >= 6)

    // Label formatting checks
    assertEquals("A", GridLabelFormatter.columnLabel(0, GridLabelMode.COL_LETTERS_ROW_NUMBERS))
    assertEquals("Z", GridLabelFormatter.columnLabel(25, GridLabelMode.LETTERS_ONLY))
    assertEquals("AA", GridLabelFormatter.columnLabel(26, GridLabelMode.LETTERS_ONLY))
    assertEquals("1", GridLabelFormatter.rowLabel(0, GridLabelMode.COL_LETTERS_ROW_NUMBERS))
    assertEquals("12", GridLabelFormatter.columnLabel(11, GridLabelMode.NUMBERS_ONLY))
    assertNull(GridLabelFormatter.columnLabel(0, GridLabelMode.OFF))

    // Display target routing checks
    val synced = CustomGridConfig(enabled = true, displayTarget = GridDisplayTarget.BOTH_SYNCED)
    assertTrue(synced.shouldDisplayOnReference() && synced.shouldDisplayOnCanvas())

    val refOnly = synced.copy(displayTarget = GridDisplayTarget.REFERENCE_ONLY)
    assertTrue(refOnly.shouldDisplayOnReference())
    assertFalse(refOnly.shouldDisplayOnCanvas())

    val canvasOnly = synced.copy(displayTarget = GridDisplayTarget.CANVAS_ONLY)
    assertFalse(canvasOnly.shouldDisplayOnReference())
    assertTrue(canvasOnly.shouldDisplayOnCanvas())

    // Grid Learning Mode gradual opacity decay
    val learningBase = synced.copy(opacity = 0.8f, gridLearningEnabled = true)
    val stageAlphas =
      GridLearningStage.entries.map { stage ->
        learningBase.copy(gridLearningStage = stage).effectiveAlpha()
      }
    assertTrue(stageAlphas[0] > stageAlphas[1])
    assertTrue(stageAlphas[1] > stageAlphas[2])
    assertTrue(stageAlphas[2] > stageAlphas[3])
    assertTrue(stageAlphas[3] > stageAlphas[4])
    assertEquals(0f, stageAlphas[4], 0.0001f)
  }
}
