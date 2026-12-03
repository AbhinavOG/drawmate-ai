package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.ui.unit.sp
import com.example.data.local.BrushCategory
import com.example.data.local.BrushPresetEntity
import com.example.data.local.CanvasBackgroundPreset
import com.example.data.local.ColorPalette
import com.example.data.local.ColorSwatch
import com.example.data.local.CustomGridConfig
import androidx.compose.material.icons.outlined.Add
import com.example.data.local.DrawingLayerType
import com.example.data.local.DrawingTool
import com.example.data.local.GridDiagonalMode
import com.example.data.local.GridDisplayTarget
import com.example.data.local.GridLabelMode
import com.example.data.local.GridLearningStage
import com.example.data.local.GridLineStyle
import com.example.data.local.GridPreset
import com.example.data.local.LayerState
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.ReferenceVisionAnalysis
import com.example.data.local.SmartLayerState
import com.example.data.local.SmartLayerType
import com.example.data.local.StudioInkPalette
import com.example.data.local.TutorAnalysisStatus
import com.example.data.local.TutorMethod
import kotlin.math.roundToInt

enum class CanvasInspectorTab(val label: String) {
  BRUSH("Brush"),
  LAYERS("Layers"),
  GRID("Grid"),
  TUTOR("Tutor"),
  PAPER("Paper"),
}

