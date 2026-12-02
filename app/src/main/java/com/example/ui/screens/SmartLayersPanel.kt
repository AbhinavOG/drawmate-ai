package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SmartLayerState
import com.example.data.local.SmartLayerType
import kotlin.math.roundToInt

@Composable
fun SmartLayersPanel(
  smartLayers: List<SmartLayerState>,
  activeFocusLayers: Set<SmartLayerType>,
  showLightVector: Boolean,
  hasAnalysis: Boolean,
  onToggleVisibility: (SmartLayerType) -> Unit,
  onToggleLock: (SmartLayerType) -> Unit,
  onOpacityChange: (SmartLayerType, Float) -> Unit,
  onShowAll: () -> Unit,
  onHideAll: () -> Unit,
  onSpotlightStep: () -> Unit,
  onToggleLightVector: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "10 Smart Construction Layers",
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text =
            if (hasAnalysis) "Visually grounded to the active reference"
            else "Run Gemini Vision analysis to ground construction overlays",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      val visibleCount = smartLayers.count { it.isVisible }
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Text(
          text = "$visibleCount / 10 On",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilterChip(
        selected = showLightVector,
        onClick = onToggleLightVector,
        label = { Text("Light Ray") },
        leadingIcon = {
          Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        modifier = Modifier.testTag("smart_layer_light_vector_toggle"),
      )
      FilterChip(
        selected = false,
        onClick = onSpotlightStep,
        enabled = activeFocusLayers.isNotEmpty(),
        label = { Text("Step Focus") },
        leadingIcon = {
          Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        modifier = Modifier.testTag("smart_layer_spotlight_btn"),
      )
      FilterChip(
        selected = false,
        onClick = onShowAll,
        label = { Text("Show All") },
        modifier = Modifier.testTag("smart_layer_show_all"),
      )
      FilterChip(
        selected = false,
        onClick = onHideAll,
        label = { Text("Hide All") },
        modifier = Modifier.testTag("smart_layer_hide_all"),
      )
    }

    smartLayers.forEach { layer ->
      val isSpotlighted = layer.type in activeFocusLayers
      val accentColor = Color(layer.type.colorArgb)
      Surface(
        shape = MaterialTheme.shapes.medium,
        color =
          if (isSpotlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
          else MaterialTheme.colorScheme.surfaceContainerLow,
        border =
          BorderStroke(
            width = if (isSpotlighted) 1.5.dp else 1.dp,
            color =
              if (isSpotlighted) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outlineVariant,
          ),
        modifier = Modifier.fillMaxWidth().testTag("smart_layer_card_${layer.type.name}"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier.size(14.dp)
                  .clip(CircleShape)
                  .background(accentColor)
                  .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = layer.type.label,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (isSpotlighted) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                  ) {
                    Text(
                      text = "Step Focus",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              Text(
                text =
                  if (layer.primitives.isNotEmpty())
                    "${layer.type.subtitle} · ${layer.primitives.size} guides"
                  else layer.type.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = { onToggleVisibility(layer.type) },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("smart_layer_vis_${layer.type.name}"),
            ) {
              Icon(
                imageVector =
                  if (layer.isVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                contentDescription =
                  if (layer.isVisible) "Hide ${layer.type.label}" else "Show ${layer.type.label}",
                tint =
                  if (layer.isVisible) accentColor
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = { onToggleLock(layer.type) },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("smart_layer_lock_${layer.type.name}"),
            ) {
              Icon(
                imageVector =
                  if (layer.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription =
                  if (layer.isLocked) "Unlock ${layer.type.label}" else "Lock ${layer.type.label}",
                tint =
                  if (layer.isLocked) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Opacity ${(layer.opacity * 100f).roundToInt()}%",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
              value = layer.opacity.coerceIn(0.05f, 1f),
              onValueChange = { onOpacityChange(layer.type, it) },
              enabled = !layer.isLocked,
              valueRange = 0.05f..1.0f,
              modifier =
                Modifier.weight(1f)
                  .height(30.dp)
                  .testTag("smart_layer_opacity_${layer.type.name}"),
            )
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
  }
}
