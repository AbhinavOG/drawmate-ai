package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.ReferenceVisionAnalysis
import com.example.data.local.SmartLayerState
import com.example.data.local.SmartLayerType
import com.example.data.local.TutorAnalysisStatus
import com.example.data.local.TutorMethod
import com.example.data.local.TutorStep
import com.example.ui.components.ReferenceImage
import com.example.ui.drawing.SmartConstructionOverlay
import kotlin.math.roundToInt

private enum class TutorSubSection(val label: String) {
  STEP_TUTOR("Step Tutor"),
  SMART_LAYERS("Smart Layers (10)"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTutorPanel(
  reference: ReferenceItemEntity?,
  preparedBitmap: Bitmap?,
  analysisStatus: TutorAnalysisStatus,
  visionAnalysis: ReferenceVisionAnalysis?,
  smartLayers: List<SmartLayerState>,
  activeMethod: TutorMethod,
  activeStepIndex: Int,
  showStepDemo: Boolean,
  showLightVector: Boolean,
  autoSyncLayers: Boolean,
  onAnalyzeReference: () -> Unit,
  onSelectMethod: (TutorMethod) -> Unit,
  onGoToStep: (Int) -> Unit,
  onPrevStep: () -> Unit,
  onNextStep: () -> Unit,
  onToggleStepDemo: () -> Unit,
  onToggleLightVector: () -> Unit,
  onToggleAutoSyncLayers: () -> Unit,
  onToggleSmartLayerVisibility: (SmartLayerType) -> Unit,
  onToggleSmartLayerLock: (SmartLayerType) -> Unit,
  onSmartLayerOpacityChange: (SmartLayerType, Float) -> Unit,
  onShowAllSmartLayers: () -> Unit,
  onHideAllSmartLayers: () -> Unit,
  onSpotlightStepLayers: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var subSection by remember { mutableStateOf(TutorSubSection.STEP_TUTOR) }
  val isAnalyzing = analysisStatus is TutorAnalysisStatus.Analyzing

  val activeSteps = visionAnalysis?.stepsFor(activeMethod).orEmpty()
  val safeIndex = activeStepIndex.coerceIn(0, (activeSteps.size - 1).coerceAtLeast(0))
  val currentStep = activeSteps.getOrNull(safeIndex)
  val focusSet = currentStep?.focusLayers.orEmpty().toSet()

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Gemini Vision Header & Analyze Action
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text("Gemini Vision Drawing Tutor", style = MaterialTheme.typography.titleSmall)
              Text(
                text =
                  if (visionAnalysis != null) "Grounded analysis saved offline"
                  else "Detects subject, light, shadows, landmarks & guides",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onAnalyzeReference,
            enabled = !isAnalyzing && reference != null,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).testTag("tutor_analyze_button"),
          ) {
            Icon(
              imageVector =
                if (visionAnalysis == null) Icons.Outlined.AutoAwesome else Icons.Outlined.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text =
                when {
                  isAnalyzing -> "Analyzing..."
                  visionAnalysis == null -> "Analyze Reference"
                  else -> "Re-analyze Image"
                },
              maxLines = 1,
            )
          }
        }

