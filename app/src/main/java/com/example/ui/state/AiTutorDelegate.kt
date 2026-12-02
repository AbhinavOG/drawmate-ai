package com.example.ui.state

import android.app.Application
import com.example.data.ai.VisionTutorService
import com.example.data.local.DrawingProjectData
import com.example.data.local.ImagePrepConfig
import com.example.data.local.ImagePrepRenderer
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.SmartLayerState
import com.example.data.local.SmartLayerType
import com.example.data.local.TutorAnalysisStatus
import com.example.data.local.TutorMethod
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AiTutorController(
  private val application: Application,
  private val visionTutorService: VisionTutorService,
  private val scope: CoroutineScope,
  private val getState: () -> DrawingUiState,
  private val updateUiState: ((DrawingUiState) -> DrawingUiState) -> Unit,
  private val mutateProject: (Boolean, (DrawingProjectData) -> DrawingProjectData) -> Unit,
  private val onPostStatus: (String) -> Unit,
) {
  private var analysisJob: Job? = null

  fun cancelActiveAnalysis() {
    analysisJob?.cancel()
    analysisJob = null
  }

  fun syncStatusFromProject(project: DrawingProjectData) {
    val analysis = project.visionAnalysis
    updateUiState {
      it.copy(
        tutorAnalysisStatus =
          if (analysis != null) TutorAnalysisStatus.Ready(analysis) else TutorAnalysisStatus.Idle
      )
    }
  }

  fun analyzeReference(reference: ReferenceItemEntity?, prepConfig: ImagePrepConfig) {
    if (reference == null) {
      onPostStatus("Select a reference image first")
      return
    }
    analysisJob?.cancel()
    analysisJob =
      scope.launch {
        updateUiState { it.copy(tutorAnalysisStatus = TutorAnalysisStatus.Analyzing) }
        try {
          val cached = getState().preparedBitmap
          val bitmap =
            if (cached != null && !cached.isRecycled) {
              cached
            } else {
              ImagePrepRenderer.loadPreparedBitmap(
                context = application,
                imagePath = reference.imagePath,
                prep = prepConfig,
                maxEdge = 1024,
              )
            }
          if (bitmap == null) {
            updateUiState {
              it.copy(
                tutorAnalysisStatus =
                  TutorAnalysisStatus.Error("Could not decode reference image for analysis.")
              )
            }
            return@launch
          }

          val bundle =
            visionTutorService.analyzeReference(
              bitmap = bitmap,
              referenceTitle = reference.title,
              categoryHint = reference.category,
            )

          mutateProject(false) { proj ->
            val currentMap = proj.smartLayers.associateBy { it.type }
            val mergedLayers =
              bundle.smartLayers.map { incoming ->
                val prev = currentMap[incoming.type]
                if (prev != null && prev.isLocked) {
                  prev.copy(primitives = incoming.primitives)
                } else {
                  incoming
                }
              }
            val activeSteps = bundle.analysis.stepsFor(proj.activeTutorMethod)
            val stepFocus = activeSteps.firstOrNull()?.focusLayers.orEmpty().toSet()
            val syncedLayers =
              if (proj.tutorAutoSyncLayers && stepFocus.isNotEmpty()) {
                applyStepVisibility(mergedLayers, stepFocus)
              } else {
                mergedLayers
              }
            proj.copy(
              visionAnalysis = bundle.analysis,
              smartLayers = syncedLayers,
              activeTutorStepIndex = 0,
            )
          }

          updateUiState {
            it.copy(tutorAnalysisStatus = TutorAnalysisStatus.Ready(bundle.analysis))
          }
          onPostStatus("Gemini Vision analysis ready")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          val msg = e.localizedMessage ?: "Gemini Vision analysis failed."
          updateUiState { it.copy(tutorAnalysisStatus = TutorAnalysisStatus.Error(msg)) }
          onPostStatus("Vision analysis error")
        }
      }
  }

  fun selectTutorMethod(method: TutorMethod) {
    mutateProject(false) { proj ->
      val steps = proj.visionAnalysis?.stepsFor(method).orEmpty()
      val focus = steps.firstOrNull()?.focusLayers.orEmpty().toSet()
      val nextLayers =
        if (proj.tutorAutoSyncLayers && focus.isNotEmpty()) {
          applyStepVisibility(proj.smartLayers, focus)
        } else {
          proj.smartLayers
        }
      proj.copy(
        activeTutorMethod = method,
        activeTutorStepIndex = 0,
        smartLayers = nextLayers,
      )
    }
  }

  fun goToTutorStep(index: Int) {
    mutateProject(false) { proj ->
      val steps = proj.visionAnalysis?.stepsFor(proj.activeTutorMethod).orEmpty()
      if (steps.isEmpty()) return@mutateProject proj
      val clamped = index.coerceIn(0, steps.lastIndex)
      val focus = steps[clamped].focusLayers.toSet()
      val nextLayers =
        if (proj.tutorAutoSyncLayers && focus.isNotEmpty()) {
          applyStepVisibility(proj.smartLayers, focus)
        } else {
          proj.smartLayers
        }
      proj.copy(activeTutorStepIndex = clamped, smartLayers = nextLayers)
    }
  }

  fun nextTutorStep() {
    val proj = getState().project
    val steps = proj.visionAnalysis?.stepsFor(proj.activeTutorMethod).orEmpty()
    if (steps.isEmpty()) return
    goToTutorStep((proj.activeTutorStepIndex + 1).coerceAtMost(steps.lastIndex))
  }

  fun prevTutorStep() {
    val proj = getState().project
    goToTutorStep((proj.activeTutorStepIndex - 1).coerceAtLeast(0))
  }

  fun toggleTutorStepDemo() {
    mutateProject(false) { it.copy(tutorShowStepDemo = !it.tutorShowStepDemo) }
  }

  fun toggleTutorLightVector() {
    mutateProject(false) { it.copy(tutorShowLightVector = !it.tutorShowLightVector) }
  }

  fun toggleTutorAutoSyncLayers() {
    mutateProject(false) { proj ->
      val nextAuto = !proj.tutorAutoSyncLayers
      if (nextAuto) {
        val steps = proj.visionAnalysis?.stepsFor(proj.activeTutorMethod).orEmpty()
        val currentStep = steps.getOrNull(proj.activeTutorStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0)))
        val focus = currentStep?.focusLayers.orEmpty().toSet()
        proj.copy(
          tutorAutoSyncLayers = true,
          smartLayers = if (focus.isNotEmpty()) applyStepVisibility(proj.smartLayers, focus) else proj.smartLayers,
        )
      } else {
        proj.copy(tutorAutoSyncLayers = false)
      }
    }
  }

  fun toggleSmartLayerVisibility(type: SmartLayerType) {
    val layer = getState().project.smartLayers.find { it.type == type } ?: return
    if (layer.isLocked) {
      onPostStatus("${type.label} layer is locked — unlock to change")
      return
    }
    mutateProject(false) { proj ->
      proj.copy(
        smartLayers =
          proj.smartLayers.map {
            if (it.type == type) it.copy(isVisible = !it.isVisible) else it
          }
      )
    }
  }

  fun toggleSmartLayerLock(type: SmartLayerType) {
    mutateProject(false) { proj ->
      proj.copy(
        smartLayers =
          proj.smartLayers.map {
            if (it.type == type) it.copy(isLocked = !it.isLocked) else it
          }
      )
    }
  }

  fun setSmartLayerOpacity(type: SmartLayerType, opacity: Float) {
    val layer = getState().project.smartLayers.find { it.type == type } ?: return
    if (layer.isLocked) return
    mutateProject(false) { proj ->
      proj.copy(
        smartLayers =
          proj.smartLayers.map {
            if (it.type == type) it.copy(opacity = opacity.coerceIn(0.05f, 1.0f)) else it
          }
      )
    }
  }

  fun setAllSmartLayersVisible(visible: Boolean) {
    mutateProject(false) { proj ->
      proj.copy(
        smartLayers =
          proj.smartLayers.map { layer ->
            if (layer.isLocked) layer else layer.copy(isVisible = visible)
          }
      )
    }
  }

  fun spotlightCurrentStepLayers() {
    mutateProject(false) { proj ->
      val steps = proj.visionAnalysis?.stepsFor(proj.activeTutorMethod).orEmpty()
      val step = steps.getOrNull(proj.activeTutorStepIndex) ?: return@mutateProject proj
      val focus = step.focusLayers.toSet()
      proj.copy(smartLayers = applyStepVisibility(proj.smartLayers, focus))
    }
  }

  private fun applyStepVisibility(
    layers: List<SmartLayerState>,
    focus: Set<SmartLayerType>,
  ): List<SmartLayerState> =
    layers.map { layer ->
      if (layer.isLocked) {
        layer
      } else {
        layer.copy(isVisible = layer.type in focus)
      }
    }
}