@Composable
fun DrawingToolsStrip(
  activeTool: DrawingTool,
  activeColorArgb: Long,
  onSelectTool: (DrawingTool) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface)
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 10.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    DrawingTool.entries.forEach { tool ->
      val selected = tool == activeTool
      val tintColor =
        if (selected && tool.supportsColor) Color(activeColorArgb)
        else if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant

      Surface(
        onClick = { onSelectTool(tool) },
        shape = RoundedCornerShape(12.dp),
        color =
          if (selected) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surfaceContainerLow,
        border =
          BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outlineVariant,
          ),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("tool_${tool.name}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = iconForTool(tool),
            contentDescription = tool.label,
            tint = tintColor,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = tool.label,
            style = MaterialTheme.typography.labelLarge,
            color =
              if (selected) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
fun CanvasInspectorPanel(
  selectedTab: CanvasInspectorTab,
  onSelectTab: (CanvasInspectorTab) -> Unit,
  reference: ReferenceItemEntity?,
  preparedBitmap: Bitmap?,
  activeTool: DrawingTool,
  activeColorArgb: Long,
  brushSizeDp: Float,
  brushOpacity: Float,
  brushTexture: Float,
  brushHardness: Float,
  brushPresets: List<BrushPresetEntity>,
  colorPalettes: List<ColorPalette>,
  activeBrushPresetId: String?,
  activeColorSwatch: ColorSwatch?,
  activeLayer: DrawingLayerType,
  layers: List<LayerState>,
  backgroundPreset: CanvasBackgroundPreset,
  canvasRotationDegrees: Int,
  customGrid: CustomGridConfig,
  tutorAnalysisStatus: TutorAnalysisStatus,
  visionAnalysis: ReferenceVisionAnalysis?,
  smartLayers: List<SmartLayerState>,
  activeTutorMethod: TutorMethod,
  activeTutorStepIndex: Int,
  tutorShowStepDemo: Boolean,
  tutorShowLightVector: Boolean,
  tutorAutoSyncLayers: Boolean,
  onBrushSizeChange: (Float) -> Unit,
  onBrushOpacityChange: (Float) -> Unit,
  onBrushTextureChange: (Float) -> Unit,
  onBrushHardnessChange: (Float) -> Unit,
  onSelectColor: (Long) -> Unit,
  onSelectLayer: (DrawingLayerType) -> Unit,
  onToggleLayerVisibility: (DrawingLayerType) -> Unit,
  onToggleLayerLock: (DrawingLayerType) -> Unit,
  onSetLayerOpacity: (DrawingLayerType, Float) -> Unit,
  onSelectBackground: (CanvasBackgroundPreset) -> Unit,
  onRotateCanvas: () -> Unit,
  onClearActiveLayer: () -> Unit,
  onRequestClearAll: () -> Unit,
  onApplyGridPreset: (GridPreset) -> Unit,
  onSetGridDimensions: (Int, Int) -> Unit,
  onSelectGridDiagonal: (GridDiagonalMode) -> Unit,
  onGridCustomAngleChange: (Float) -> Unit,
  onSelectGridLabelMode: (GridLabelMode) -> Unit,
  onSelectGridColor: (Long) -> Unit,
  onGridOpacityChange: (Float) -> Unit,
  onGridThicknessChange: (Float) -> Unit,
  onSelectGridLineStyle: (GridLineStyle) -> Unit,
  onSelectGridDisplayTarget: (GridDisplayTarget) -> Unit,
  onToggleGridLock: () -> Unit,
  onToggleImageLock: () -> Unit,
  onToggleGridLearning: () -> Unit,
  onSelectGridLearningStage: (GridLearningStage) -> Unit,
  onStepGridLearning: () -> Unit,
  onToggleGridLearningAutoFade: () -> Unit,
  onAnalyzeReference: () -> Unit,
  onSelectTutorMethod: (TutorMethod) -> Unit,
  onGoToTutorStep: (Int) -> Unit,
  onPrevTutorStep: () -> Unit,
  onNextTutorStep: () -> Unit,
  onToggleTutorStepDemo: () -> Unit,
  onToggleTutorLightVector: () -> Unit,
  onToggleTutorAutoSyncLayers: () -> Unit,
  onToggleSmartLayerVisibility: (SmartLayerType) -> Unit,
  onToggleSmartLayerLock: (SmartLayerType) -> Unit,
  onSmartLayerOpacityChange: (SmartLayerType, Float) -> Unit,
  onShowAllSmartLayers: () -> Unit,
  onHideAllSmartLayers: () -> Unit,
  onSpotlightStepLayers: () -> Unit,
  onApplyBrushPreset: (BrushPresetEntity) -> Unit,
  onSaveBrushPreset: (String, BrushCategory) -> Unit,
  onDeleteBrushPreset: (String) -> Unit,
  onSetActiveColor: (ColorSwatch) -> Unit,
  onAddColorToPalette: (String, ColorSwatch) -> Unit,
  onCreateColorPalette: (String) -> Unit,
  onDeleteColorPalette: (String) -> Unit,
  onRemoveColorFromPalette: (String, String) -> Unit,
  onReorderPaletteSwatches: (String, List<String>) -> Unit,
  onApplyColorSwatch: (ColorSwatch) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.background(MaterialTheme.colorScheme.surface)) {
    TabRow(
      selectedTabIndex = selectedTab.ordinal,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      CanvasInspectorTab.entries.forEach { tab ->
        Tab(
          selected = selectedTab == tab,
          onClick = { onSelectTab(tab) },
          text = {
            Text(
              text = tab.label,
              fontSize = 11.sp,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          },
          icon = {
            Icon(
              imageVector =
                when (tab) {
                  CanvasInspectorTab.BRUSH -> Icons.Outlined.ColorLens
                  CanvasInspectorTab.LAYERS -> Icons.Outlined.Layers
                  CanvasInspectorTab.GRID -> Icons.Outlined.GridOn
                  CanvasInspectorTab.TUTOR -> Icons.Outlined.AutoAwesome
                  CanvasInspectorTab.PAPER -> Icons.Outlined.FormatColorFill
                },
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          modifier = Modifier.testTag("canvas_tab_${tab.name.lowercase()}"),
        )
      }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      when (selectedTab) {
        CanvasInspectorTab.BRUSH -> {
          BrushPropertiesSection(
            activeTool = activeTool,
            activeColorArgb = activeColorArgb,
            brushSizeDp = brushSizeDp,
            brushOpacity = brushOpacity,
            brushTexture = brushTexture,
            brushHardness = brushHardness,
            brushPresets = brushPresets,
            colorPalettes = colorPalettes,
            activeBrushPresetId = activeBrushPresetId,
            activeColorSwatch = activeColorSwatch,
            onBrushSizeChange = onBrushSizeChange,
            onBrushOpacityChange = onBrushOpacityChange,
            onBrushTextureChange = onBrushTextureChange,
            onBrushHardnessChange = onBrushHardnessChange,
            onSelectColor = onSelectColor,
            onApplyBrushPreset = onApplyBrushPreset,
            onSaveBrushPreset = onSaveBrushPreset,
            onDeleteBrushPreset = onDeleteBrushPreset,
            onSetActiveColor = onSetActiveColor,
            onAddColorToPalette = onAddColorToPalette,
            onCreateColorPalette = onCreateColorPalette,
            onDeleteColorPalette = onDeleteColorPalette,
            onRemoveColorFromPalette = onRemoveColorFromPalette,
            onReorderPaletteSwatches = onReorderPaletteSwatches,
            onApplyColorSwatch = onApplyColorSwatch,
          )
        }
        CanvasInspectorTab.LAYERS -> {
          LayersPanelSection(
            activeLayer = activeLayer,
            layers = layers,
            onSelectLayer = onSelectLayer,
            onToggleLayerVisibility = onToggleLayerVisibility,
            onToggleLayerLock = onToggleLayerLock,
            onSetLayerOpacity = onSetLayerOpacity,
          )
        }
        CanvasInspectorTab.GRID -> {
          GridControlPanel(
            config = customGrid,
            onApplyPreset = onApplyGridPreset,
            onSetDimensions = onSetGridDimensions,
            onSelectDiagonalMode = onSelectGridDiagonal,
            onCustomAngleChange = onGridCustomAngleChange,
            onSelectLabelMode = onSelectGridLabelMode,
            onSelectColor = onSelectGridColor,
            onOpacityChange = onGridOpacityChange,
            onThicknessChange = onGridThicknessChange,
            onSelectLineStyle = onSelectGridLineStyle,
            onSelectDisplayTarget = onSelectGridDisplayTarget,
            onToggleGridLock = onToggleGridLock,
            onToggleImageLock = onToggleImageLock,
            onToggleGridLearning = onToggleGridLearning,
            onSelectGridLearningStage = onSelectGridLearningStage,
            onStepGridLearning = onStepGridLearning,
            onToggleGridLearningAutoFade = onToggleGridLearningAutoFade,
          )
        }
        CanvasInspectorTab.TUTOR -> {
          AiTutorPanel(
            reference = reference,
            preparedBitmap = preparedBitmap,
            analysisStatus = tutorAnalysisStatus,
            visionAnalysis = visionAnalysis,
            smartLayers = smartLayers,
            activeMethod = activeTutorMethod,
            activeStepIndex = activeTutorStepIndex,
            showStepDemo = tutorShowStepDemo,
            showLightVector = tutorShowLightVector,
            autoSyncLayers = tutorAutoSyncLayers,
            onAnalyzeReference = onAnalyzeReference,
            onSelectMethod = onSelectTutorMethod,
            onGoToStep = onGoToTutorStep,
            onPrevStep = onPrevTutorStep,
            onNextStep = onNextTutorStep,
            onToggleStepDemo = onToggleTutorStepDemo,
            onToggleLightVector = onToggleTutorLightVector,
            onToggleAutoSyncLayers = onToggleTutorAutoSyncLayers,
            onToggleSmartLayerVisibility = onToggleSmartLayerVisibility,
            onToggleSmartLayerLock = onToggleSmartLayerLock,
            onSmartLayerOpacityChange = onSmartLayerOpacityChange,
            onShowAllSmartLayers = onShowAllSmartLayers,
            onHideAllSmartLayers = onHideAllSmartLayers,
            onSpotlightStepLayers = onSpotlightStepLayers,
          )
        }
        CanvasInspectorTab.PAPER -> {
          PaperAndCanvasSection(
            backgroundPreset = backgroundPreset,
            canvasRotationDegrees = canvasRotationDegrees,
            activeLayer = activeLayer,
            onSelectBackground = onSelectBackground,
            onRotateCanvas = onRotateCanvas,
            onClearActiveLayer = onClearActiveLayer,
            onRequestClearAll = onRequestClearAll,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrushPropertiesSection(
  activeTool: DrawingTool,
  activeColorArgb: Long,
  brushSizeDp: Float,
  brushOpacity: Float,
  brushTexture: Float,
  brushHardness: Float,
  brushPresets: List<BrushPresetEntity>,
  colorPalettes: List<ColorPalette>,
  activeBrushPresetId: String?,
  activeColorSwatch: ColorSwatch?,
  onBrushSizeChange: (Float) -> Unit,
  onBrushOpacityChange: (Float) -> Unit,
  onBrushTextureChange: (Float) -> Unit,
  onBrushHardnessChange: (Float) -> Unit,
  onSelectColor: (Long) -> Unit,
  onApplyBrushPreset: (BrushPresetEntity) -> Unit,
  onSaveBrushPreset: (String, BrushCategory) -> Unit,
  onDeleteBrushPreset: (String) -> Unit,
  onSetActiveColor: (ColorSwatch) -> Unit,
  onAddColorToPalette: (String, ColorSwatch) -> Unit,
  onCreateColorPalette: (String) -> Unit,
  onDeleteColorPalette: (String) -> Unit,
  onRemoveColorFromPalette: (String, String) -> Unit,
  onReorderPaletteSwatches: (String, List<String>) -> Unit,
  onApplyColorSwatch: (ColorSwatch) -> Unit,
) {
  TabRow(
    selectedTabIndex = if (activeTool.supportsColor) 1 else 0,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Tab(
      text = { Text("Brush Settings") },
      icon = { Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(16.dp)) },
      selected = !activeTool.supportsColor,
      onClick = { /* handled by parent */ },
      modifier = Modifier.testTag("brush_settings_tab"),
    )
    Tab(
      text = { Text("Color Palettes") },
      icon = { Icon(Icons.Outlined.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp)) },
      selected = activeTool.supportsColor,
      onClick = { /* handled by parent */ },
      modifier = Modifier.testTag("color_palettes_tab"),
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Brush Presets",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        brushPresets.forEach { preset ->
          val selected = preset.id == activeBrushPresetId
          Box(
            modifier =
              Modifier.size(60.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(preset.colorArgb.toInt()))
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                  shape = RoundedCornerShape(8.dp),
                )
                .clickable { onApplyBrushPreset(preset) }
                .testTag("brush_preset_${preset.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(2.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = preset.name.take(8),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = Color.White,
              )
              Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(12.dp),
              )
            }
          }
        }
      }
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Tool Settings",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      ToolSliderRow(
        label = "Size",
        valueText = "${brushSizeDp.roundToInt()} pt",
        value = brushSizeDp,
        valueRange = 1f..64f,
        onValueChange = onBrushSizeChange,
        testTag = "canvas_size_slider",
      )
      ToolSliderRow(
        label = "Opacity",
        valueText = "${(brushOpacity * 100f).roundToInt()}%",
        value = brushOpacity,
        valueRange = 0.05f..1f,
        onValueChange = onBrushOpacityChange,
        testTag = "canvas_opacity_slider",
      )
      ToolSliderRow(
        label = "Hardness",
        valueText = "${(brushHardness * 100f).roundToInt()}%",
        value = brushHardness,
        valueRange = 0f..1f,
        onValueChange = onBrushHardnessChange,
        testTag = "canvas_hardness_slider",
      )
      ToolSliderRow(
        label = "Texture",
        valueText = "${(brushTexture * 100f).roundToInt()}%",
        value = brushTexture,
        valueRange = 0f..1f,
        onValueChange = onBrushTextureChange,
        testTag = "canvas_texture_slider",
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Color Studio",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StudioInkPalette.colors.forEachIndexed { index, (name, argb) ->
          val selected = argb == activeColorArgb
          Box(
            modifier =
              Modifier.size(40.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                  shape = CircleShape,
                )
                .clickable {
                  val swatch = ColorSwatch(
                    id = "ink_$index",
                    name = name,
                    colorArgb = argb,
                    paletteId = null,
                    order = index,
                  )
                  onSetActiveColor(swatch)
                }
                .testTag("ink_color_$index"),
            contentAlignment = Alignment.Center,
          ) {
            if (selected) {
              Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "$name selected",
                tint = if (argb == 0xFFFAF8F5) Color(0xFF1C1B19) else Color.White,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      colorPalettes.forEach { palette ->
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = palette.name,
              style = MaterialTheme.typography.titleSmall,
            )
            OutlinedButton(
              onClick = { onDeleteColorPalette(palette.id) },
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
              modifier = Modifier.testTag("delete_palette_${palette.id}"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteSweep,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
              )
              Text("Delete")
            }
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            palette.swatches.forEach { swatch ->
              val selected = activeColorSwatch?.id == swatch.id
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .clip(CircleShape)
                    .background(Color(swatch.colorArgb.toInt()))
                    .border(
                      width = if (selected) 3.dp else 1.dp,
                      color =
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                      shape = CircleShape,
                    )
                    .clickable { onApplyColorSwatch(swatch) }
                    .testTag("swatch_${swatch.id}"),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                  .clickable {
                    val swatch = ColorSwatch(
                      id = "custom_${System.nanoTime()}",
                      name = "Custom",
                      colorArgb = activeColorArgb,
                      paletteId = palette.id,
                      order = palette.swatches.size,
                    )
                    onAddColorToPalette(palette.id, swatch)
                  },
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Add,
                  contentDescription = "Add color to palette",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LayersPanelSection(
  activeLayer: DrawingLayerType,
  layers: List<LayerState>,
  onSelectLayer: (DrawingLayerType) -> Unit,
  onToggleLayerVisibility: (DrawingLayerType) -> Unit,
  onToggleLayerLock: (DrawingLayerType) -> Unit,
  onSetLayerOpacity: (DrawingLayerType, Float) -> Unit,
) {
  Text(
    text = "4-Stage Drawing Stack (Top → Base)",
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )

  // Display top-most layer (Details) down to base layer (Construction)
  layers.reversed().forEach { layerState ->
    val isActive = layerState.type == activeLayer
    Surface(
      onClick = { onSelectLayer(layerState.type) },
      shape = MaterialTheme.shapes.medium,
      color =
        if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
      border =
        BorderStroke(
          width = if (isActive) 1.5.dp else 1.dp,
          color =
            if (isActive) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant,
        ),
      modifier = Modifier.fillMaxWidth().testTag("layer_row_${layerState.type.name}"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = layerState.type.label,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
            )
            Text(
              text = layerState.type.subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = { onToggleLayerVisibility(layerState.type) },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("layer_vis_${layerState.type.name}"),
          ) {
            Icon(
              imageVector =
                if (layerState.isVisible) Icons.Outlined.Visibility
                else Icons.Outlined.VisibilityOff,
              contentDescription =
                if (layerState.isVisible) "Hide ${layerState.type.label}"
                else "Show ${layerState.type.label}",
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = { onToggleLayerLock(layerState.type) },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("layer_lock_${layerState.type.name}"),
          ) {
            Icon(
              imageVector =
                if (layerState.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
              contentDescription =
                if (layerState.isLocked) "Unlock ${layerState.type.label}"
                else "Lock ${layerState.type.label}",
              tint =
                if (layerState.isLocked) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        if (isActive) {
          ToolSliderRow(
            label = "Layer Opacity",
            valueText = "${(layerState.opacity * 100f).roundToInt()}%",
            value = layerState.opacity,
            valueRange = 0.05f..1f,
            onValueChange = { onSetLayerOpacity(layerState.type, it) },
            testTag = "layer_opacity_${layerState.type.name}",
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaperAndCanvasSection(
  backgroundPreset: CanvasBackgroundPreset,
  canvasRotationDegrees: Int,
  activeLayer: DrawingLayerType,
  onSelectBackground: (CanvasBackgroundPreset) -> Unit,
  onRotateCanvas: () -> Unit,
  onClearActiveLayer: () -> Unit,
  onRequestClearAll: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = "Studio Paper Surface",
      style = MaterialTheme.typography.titleSmall,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CanvasBackgroundPreset.entries.forEach { preset ->
        val selected = preset == backgroundPreset
        FilterChip(
          selected = selected,
          onClick = { onSelectBackground(preset) },
          label = { Text(preset.label) },
          leadingIcon = {
            Box(
              modifier =
                Modifier.size(16.dp)
                  .clip(CircleShape)
                  .background(Color(preset.colorArgb))
                  .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
          },
          modifier = Modifier.testTag("bg_preset_${preset.name}"),
        )
      }
    }
  }

  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("Canvas Orientation & Cleanup", style = MaterialTheme.typography.titleSmall)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onRotateCanvas,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.weight(1f).testTag("paper_rotate_button"),
      ) {
        Icon(Icons.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Rotate (${canvasRotationDegrees}°)")
      }
      OutlinedButton(
        onClick = onClearActiveLayer,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.weight(1f).testTag("paper_clear_layer_button"),
      ) {
        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Clear ${activeLayer.label}")
      }
    }
    OutlinedButton(
      onClick = onRequestClearAll,
      modifier = Modifier.fillMaxWidth().testTag("paper_clear_all_button"),
    ) {
      Text("Clear Entire Canvas")
    }
  }
}

@Composable
private fun ToolSliderRow(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  testTag: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(label, style = MaterialTheme.typography.bodyMedium)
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
      modifier = Modifier.height(34.dp).testTag(testTag),
    )
  }
}

private fun iconForTool(tool: DrawingTool): ImageVector =
  when (tool) {
    DrawingTool.PENCIL -> Icons.Outlined.Create
    DrawingTool.PEN -> Icons.Outlined.Draw
    DrawingTool.BALLPOINT -> Icons.Outlined.Edit
    DrawingTool.CHARCOAL -> Icons.Outlined.Grain
    DrawingTool.SOFT_PENCIL -> Icons.Outlined.Gesture
    DrawingTool.HARD_PENCIL -> Icons.Outlined.Create
    DrawingTool.BRUSH -> Icons.Outlined.Brush
    DrawingTool.MARKER -> Icons.Outlined.FormatColorFill
    DrawingTool.ERASER -> Icons.Outlined.AutoFixHigh
  }
