package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.VisionAnalysisBundle
import com.example.data.ai.VisionTutorService
import com.example.data.local.DrawMateDatabase
import com.example.data.local.DrawingJsonCodec
import com.example.data.local.DrawingProjectData
import com.example.data.local.DrawingWorkspaceEntity
import com.example.data.local.ImagePrepConfig
import com.example.data.local.NormalizedPoint
import com.example.data.local.ReferenceCategory
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.ReferenceVisionAnalysis
import com.example.data.local.SmartLayerPrimitive
import com.example.data.local.SmartLayerState
import com.example.data.local.SmartLayerType
import com.example.data.local.SmartPrimitiveKind
import com.example.data.local.TutorAnalysisStatus
import com.example.data.local.TutorMethod
import com.example.data.local.TutorStep
import com.example.data.local.VisionLandmark
import com.example.data.local.VisionShadowRegion
import com.example.ui.screens.DrawMateApp
import com.example.ui.state.StudioDestination
import com.example.ui.state.StudioViewModel
import com.example.ui.theme.DrawMateTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiTutorRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun waitUntilIdleWithCondition(timeoutMillis: Long = 15_000, condition: () -> Boolean) {
    composeTestRule.waitUntil(timeoutMillis = timeoutMillis) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      condition()
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    composeTestRule.waitForIdle()
  }

  private fun sampleVisionBundle(): VisionAnalysisBundle {
    val smartLayers =
      listOf(
        SmartLayerState(
          type = SmartLayerType.BOUNDING_BOX,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.RECT,
                points = listOf(NormalizedPoint(0.22f, 0.12f), NormalizedPoint(0.78f, 0.88f)),
                label = "Head Envelope",
              )
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.OUTER_ENVELOPE,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.POLYGON,
                points =
                  listOf(
                    NormalizedPoint(0.48f, 0.12f),
                    NormalizedPoint(0.74f, 0.25f),
                    NormalizedPoint(0.76f, 0.56f),
                    NormalizedPoint(0.56f, 0.86f),
                    NormalizedPoint(0.26f, 0.58f),
                    NormalizedPoint(0.25f, 0.28f),
                  ),
              )
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.MAJOR_ANGLES,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.LINE,
                points = listOf(NormalizedPoint(0.52f, 0.10f), NormalizedPoint(0.47f, 0.90f)),
                dashed = true,
                label = "Head Tilt Axis",
              )
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.MAJOR_SHAPES,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.ELLIPSE,
                cx = 0.50f,
                cy = 0.36f,
                rx = 0.22f,
                ry = 0.24f,
                label = "Cranial Sphere",
              )
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.INTERNAL_DIVISIONS,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.LINE,
                points = listOf(NormalizedPoint(0.28f, 0.36f), NormalizedPoint(0.73f, 0.38f)),
                dashed = true,
                label = "Brow Line",
              )
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.LANDMARKS,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.POINT,
                points = listOf(NormalizedPoint(0.51f, 0.37f)),
                label = "Glabella",
              ),
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.POINT,
                points = listOf(NormalizedPoint(0.49f, 0.85f)),
                label = "Chin",
              ),
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.REFINED_CONTOUR,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.POLYGON,
                points =
                  listOf(
                    NormalizedPoint(0.32f, 0.26f),
                    NormalizedPoint(0.68f, 0.25f),
                    NormalizedPoint(0.56f, 0.85f),
                    NormalizedPoint(0.33f, 0.62f),
                  ),
              )
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.SHADOW_SHAPES,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.POLYGON,
                points =
                  listOf(
                    NormalizedPoint(0.52f, 0.34f),
                    NormalizedPoint(0.75f, 0.36f),
                    NormalizedPoint(0.72f, 0.78f),
                    NormalizedPoint(0.54f, 0.84f),
                  ),
                filled = true,
                label = "Right Cheek Core",
              )
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.MIDTONES,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.POLYGON,
                points =
                  listOf(
                    NormalizedPoint(0.42f, 0.36f),
                    NormalizedPoint(0.53f, 0.36f),
                    NormalizedPoint(0.52f, 0.75f),
                    NormalizedPoint(0.42f, 0.72f),
                  ),
                filled = true,
                label = "Plane Turn",
              )
            ),
        ),
        SmartLayerState(
          type = SmartLayerType.DETAILS,
          primitives =
            listOf(
              SmartLayerPrimitive(
                kind = SmartPrimitiveKind.ELLIPSE,
                cx = 0.43f,
                cy = 0.42f,
                rx = 0.05f,
                ry = 0.03f,
                label = "Key Eye",
              )
            ),
        ),
      )

    val loomisSteps =
      (1..11).map { idx ->
        TutorStep(
          stepNumber = idx,
          title = "Loomis Stage $idx",
          focusLayers =
            listOf(
              SmartLayerType.entries[(idx - 1) % SmartLayerType.entries.size]
            ),
          visualDemoCaption = "Loomis visual demo for stage $idx",
          action = "Draw Loomis construction step $idx carefully.",
          explanation = "Loomis structural principle for stage $idx.",
          hint = "Compare thirds spacing on stage $idx.",
          commonMistake = "Avoid rushing symmetry on stage $idx.",
          accuracyCheck = "Verify centerline alignment for stage $idx.",
        )
      }

    val blockInSteps =
      (1..10).map { idx ->
        TutorStep(
          stepNumber = idx,
          title = "Block-In Stage $idx",
          focusLayers = listOf(SmartLayerType.entries[idx - 1]),
          visualDemoCaption = "Block-In visual demo for stage $idx",
          action = "Establish straight-line block-in step $idx.",
          explanation = "Block-In planar logic for stage $idx.",
          hint = "Use plumb lines for step $idx.",
          commonMistake = "Do not round curves too early on step $idx.",
          accuracyCheck = "Compare tilt angles on step $idx.",
        )
      }

    val analysis =
      ReferenceVisionAnalysis(
        subject = "Three-Quarter Portrait Study",
        complexity = "Moderate — clear planar breaks with subtle facial foreshortening",
        lightDirection = "Upper-left 45 deg key light",
        lightSourceX = 0.15f,
        lightSourceY = 0.14f,
        lightTargetX = 0.50f,
        lightTargetY = 0.48f,
        shadowSummary = "Unified shadow mass across right cheek, orbital socket, and jaw underside.",
        shadowRegions =
          listOf(
            VisionShadowRegion(
              label = "Cheek Terminator",
              intensity = "Core Shadow",
              points =
                listOf(
                  NormalizedPoint(0.52f, 0.34f),
                  NormalizedPoint(0.74f, 0.38f),
                  NormalizedPoint(0.68f, 0.78f),
                ),
            )
          ),
        landmarks =
          listOf(
            VisionLandmark("Glabella", 0.51f, 0.37f, "Center brow bridge"),
            VisionLandmark("Chin", 0.49f, 0.85f, "Base of mandible"),
          ),
        loomisSteps = loomisSteps,
        blockInSteps = blockInSteps,
        imageAspectRatio = 0.78f,
      )
    return VisionAnalysisBundle(analysis = analysis, smartLayers = smartLayers)
  }

  @Test
  fun `vision analysis and 10 smart layers roundtrip cleanly through JSON codec and Room`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val bundle = sampleVisionBundle()
    val lockedLayers =
      bundle.smartLayers.map {
        if (it.type == SmartLayerType.LANDMARKS) it.copy(isLocked = true, opacity = 0.5f) else it
      }
    val project =
      DrawingProjectData(
        referenceId = 15L,
        visionAnalysis = bundle.analysis,
        smartLayers = lockedLayers,
        activeTutorMethod = TutorMethod.BLOCK_IN,
        activeTutorStepIndex = 4,
        tutorShowStepDemo = false,
        tutorShowLightVector = false,
        tutorAutoSyncLayers = false,
      )

    val encoded = DrawingJsonCodec.encodeProject(project)
    val decoded = DrawingJsonCodec.decodeProject(15L, encoded)

    assertNotNull(decoded.visionAnalysis)
    val decodedAnalysis = decoded.visionAnalysis!!
    assertEquals("Three-Quarter Portrait Study", decodedAnalysis.subject)
    assertEquals(11, decodedAnalysis.loomisSteps.size)
    assertEquals(10, decodedAnalysis.blockInSteps.size)
    assertEquals(10, decoded.smartLayers.size)
    val decodedLandmarks = decoded.smartLayers.first { it.type == SmartLayerType.LANDMARKS }
    assertTrue(decodedLandmarks.isLocked)
    assertEquals(0.5f, decodedLandmarks.opacity, 0.01f)
    assertEquals(TutorMethod.BLOCK_IN, decoded.activeTutorMethod)
    assertEquals(4, decoded.activeTutorStepIndex)
    assertFalse(decoded.tutorShowStepDemo)
    assertFalse(decoded.tutorShowLightVector)
    assertFalse(decoded.tutorAutoSyncLayers)

    val db = Room.inMemoryDatabaseBuilder(context, DrawMateDatabase::class.java).build()
    try {
      val refId =
        db.referenceDao()
          .insertReference(
            ReferenceItemEntity(
              title = "Loomis Head",
              imagePath = "drawable://img_ref_portrait",
              category = ReferenceCategory.PORTRAIT.label,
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
      assertNotNull(loaded.visionAnalysis)
      assertEquals(10, loaded.smartLayers.size)
      assertEquals(TutorMethod.BLOCK_IN, loaded.activeTutorMethod)
    } finally {
      db.close()
    }
  }

  @Test
  @Config(sdk = [34], qualifiers = "w412dp-h915dp")
  fun `gemini vision tutor surfaces real errors, runs 11 loomis and 10 block-in steps, and manages 10 smart layers`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    var shouldFailNext = true
    val fakeService =
      object : VisionTutorService {
        override suspend fun analyzeReference(
          bitmap: Bitmap,
          referenceTitle: String,
          categoryHint: String,
        ): VisionAnalysisBundle {
          if (shouldFailNext) {
            throw IllegalStateException("App Check attestation failed (HTTP 403)")
          }
          return sampleVisionBundle()
        }
      }

    val viewModel = StudioViewModel(app, fakeService)
    composeTestRule.setContent {
      val current by viewModel.uiState.collectAsState()
      DrawMateTheme {
        DrawMateApp(uiState = current, viewModel = viewModel)
      }
    }

    waitUntilIdleWithCondition { viewModel.uiState.value.allReferences.isNotEmpty() }

    // 1. Navigate to Studio tab and open AI Tutor sheet
    composeTestRule.onNodeWithTag("bottom_nav_studio").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_open_ai_tutor_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_ai_tutor_sheet").assertIsDisplayed()

    // 2. Trigger Vision Analysis -> verify explicit Error propagation and Retry control
    composeTestRule.onNodeWithTag("tutor_analyze_button").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.tutorAnalysisStatus is TutorAnalysisStatus.Error
    }
    composeTestRule.onNodeWithTag("tutor_error_banner").performScrollTo().assertIsDisplayed()

    // 3. Retry -> succeeds and populates Gemini Vision insights + 11 Loomis + 10 Block-In + 10 Smart Layers
    shouldFailNext = false
    composeTestRule.onNodeWithTag("tutor_retry_button").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.visionAnalysis != null
    }
    composeTestRule.onNodeWithTag("vision_analysis_summary").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_active_step_card").performScrollTo().assertIsDisplayed()

    // Verify all 6 required pedagogical fields appear on Step 1
    composeTestRule.onNodeWithTag("tutor_step_visual_demo").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_step_action").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_step_explanation").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_step_hint").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_step_mistake").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_step_accuracy").performScrollTo().assertIsDisplayed()

    // Verify Method 1 (Loomis Method) has 11 steps and Next/Prev/Jump work
    assertEquals(11, viewModel.uiState.value.drawing.project.visionAnalysis!!.loomisSteps.size)
    composeTestRule.onNodeWithTag("tutor_next_button").performScrollTo().performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.activeTutorStepIndex == 1 }
    composeTestRule.onNodeWithTag("tutor_step_chip_10").performScrollTo().performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.activeTutorStepIndex == 10 }
    composeTestRule.onNodeWithTag("tutor_step_action").assertTextContains("step 11", substring = true)

    // Switch to Method 2 (Straight-Line Block-In - 10 steps)
    composeTestRule.onNodeWithTag("tutor_method_BLOCK_IN").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.activeTutorMethod == TutorMethod.BLOCK_IN &&
        viewModel.uiState.value.drawing.project.activeTutorStepIndex == 0
    }
    assertEquals(10, viewModel.uiState.value.drawing.project.visionAnalysis!!.blockInSteps.size)
    composeTestRule.onNodeWithTag("tutor_step_chip_9").performScrollTo().performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.activeTutorStepIndex == 9 }
    composeTestRule.onNodeWithTag("tutor_step_action").assertTextContains("step 10", substring = true)
    composeTestRule.onNodeWithTag("tutor_prev_button").performScrollTo().performClick()
    waitUntilIdleWithCondition { viewModel.uiState.value.drawing.project.activeTutorStepIndex == 8 }

    // Switch to Smart Layers (10) sub-tab and test toggle, lock, and opacity
    composeTestRule.onNodeWithTag("tutor_subtab_layers").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    SmartLayerType.entries.forEach { layerType ->
      composeTestRule.onNodeWithTag("smart_layer_card_${layerType.name}").performScrollTo().assertIsDisplayed()
    }

    val beforeBoundVis =
      viewModel.uiState.value.drawing.project.smartLayers
        .first { it.type == SmartLayerType.BOUNDING_BOX }
        .isVisible
    composeTestRule.onNodeWithTag("smart_layer_vis_BOUNDING_BOX").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.smartLayers
        .first { it.type == SmartLayerType.BOUNDING_BOX }
        .isVisible != beforeBoundVis
    }

    // Lock BOUNDING_BOX and verify visibility cannot be flipped while locked
    composeTestRule.onNodeWithTag("smart_layer_lock_BOUNDING_BOX").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.project.smartLayers
        .first { it.type == SmartLayerType.BOUNDING_BOX }
        .isLocked
    }
    val visWhileLocked =
      viewModel.uiState.value.drawing.project.smartLayers
        .first { it.type == SmartLayerType.BOUNDING_BOX }
        .isVisible
    composeTestRule.onNodeWithTag("smart_layer_vis_BOUNDING_BOX").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(
      visWhileLocked,
      viewModel.uiState.value.drawing.project.smartLayers
        .first { it.type == SmartLayerType.BOUNDING_BOX }
        .isVisible,
    )

    // Adjust opacity directly via coordinator & verify clamped persistence
    viewModel.drawingCoordinator.aiTutor.setSmartLayerOpacity(SmartLayerType.SHADOW_SHAPES, 0.42f)
    waitUntilIdleWithCondition {
      kotlin.math.abs(
        viewModel.uiState.value.drawing.project.smartLayers
          .first { it.type == SmartLayerType.SHADOW_SHAPES }
          .opacity - 0.42f
      ) < 0.01f
    }

    // Close AI Tutor Sheet and enter Drawing Canvas -> verify Tutor HUD, Smart Overlay, and Canvas Tutor Inspector Tab
    composeTestRule.onNodeWithTag("studio_ai_tutor_sheet_done").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_draw_canvas_button").performScrollTo().performClick()
    waitUntilIdleWithCondition {
      viewModel.uiState.value.drawing.destination == StudioDestination.DRAWING_CANVAS
    }

    composeTestRule.onNodeWithTag("canvas_tutor_step_hud").assertIsDisplayed()
    composeTestRule.onNodeWithTag("smart_overlay_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("canvas_quick_tutor_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("canvas_tab_tutor").assertIsDisplayed()
  }
}
