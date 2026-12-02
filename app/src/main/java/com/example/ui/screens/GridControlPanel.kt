package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomGridConfig
import com.example.data.local.GridDiagonalMode
import com.example.data.local.GridDisplayTarget
import com.example.data.local.GridLabelMode
import com.example.data.local.GridLearningStage
import com.example.data.local.GridLineStyle
import com.example.data.local.GridPreset
import com.example.data.local.StudioGridColorPalette
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GridControlPanel(
  config: CustomGridConfig,
  onApplyPreset: (GridPreset) -> Unit,
  onSetDimensions: (rows: Int, cols: Int) -> Unit,
  onSelectDiagonalMode: (GridDiagonalMode) -> Unit,
  onCustomAngleChange: (Float) -> Unit,
  onSelectLabelMode: (GridLabelMode) -> Unit,
  onSelectColor: (Long) -> Unit,
  onOpacityChange: (Float) -> Unit,
  onThicknessChange: (Float) -> Unit,
  onSelectLineStyle: (GridLineStyle) -> Unit,
  onSelectDisplayTarget: (GridDisplayTarget) -> Unit,
  onToggleGridLock: () -> Unit,
  onToggleImageLock: () -> Unit,
  onToggleGridLearning: () -> Unit,
  onSelectGridLearningStage: (GridLearningStage) -> Unit,
  onStepGridLearning: () -> Unit,
  onToggleGridLearningAutoFade: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val controlsEnabled = !config.isGridLocked

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Header & Alignment Locks (Lock Grid / Lock Image)
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              Icons.Outlined.GridOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Studio Grid · ${config.summaryLabel}",
              style = MaterialTheme.typography.titleSmall,
            )
          }
          Text(
            text = "${(config.effectiveAlpha() * 100f).roundToInt()}% visible",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = config.isGridLocked,
            onClick = onToggleGridLock,
            label = { Text(if (config.isGridLocked) "Grid Locked" else "Lock Grid", maxLines = 1) },
            leadingIcon = {
              Icon(
                imageVector = if (config.isGridLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.weight(1f).testTag("grid_lock_toggle"),
          )
          FilterChip(
            selected = config.isImageLocked,
            onClick = onToggleImageLock,
            label = { Text(if (config.isImageLocked) "Image Locked" else "Lock Image", maxLines = 1) },
            leadingIcon = {
              Icon(
                imageVector = if (config.isImageLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.weight(1f).testTag("image_lock_toggle"),
          )
        }

        if (config.isGridLocked) {
          Text(
            text = "Grid settings are locked to preserve alignment. Tap \"Grid Locked\" above to edit.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Remaining controls honor isGridLocked
    Column(
      modifier = Modifier.fillMaxWidth().alpha(if (controlsEnabled) 1f else 0.55f),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 2. Display Target (Reference Only / Canvas Only / Both Synced)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            Icons.Outlined.Visibility,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Display Target",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          GridDisplayTarget.entries.forEach { target ->
            FilterChip(
              selected = config.displayTarget == target,
              onClick = { onSelectDisplayTarget(target) },
              enabled = controlsEnabled,
              label = { Text(target.label) },
              modifier = Modifier.testTag("grid_target_${target.name}"),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // 3. Presets (Off, 2x2, 3x3, 4x4, 5x5, 8x8, 10x10, Custom)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Grid Presets",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          GridPreset.entries.forEach { preset ->
            val selected =
              if (preset == GridPreset.OFF) !config.enabled || config.preset == GridPreset.OFF
              else config.enabled && config.preset == preset
            FilterChip(
              selected = selected,
              onClick = { onApplyPreset(preset) },
              enabled = controlsEnabled,
              label = { Text(preset.label) },
              modifier = Modifier.testTag("grid_preset_${preset.name}"),
            )
          }
        }
      }

      // 4. Custom Rows & Columns (e.g. 7x12, 12x16, 15x20 or +/- stepper 1..24)
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Custom Rows × Columns (${config.safeRows} × ${config.safeColumns})",
            style = MaterialTheme.typography.labelLarge,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DimensionStepper(
              label = "Rows",
              value = config.safeRows,
              enabled = controlsEnabled,
              onDecrement = { onSetDimensions(config.safeRows - 1, config.safeColumns) },
              onIncrement = { onSetDimensions(config.safeRows + 1, config.safeColumns) },
              decTag = "grid_rows_dec",
              incTag = "grid_rows_inc",
              modifier = Modifier.weight(1f),
            )
            DimensionStepper(
              label = "Columns",
              value = config.safeColumns,
              enabled = controlsEnabled,
              onDecrement = { onSetDimensions(config.safeRows, config.safeColumns - 1) },
              onIncrement = { onSetDimensions(config.safeRows, config.safeColumns + 1) },
              decTag = "grid_cols_dec",
              incTag = "grid_cols_inc",
              modifier = Modifier.weight(1f),
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CustomGridConfig.customAspectPresets.forEach { (r, c) ->
              val isSelected = config.enabled && config.safeRows == r && config.safeColumns == c
              FilterChip(
                selected = isSelected,
                onClick = { onSetDimensions(r, c) },
                enabled = controlsEnabled,
                label = { Text("${r}×${c}") },
                modifier = Modifier.testTag("grid_custom_${r}x${c}"),
              )
            }
          }
        }
      }

      // 5. Diagonal Grid Options
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Diagonal Armature",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          GridDiagonalMode.entries.forEach { mode ->
            FilterChip(
              selected = config.diagonalMode == mode,
              onClick = { onSelectDiagonalMode(mode) },
              enabled = controlsEnabled,
              label = { Text(mode.label) },
              modifier = Modifier.testTag("grid_diag_${mode.name}"),
            )
          }
        }

        if (config.diagonalMode == GridDiagonalMode.CUSTOM_ANGLE) {
          GridSliderRow(
            label = "Custom Diagonal Angle",
            valueText = "${config.customAngleDegrees.roundToInt()}°",
            value = config.customAngleDegrees,
            valueRange = -85f..85f,
            enabled = controlsEnabled,
            onValueChange = onCustomAngleChange,
            testTag = "grid_angle_slider",
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // 6. Row & Column Labels (Numbers / Letters)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Row & Column Labels",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          GridLabelMode.entries.forEach { mode ->
            FilterChip(
              selected = config.labelMode == mode,
              onClick = { onSelectLabelMode(mode) },
              enabled = controlsEnabled,
              label = { Text(mode.label) },
              modifier = Modifier.testTag("grid_label_${mode.name}"),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // 7. Line Style, Color, Opacity & Thickness
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Line Style & Appearance",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GridLineStyle.entries.forEach { style ->
            FilterChip(
              selected = config.lineStyle == style,
              onClick = { onSelectLineStyle(style) },
              enabled = controlsEnabled,
              label = { Text(style.label) },
              modifier = Modifier.weight(1f).testTag("grid_style_${style.name}"),
            )
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StudioGridColorPalette.colors.forEachIndexed { index, (name, argb) ->
            val selected = config.colorArgb == argb
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(
                    width = if (selected) 3.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                  )
                  .clickable(enabled = controlsEnabled) { onSelectColor(argb) }
                  .testTag("grid_color_$index"),
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Outlined.Check,
                  contentDescription = "$name selected",
                  tint = if (argb == 0xFFFDFCF9) Color(0xFF1F1E1B) else Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        GridSliderRow(
          label = "Grid Opacity",
          valueText = "${(config.opacity * 100f).roundToInt()}%",
          value = config.opacity,
          valueRange = 0.05f..1.0f,
          enabled = controlsEnabled,
          onValueChange = onOpacityChange,
          testTag = "grid_opacity_slider",
        )

        GridSliderRow(
          label = "Line Thickness",
          valueText = "${"%.1f".format(config.thicknessDp)} dp",
          value = config.thicknessDp,
          valueRange = 0.5f..4.0f,
          enabled = controlsEnabled,
          onValueChange = onThicknessChange,
          testTag = "grid_thickness_slider",
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // 8. Grid Learning Mode (Gradual grid opacity decrease across practice stages)
      Surface(
        shape = MaterialTheme.shapes.medium,
        color =
          if (config.gridLearningEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
          else MaterialTheme.colorScheme.surfaceContainerLow,
        border =
          BorderStroke(
            width = if (config.gridLearningEnabled) 1.5.dp else 1.dp,
            color =
              if (config.gridLearningEnabled) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outlineVariant,
          ),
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
                modifier = Modifier.size(18.dp),
              )
              Column {
                Text(
                  text = "Grid Learning Mode",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Gradually reduces grid opacity across practice stages",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Switch(
              checked = config.gridLearningEnabled,
              enabled = controlsEnabled,
              onCheckedChange = { onToggleGridLearning() },
              modifier = Modifier.testTag("grid_learning_toggle"),
            )
          }

          if (config.gridLearningEnabled) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Auto-Fade as you draw strokes",
                style = MaterialTheme.typography.bodySmall,
              )
              Switch(
                checked = config.gridLearningAutoFade,
                enabled = controlsEnabled,
                onCheckedChange = { onToggleGridLearningAutoFade() },
                modifier = Modifier.testTag("grid_learning_autofade_toggle"),
              )
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              GridLearningStage.entries.forEach { stage ->
                FilterChip(
                  selected = config.gridLearningStage == stage,
                  onClick = { onSelectGridLearningStage(stage) },
                  enabled = controlsEnabled,
                  label = { Text("${stage.ordinal + 1} · ${stage.shortLabel}") },
                  modifier = Modifier.testTag("grid_learning_stage_${stage.name}"),
                )
              }
            }

            FilledTonalButton(
              onClick = onStepGridLearning,
              enabled = controlsEnabled,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier.fillMaxWidth().testTag("grid_learning_step_button"),
            ) {
              Text("Step Fade Stage (${config.gridLearningStage.label})")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DimensionStepper(
  label: String,
  value: Int,
  enabled: Boolean,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  decTag: String,
  incTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = onDecrement,
        enabled = enabled && value > CustomGridConfig.MIN_GRID_DIVISIONS,
        modifier = Modifier.minimumInteractiveComponentSize().testTag(decTag),
      ) {
        Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(16.dp))
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = value.toString(),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = onIncrement,
        enabled = enabled && value < CustomGridConfig.MAX_GRID_DIVISIONS,
        modifier = Modifier.minimumInteractiveComponentSize().testTag(incTag),
      ) {
        Icon(Icons.Outlined.Add, contentDescription = "Increase $label", modifier = Modifier.size(16.dp))
      }
    }
  }
}

@Composable
private fun GridSliderRow(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  enabled: Boolean,
  onValueChange: (Float) -> Unit,
  testTag: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(label, style = MaterialTheme.typography.bodySmall)
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Slider(
      value = value.coerceIn(valueRange.start, valueRange.endInclusive),
      onValueChange = onValueChange,
      valueRange = valueRange,
      enabled = enabled,
      modifier = Modifier.height(34.dp).testTag(testTag),
    )
  }
}