        if (isAnalyzing) {
          LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().testTag("tutor_analyzing_indicator")
          )
          Text(
            text = "Inspecting proportions, light direction, shadows & 10 construction layers...",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Explicit Error Propagation Surface
    if (analysisStatus is TutorAnalysisStatus.Error) {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().testTag("tutor_error_banner"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.ErrorOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
              text = analysisStatus.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
          }
          OutlinedButton(
            onClick = onAnalyzeReference,
            modifier = Modifier.testTag("tutor_retry_button"),
          ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Retry Gemini Analysis")
          }
        }
      }
    }

    // Sub-section Switcher: Step Tutor vs 10 Smart Construction Layers
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TutorSubSection.entries.forEach { sec ->
        FilterChip(
          selected = subSection == sec,
          onClick = { subSection = sec },
          label = { Text(sec.label) },
          leadingIcon = {
            Icon(
              imageVector =
                if (sec == TutorSubSection.STEP_TUTOR) Icons.Outlined.School
                else Icons.Outlined.Layers,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          modifier =
            Modifier.weight(1f)
              .testTag(
                if (sec == TutorSubSection.STEP_TUTOR) "tutor_subtab_steps"
                else "tutor_subtab_layers"
              ),
        )
      }
    }

    if (subSection == TutorSubSection.SMART_LAYERS) {
      SmartLayersPanel(
        smartLayers = smartLayers,
        activeFocusLayers = focusSet,
        showLightVector = showLightVector,
        hasAnalysis = visionAnalysis != null,
        onToggleVisibility = onToggleSmartLayerVisibility,
        onToggleLock = onToggleSmartLayerLock,
        onOpacityChange = onSmartLayerOpacityChange,
        onShowAll = onShowAllSmartLayers,
        onHideAll = onHideAllSmartLayers,
        onSpotlightStep = onSpotlightStepLayers,
        onToggleLightVector = onToggleLightVector,
      )
      return@Column
    }

    if (visionAnalysis == null) {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text("Ready to Study", style = MaterialTheme.typography.titleSmall)
          Text(
            text =
              "Tap Analyze Reference above to unlock:\n• Subject, complexity & light direction detection\n• Grounded shadow shapes & anatomical landmarks\n• 10 toggleable, lockable Smart Construction Layers\n• Method 1 (Loomis · 11 steps) & Method 2 (Straight-Line Block-In · 10 steps)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      return@Column
    }

    // Detected Vision Insights Summary Card
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth().testTag("vision_analysis_summary"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("Vision Inspection", style = MaterialTheme.typography.titleSmall)
        Text(
          text = "Subject: ${visionAnalysis.subject}",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = "Complexity: ${visionAnalysis.complexity}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                Icons.Outlined.WbSunny,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text = visionAnalysis.lightDirection,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }
        if (visionAnalysis.shadowSummary.isNotBlank()) {
          Text(
            text = "Shadows: ${visionAnalysis.shadowSummary}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (visionAnalysis.landmarks.isNotEmpty()) {
          Text(
            text = "Landmarks (${visionAnalysis.landmarks.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            visionAnalysis.landmarks.forEach { lm ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    Icons.Outlined.Place,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = Color(SmartLayerType.LANDMARKS.colorArgb),
                  )
                  Text(
                    text =
                      "${lm.name} (${(lm.x * 100).roundToInt()}%, ${(lm.y * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Method 1 (Loomis - 11 Steps) vs Method 2 (Straight-Line Block-In - 10 Steps)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text("Tutor Method", style = MaterialTheme.typography.titleSmall)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TutorMethod.entries.forEach { method ->
          FilterChip(
            selected = activeMethod == method,
            onClick = { onSelectMethod(method) },
            label = {
              Text(method.shortLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.weight(1f).testTag("tutor_method_${method.name}"),
          )
        }
      }
      Text(
        text = activeMethod.subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Overlay & Layer Sync Controls
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = showStepDemo,
        onClick = onToggleStepDemo,
        label = { Text("Step Demo") },
        leadingIcon = {
          Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        modifier = Modifier.testTag("tutor_demo_toggle"),
      )
      FilterChip(
        selected = autoSyncLayers,
        onClick = onToggleAutoSyncLayers,
        label = { Text("Auto-Sync Layers") },
        leadingIcon = {
          Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        modifier = Modifier.testTag("tutor_auto_sync_toggle"),
      )
      FilterChip(
        selected = showLightVector,
        onClick = onToggleLightVector,
        label = { Text("Light Ray") },
        leadingIcon = {
          Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
        },
      )
    }

    // Step Progress Quick-Jump Chips
    if (activeSteps.isNotEmpty()) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        activeSteps.forEachIndexed { idx, step ->
          FilterChip(
            selected = idx == safeIndex,
            onClick = { onGoToStep(idx) },
            label = { Text("${step.stepNumber}") },
            modifier = Modifier.testTag("tutor_step_chip_$idx"),
          )
        }
      }
    }

    // Active Step Card with all 6 mandatory pedagogical sections + Navigation Controls
    if (currentStep != null) {
      TutorStepDetailCard(
        reference = reference,
        preparedBitmap = preparedBitmap,
        visionAnalysis = visionAnalysis,
        smartLayers = smartLayers,
        step = currentStep,
        stepIndex = safeIndex,
        totalSteps = activeSteps.size,
        showStepDemo = showStepDemo,
        showLightVector = showLightVector,
        onPrevStep = onPrevStep,
        onNextStep = onNextStep,
        onResetToFirst = { onGoToStep(0) },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TutorStepDetailCard(
  reference: ReferenceItemEntity?,
  preparedBitmap: Bitmap?,
  visionAnalysis: ReferenceVisionAnalysis,
  smartLayers: List<SmartLayerState>,
  step: TutorStep,
  stepIndex: Int,
  totalSteps: Int,
  showStepDemo: Boolean,
  showLightVector: Boolean,
  onPrevStep: () -> Unit,
  onNextStep: () -> Unit,
  onResetToFirst: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth().testTag("tutor_active_step_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Step ${step.stepNumber} of $totalSteps",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = step.title,
            style = MaterialTheme.typography.titleMedium,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = "${((stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1) * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      LinearProgressIndicator(
        progress = { ((stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1)).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth(),
      )

      // 1. Visual Demonstration (inline preview + spotlighted Smart Construction Layers + caption)
      Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().testTag("tutor_step_visual_demo"),
      ) {
        Text(
          text = "Visual Demonstration",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        if (reference != null) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(visionAnalysis.imageAspectRatio.coerceIn(0.6f, 1.8f))
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .testTag("tutor_visual_demo_preview"),
          ) {
            if (preparedBitmap != null && !preparedBitmap.isRecycled) {
              Image(
                bitmap = preparedBitmap.asImageBitmap(),
                contentDescription = "Step ${step.stepNumber} visual demonstration",
                contentScale = ContentScale.Fit,
                alpha = 0.72f,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              ReferenceImage(
                imagePath = reference.imagePath,
                contentDescription = "Step ${step.stepNumber} visual demonstration",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
              )
            }
            SmartConstructionOverlay(
              analysis = visionAnalysis,
              smartLayers = smartLayers,
              activeFocusLayers = step.focusLayers.toSet(),
              showStepDemo = showStepDemo,
              showLightVector = showLightVector,
              compactLabels = false,
              surfaceTag = "tutor_demo_overlay",
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          step.focusLayers.forEach { layerType ->
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = Color(layerType.colorArgb).copy(alpha = 0.14f),
              border = BorderStroke(1.dp, Color(layerType.colorArgb).copy(alpha = 0.45f)),
            ) {
              Text(
                text = layerType.label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(layerType.colorArgb),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
        if (step.visualDemoCaption.isNotBlank()) {
          Text(
            text = step.visualDemoCaption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // 2. Action
      StepPedagogyBlock(
        icon = Icons.Outlined.AutoAwesome,
        title = "Action",
        body = step.action,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        accentColor = MaterialTheme.colorScheme.primary,
        testTag = "tutor_step_action",
      )

      // 3. Explanation
      StepPedagogyBlock(
        icon = Icons.Outlined.School,
        title = "Explanation",
        body = step.explanation,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "tutor_step_explanation",
      )

      // 4. Hint
      StepPedagogyBlock(
        icon = Icons.Outlined.Lightbulb,
        title = "Hint",
        body = step.hint,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
        accentColor = MaterialTheme.colorScheme.tertiary,
        testTag = "tutor_step_hint",
      )

      // 5. Common Mistake
      StepPedagogyBlock(
        icon = Icons.Outlined.WarningAmber,
        title = "Common Mistake",
        body = step.commonMistake,
        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        accentColor = MaterialTheme.colorScheme.error,
        testTag = "tutor_step_mistake",
      )

      // 6. Accuracy Check
      StepPedagogyBlock(
        icon = Icons.Outlined.CheckCircle,
        title = "Accuracy Check",
        body = step.accuracyCheck,
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        accentColor = MaterialTheme.colorScheme.secondary,
        testTag = "tutor_step_accuracy",
      )

      // Navigation Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onPrevStep,
          enabled = stepIndex > 0,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).testTag("tutor_prev_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Prev")
        }

        OutlinedButton(
          onClick = onResetToFirst,
          enabled = stepIndex > 0,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.testTag("tutor_reset_step_button"),
        ) {
          Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset steps", modifier = Modifier.size(16.dp))
        }

        FilledTonalButton(
          onClick = onNextStep,
          enabled = stepIndex < totalSteps - 1,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).testTag("tutor_next_button"),
        ) {
          Text(if (stepIndex >= totalSteps - 1) "Complete" else "Next")
          Spacer(Modifier.width(4.dp))
          Icon(
            Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun StepPedagogyBlock(
  icon: ImageVector,
  title: String,
  body: String,
  containerColor: Color,
  accentColor: Color,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = containerColor,
    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag(testTag),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = accentColor,
        )
      }
      Text(
        text = body.ifBlank { "—" },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
