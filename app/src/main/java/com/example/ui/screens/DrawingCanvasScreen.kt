package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.RemoveRedEye
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.BrushCategory
import com.example.data.local.BrushPresetEntity
import com.example.data.local.CanvasBackgroundPreset
import com.example.data.local.CanvasExportResult
import com.example.data.local.ColorSwatch
import com.example.data.local.DrawingLayerType
import com.example.data.local.DrawingStroke
import com.example.data.local.DrawingTool
import com.example.data.local.GridDiagonalMode
import com.example.data.local.GridDisplayTarget
import com.example.data.local.GridLabelMode
import com.example.data.local.GridLearningStage
import com.example.data.local.GridLineStyle
import com.example.data.local.GridPreset
import com.example.data.local.LearningGuideStage
import com.example.data.local.PracticeMode
import com.example.data.local.ReferenceItemEntity
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.ReferenceImage
import com.example.ui.drawing.CustomGridOverlay
import com.example.ui.drawing.DrawingCanvasView
import com.example.ui.drawing.GridSurfaceKind
import com.example.ui.state.AutosaveStatus
import com.example.ui.state.DrawingUiState
import com.example.data.local.SmartLayerType
import com.example.data.local.TutorMethod
import com.example.ui.drawing.SmartConstructionOverlay
import com.example.ui.state.StudioViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawingCanvasScreen(
  reference: ReferenceItemEntity?,
  drawingState: DrawingUiState,
  viewModel: StudioViewModel,
  onBack: () -> Unit,
  onOpenImagePrep: () -> Unit,
  onCommitStroke: (DrawingStroke) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onClearActiveLayer: () -> Unit,
  onClearAllLayers: () -> Unit,
  onRotateCanvas: () -> Unit,
  onSelectTool: (DrawingTool) -> Unit,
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
  onSetPracticeMode: (PracticeMode) -> Unit,
  onSetAccurateGuideOpacity: (Float) -> Unit,
  onCycleAccurateGrid: () -> Unit,
  onToggleAccurateOverlay: () -> Unit,
  onToggleAccurateAboveLayers: () -> Unit,
  onSetLearningStage: (LearningGuideStage) -> Unit,
  onFadeLearningStep: () -> Unit,
  onToggleLearningAutoFade: () -> Unit,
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
  onExportPng: (String) -> Unit,
  onDismissExportDialog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val project = drawingState.project

  var inspectorTab by remember { mutableStateOf(CanvasInspectorTab.BRUSH) }
  var isMobileInspectorExpanded by remember { mutableStateOf(false) }
  var showClearMenu by remember { mutableStateOf(false) }
  var showClearAllConfirm by remember { mutableStateOf(false) }
  var showObservationWindow by remember { mutableStateOf(true) }
  var isQuickPeeking by remember { mutableStateOf(false) }
  var isPanZoomMode by remember { mutableStateOf(false) }
  var zoomScale by remember(reference?.id) { mutableFloatStateOf(1f) }
  var panOffset by remember(reference?.id) { mutableStateOf(Offset.Zero) }
  var lastPointerLabel by remember { mutableStateOf("Touch / Stylus") }
  var lastPointerPressure by remember { mutableFloatStateOf(0.75f) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      Column {
        TopAppBar(
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("canvas_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back to studio",
              )
            }
          },
          title = {
            Column {
              Text(
                text = reference?.title ?: "Drawing Canvas",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  when (drawingState.autosaveStatus) {
                    AutosaveStatus.SAVING -> "Autosaving..."
                    AutosaveStatus.SAVED -> "Autosaved offline · ${project.strokes.size} strokes"
                    AutosaveStatus.IDLE -> "${drawingState.activeLayer.label} · ${project.strokes.size} strokes"
                  },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          actions = {
            IconButton(
              onClick = onUndo,
              enabled = drawingState.canUndo,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("canvas_undo_button"),
            ) {
              Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo stroke")
            }
            IconButton(
              onClick = onRedo,
              enabled = drawingState.canRedo,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("canvas_redo_button"),
            ) {
              Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo stroke")
            }
            IconButton(
              onClick = onRotateCanvas,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("canvas_rotate_button"),
            ) {
              Icon(Icons.Outlined.RotateRight, contentDescription = "Rotate canvas 90 degrees")
            }
            Box {
              IconButton(
                onClick = { showClearMenu = true },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("canvas_clear_button"),
              ) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear canvas options")
              }
              DropdownMenu(
                expanded = showClearMenu,
                onDismissRequest = { showClearMenu = false },
              ) {
                DropdownMenuItem(
                  text = { Text("Clear ${drawingState.activeLayer.label} Layer") },
                  onClick = {
                    showClearMenu = false
                    onClearActiveLayer()
                  },
                  modifier = Modifier.testTag("clear_active_layer_item"),
                )
                DropdownMenuItem(
                  text = { Text("Clear All Layers") },
                  onClick = {
                    showClearMenu = false
                    showClearAllConfirm = true
                  },
                  modifier = Modifier.testTag("clear_all_layers_item"),
                )
              }
            }
            IconButton(
              onClick = onOpenImagePrep,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("canvas_open_prep_button"),
            ) {
              Icon(Icons.Outlined.Tune, contentDescription = "Prepare reference image")
            }
            FilledTonalIconButton(
              onClick = { onExportPng(reference?.title ?: "DrawMate_Study") },
              enabled = !drawingState.isExporting,
              modifier =
                Modifier.padding(end = 6.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("canvas_export_button"),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = "Export PNG")
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      // Practice Mode Bar (Learning Mode vs Accurate Copy Mode + Quick Grid Studio trigger)
      PracticeModeControlBar(
        project = project,
        isQuickPeeking = isQuickPeeking,
        showObservationWindow = showObservationWindow,
        onSetMode = { mode ->
          isQuickPeeking = false
          onSetPracticeMode(mode)
        },
        onToggleOverlay = onToggleAccurateOverlay,
        onToggleAboveLayers = onToggleAccurateAboveLayers,
        onCycleGrid = onCycleAccurateGrid,
        onOpenGridPanel = {
          inspectorTab = CanvasInspectorTab.GRID
          isMobileInspectorExpanded = true
        },
        onOpenTutorPanel = {
          inspectorTab = CanvasInspectorTab.TUTOR
          isMobileInspectorExpanded = true
        },
        onStepGridLearning = onStepGridLearning,
        onSetGuideOpacity = onSetAccurateGuideOpacity,
        onSetLearningStage = onSetLearningStage,
        onFadeStep = onFadeLearningStep,
        onToggleAutoFade = onToggleLearningAutoFade,
        onTogglePeek = { isQuickPeeking = !isQuickPeeking },
        onToggleObservationWindow = { showObservationWindow = !showObservationWindow },
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (project.visionAnalysis != null) {
        CanvasTutorStepHud(
          project = project,
          onPrevStep = onPrevTutorStep,
          onNextStep = onNextTutorStep,
          onOpenTutor = {
            inspectorTab = CanvasInspectorTab.TUTOR
            isMobileInspectorExpanded = true
          },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }

      BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
        val isWideTablet = maxWidth >= 840.dp
        if (isWideTablet) {
          Row(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
              CanvasViewportWithHud(
                reference = reference,
                drawingState = drawingState,
                zoomScale = zoomScale,
                panOffset = panOffset,
                isPanZoomMode = isPanZoomMode,
                isQuickPeeking = isQuickPeeking,
                showObservationWindow = showObservationWindow,
                lastPointerLabel = lastPointerLabel,
                lastPointerPressure = lastPointerPressure,
                onTogglePanZoom = { isPanZoomMode = !isPanZoomMode },
                onResetTransform = {
                  zoomScale = 1f
                  panOffset = Offset.Zero
                },
                onTransformChange = { z, p ->
                  zoomScale = z
                  panOffset = p
                },
                onCommitStroke = onCommitStroke,
                onPointerSample = { label, p ->
                  lastPointerLabel = label
                  lastPointerPressure = p
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              DrawingToolsStrip(
                activeTool = drawingState.activeTool,
                activeColorArgb = drawingState.activeColorArgb,
                onSelectTool = {
                  isPanZoomMode = false
                  onSelectTool(it)
                },
              )
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CanvasInspectorPanel(
              selectedTab = inspectorTab,
              onSelectTab = { inspectorTab = it },
              reference = reference,
              preparedBitmap = drawingState.preparedBitmap,
              activeTool = drawingState.activeTool,
              activeColorArgb = drawingState.activeColorArgb,
              brushSizeDp = drawingState.brushSizeDp,
              brushOpacity = drawingState.brushOpacity,
              brushTexture = drawingState.brushTexture,
              brushHardness = drawingState.brushHardness,
              brushPresets = drawingState.brushPresets,
              colorPalettes = drawingState.colorPalettes,
              activeBrushPresetId = drawingState.activeBrushPresetId,
              activeColorSwatch = drawingState.activeColorSwatch,
              activeLayer = drawingState.activeLayer,
              layers = project.layers,
              backgroundPreset = project.backgroundPreset,
              canvasRotationDegrees = project.canvasRotationDegrees,
              customGrid = project.customGrid,
              tutorAnalysisStatus = drawingState.tutorAnalysisStatus,
              visionAnalysis = project.visionAnalysis,
              smartLayers = project.smartLayers,
              activeTutorMethod = project.activeTutorMethod,
              activeTutorStepIndex = project.activeTutorStepIndex,
              tutorShowStepDemo = project.tutorShowStepDemo,
              tutorShowLightVector = project.tutorShowLightVector,
              tutorAutoSyncLayers = project.tutorAutoSyncLayers,
              onBrushSizeChange = onBrushSizeChange,
              onBrushOpacityChange = onBrushOpacityChange,
              onBrushTextureChange = onBrushTextureChange,
              onBrushHardnessChange = onBrushHardnessChange,
              onSelectColor = onSelectColor,
              onSelectLayer = onSelectLayer,
              onToggleLayerVisibility = onToggleLayerVisibility,
              onToggleLayerLock = onToggleLayerLock,
              onSetLayerOpacity = onSetLayerOpacity,
              onSelectBackground = onSelectBackground,
              onRotateCanvas = onRotateCanvas,
              onClearActiveLayer = onClearActiveLayer,
              onRequestClearAll = { showClearAllConfirm = true },
              onApplyGridPreset = onApplyGridPreset,
              onSetGridDimensions = onSetGridDimensions,
              onSelectGridDiagonal = onSelectGridDiagonal,
              onGridCustomAngleChange = onGridCustomAngleChange,
              onSelectGridLabelMode = onSelectGridLabelMode,
              onSelectGridColor = onSelectGridColor,
              onGridOpacityChange = onGridOpacityChange,
              onGridThicknessChange = onGridThicknessChange,
              onSelectGridLineStyle = onSelectGridLineStyle,
              onSelectGridDisplayTarget = onSelectGridDisplayTarget,
              onToggleGridLock = onToggleGridLock,
              onToggleImageLock = onToggleImageLock,
              onToggleGridLearning = onToggleGridLearning,
              onSelectGridLearningStage = onSelectGridLearningStage,
              onStepGridLearning = onStepGridLearning,
              onToggleGridLearningAutoFade = onToggleGridLearningAutoFade,
              onAnalyzeReference = onAnalyzeReference,
              onSelectTutorMethod = onSelectTutorMethod,
              onGoToTutorStep = onGoToTutorStep,
              onPrevTutorStep = onPrevTutorStep,
              onNextTutorStep = onNextTutorStep,
              onToggleTutorStepDemo = onToggleTutorStepDemo,
              onToggleTutorLightVector = onToggleTutorLightVector,
              onToggleTutorAutoSyncLayers = onToggleTutorAutoSyncLayers,
              onToggleSmartLayerVisibility = onToggleSmartLayerVisibility,
              onToggleSmartLayerLock = onToggleSmartLayerLock,
              onSmartLayerOpacityChange = onSmartLayerOpacityChange,
              onShowAllSmartLayers = onShowAllSmartLayers,
              onHideAllSmartLayers = onHideAllSmartLayers,
              onSpotlightStepLayers = onSpotlightStepLayers,
              onApplyBrushPreset = { viewModel.applyBrushPreset(it) },
              onSaveBrushPreset = { name, category ->
                viewModel.saveCustomBrushPreset(name, category)
              },
              onDeleteBrushPreset = { viewModel.deleteBrushPreset(it) },
              onSetActiveColor = { viewModel.setActiveColor(it) },
              onAddColorToPalette = { paletteId, swatch ->
                viewModel.addColorToPalette(paletteId, swatch)
              },
              onCreateColorPalette = { viewModel.createColorPalette(it) },
              onDeleteColorPalette = { viewModel.deleteColorPalette(it) },
              onRemoveColorFromPalette = { paletteId, swatchId ->
                viewModel.removeColorFromPalette(paletteId, swatchId)
              },
              onReorderPaletteSwatches = { paletteId, swatchIds ->
                viewModel.reorderPaletteSwatches(paletteId, swatchIds)
              },
              onApplyColorSwatch = { viewModel.setActiveColor(it) },
              modifier = Modifier.width(366.dp).fillMaxHeight(),
            )
          }
        } else {
          Column(modifier = Modifier.fillMaxSize()) {
            CanvasViewportWithHud(
              reference = reference,
              drawingState = drawingState,
              zoomScale = zoomScale,
              panOffset = panOffset,
              isPanZoomMode = isPanZoomMode,
              isQuickPeeking = isQuickPeeking,
              showObservationWindow = showObservationWindow,
              lastPointerLabel = lastPointerLabel,
              lastPointerPressure = lastPointerPressure,
              onTogglePanZoom = { isPanZoomMode = !isPanZoomMode },
              onResetTransform = {
                zoomScale = 1f
                panOffset = Offset.Zero
              },
              onTransformChange = { z, p ->
                zoomScale = z
                panOffset = p
              },
              onCommitStroke = onCommitStroke,
              onPointerSample = { label, p ->
                lastPointerLabel = label
                lastPointerPressure = p
              },
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
              modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              DrawingToolsStrip(
                activeTool = drawingState.activeTool,
                activeColorArgb = drawingState.activeColorArgb,
                onSelectTool = {
                  isPanZoomMode = false
                  onSelectTool(it)
                },
                modifier = Modifier.weight(1f),
              )
              VerticalDivider(
                modifier = Modifier.height(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
              )
              IconButton(
                onClick = { isMobileInspectorExpanded = !isMobileInspectorExpanded },
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("canvas_inspector_toggle"),
              ) {
                Icon(
                  imageVector =
                    if (isMobileInspectorExpanded) Icons.Outlined.ExpandMore
                    else Icons.Outlined.ExpandLess,
                  contentDescription =
                    if (isMobileInspectorExpanded) "Collapse brush & layers panel"
                    else "Expand brush & layers panel",
                )
              }
            }
            AnimatedVisibility(visible = isMobileInspectorExpanded) {
              Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CanvasInspectorPanel(
                  selectedTab = inspectorTab,
                  onSelectTab = { inspectorTab = it },
                  reference = reference,
                  preparedBitmap = drawingState.preparedBitmap,
                  activeTool = drawingState.activeTool,
                  activeColorArgb = drawingState.activeColorArgb,
                  brushSizeDp = drawingState.brushSizeDp,
                  brushOpacity = drawingState.brushOpacity,
                  brushTexture = drawingState.brushTexture,
                  brushHardness = drawingState.brushHardness,
                  brushPresets = drawingState.brushPresets,
                  colorPalettes = drawingState.colorPalettes,
                  activeBrushPresetId = drawingState.activeBrushPresetId,
                  activeColorSwatch = drawingState.activeColorSwatch,
                  activeLayer = drawingState.activeLayer,
                  layers = project.layers,
                  backgroundPreset = project.backgroundPreset,
                  canvasRotationDegrees = project.canvasRotationDegrees,
                  customGrid = project.customGrid,
                  tutorAnalysisStatus = drawingState.tutorAnalysisStatus,
                  visionAnalysis = project.visionAnalysis,
                  smartLayers = project.smartLayers,
                  activeTutorMethod = project.activeTutorMethod,
                  activeTutorStepIndex = project.activeTutorStepIndex,
                  tutorShowStepDemo = project.tutorShowStepDemo,
                  tutorShowLightVector = project.tutorShowLightVector,
                  tutorAutoSyncLayers = project.tutorAutoSyncLayers,
                  onBrushSizeChange = onBrushSizeChange,
                  onBrushOpacityChange = onBrushOpacityChange,
                  onBrushTextureChange = onBrushTextureChange,
                  onBrushHardnessChange = onBrushHardnessChange,
                  onSelectColor = onSelectColor,
                  onSelectLayer = onSelectLayer,
                  onToggleLayerVisibility = onToggleLayerVisibility,
                  onToggleLayerLock = onToggleLayerLock,
                  onSetLayerOpacity = onSetLayerOpacity,
                  onSelectBackground = onSelectBackground,
                  onRotateCanvas = onRotateCanvas,
                  onClearActiveLayer = onClearActiveLayer,
                  onRequestClearAll = { showClearAllConfirm = true },
                  onApplyGridPreset = onApplyGridPreset,
                  onSetGridDimensions = onSetGridDimensions,
                  onSelectGridDiagonal = onSelectGridDiagonal,
                  onGridCustomAngleChange = onGridCustomAngleChange,
                  onSelectGridLabelMode = onSelectGridLabelMode,
                  onSelectGridColor = onSelectGridColor,
                  onGridOpacityChange = onGridOpacityChange,
                  onGridThicknessChange = onGridThicknessChange,
                  onSelectGridLineStyle = onSelectGridLineStyle,
                  onSelectGridDisplayTarget = onSelectGridDisplayTarget,
                  onToggleGridLock = onToggleGridLock,
                  onToggleImageLock = onToggleImageLock,
                  onToggleGridLearning = onToggleGridLearning,
                  onSelectGridLearningStage = onSelectGridLearningStage,
                  onStepGridLearning = onStepGridLearning,
                  onToggleGridLearningAutoFade = onToggleGridLearningAutoFade,
                  onAnalyzeReference = onAnalyzeReference,
                  onSelectTutorMethod = onSelectTutorMethod,
                  onGoToTutorStep = onGoToTutorStep,
                  onPrevTutorStep = onPrevTutorStep,
                  onNextTutorStep = onNextTutorStep,
                  onToggleTutorStepDemo = onToggleTutorStepDemo,
                  onToggleTutorLightVector = onToggleTutorLightVector,
                  onToggleTutorAutoSyncLayers = onToggleTutorAutoSyncLayers,
                  onToggleSmartLayerVisibility = onToggleSmartLayerVisibility,
                  onToggleSmartLayerLock = onToggleSmartLayerLock,
                  onSmartLayerOpacityChange = onSmartLayerOpacityChange,
                  onShowAllSmartLayers = onShowAllSmartLayers,
                  onHideAllSmartLayers = onHideAllSmartLayers,
                  onSpotlightStepLayers = onSpotlightStepLayers,
                  onApplyBrushPreset = { viewModel.applyBrushPreset(it) },
                  onSaveBrushPreset = { name, category ->
                    viewModel.saveCustomBrushPreset(name, category)
                  },
                  onDeleteBrushPreset = { viewModel.deleteBrushPreset(it) },
                  onSetActiveColor = { viewModel.setActiveColor(it) },
                  onAddColorToPalette = { paletteId, swatch ->
                    viewModel.addColorToPalette(paletteId, swatch)
                  },
                  onCreateColorPalette = { viewModel.createColorPalette(it) },
                  onDeleteColorPalette = { viewModel.deleteColorPalette(it) },
                  onRemoveColorFromPalette = { paletteId, swatchId ->
                    viewModel.removeColorFromPalette(paletteId, swatchId)
                  },
                  onReorderPaletteSwatches = { paletteId, swatchIds ->
                    viewModel.reorderPaletteSwatches(paletteId, swatchIds)
                  },
                  onApplyColorSwatch = { viewModel.setActiveColor(it) },
                  modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showClearAllConfirm) {
    DeleteConfirmDialog(
      title = "Clear Entire Canvas?",
      message = "All 4 drawing layers will be cleared. You can still Undo immediately after.",
      onDismiss = { showClearAllConfirm = false },
      onConfirm = {
        showClearAllConfirm = false
        onClearAllLayers()
      },
    )
  }

  val exportResult = drawingState.lastExportResult
  if (exportResult != null) {
    ExportCompletedDialog(
      result = exportResult,
      onDismiss = onDismissExportDialog,
      onShare = {
        val shareIntent =
          Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, exportResult.shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        context.startActivity(Intent.createChooser(shareIntent, "Share DrawMate AI Artwork"))
      },
    )
  }
}

@Composable
private fun CanvasViewportWithHud(
  reference: ReferenceItemEntity?,
  drawingState: DrawingUiState,
  zoomScale: Float,
  panOffset: Offset,
  isPanZoomMode: Boolean,
  isQuickPeeking: Boolean,
  showObservationWindow: Boolean,
  lastPointerLabel: String,
  lastPointerPressure: Float,
  onTogglePanZoom: () -> Unit,
  onResetTransform: () -> Unit,
  onTransformChange: (Float, Offset) -> Unit,
  onCommitStroke: (DrawingStroke) -> Unit,
  onPointerSample: (String, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val project = drawingState.project
  Box(modifier = modifier) {
    DrawingCanvasView(
      project = project,
      preparedRefBitmap = drawingState.preparedBitmap,
      prepConfig = drawingState.prepConfig,
      activeLayer = drawingState.activeLayer,
      activeTool = drawingState.activeTool,
      activeColorArgb = drawingState.activeColorArgb,
      brushSizeDp = drawingState.brushSizeDp,
      brushOpacity = drawingState.brushOpacity,
      brushTexture = drawingState.brushTexture,
      zoomScale = zoomScale,
      panOffset = panOffset,
      isPanZoomMode = isPanZoomMode,
      isQuickPeekingReference = isQuickPeeking,
      onTransformChange = onTransformChange,
      onCommitStroke = onCommitStroke,
      onPointerSample = onPointerSample,
      modifier = Modifier.fillMaxSize(),
    )

    // Top-left live Stylus/Touch Pressure & Pan HUD
    Row(
      modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.62f),
        contentColor = Color.White,
        modifier = Modifier.testTag("canvas_pressure_badge"),
      ) {
        Text(
          text =
            "${drawingState.activeLayer.label} · $lastPointerLabel ${(lastPointerPressure * 100f).roundToInt()}%",
          style = MaterialTheme.typography.labelSmall,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }

      Surface(
        onClick = {
          if (!project.customGrid.isImageLocked) onTogglePanZoom()
        },
        shape = CircleShape,
        color =
          when {
            project.customGrid.isImageLocked -> Color.Black.copy(alpha = 0.72f)
            isPanZoomMode -> MaterialTheme.colorScheme.primary
            else -> Color.Black.copy(alpha = 0.62f)
          },
        contentColor =
          if (isPanZoomMode && !project.customGrid.isImageLocked) MaterialTheme.colorScheme.onPrimary
          else Color.White,
        modifier = Modifier.testTag("canvas_pan_toggle"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector =
              if (project.customGrid.isImageLocked) Icons.Outlined.Lock else Icons.Outlined.PanTool,
            contentDescription =
              if (project.customGrid.isImageLocked) "Image pan and zoom locked"
              else "Pan and zoom tool",
            modifier = Modifier.size(14.dp),
          )
          Text(
            text =
              when {
                project.customGrid.isImageLocked -> "Locked"
                isPanZoomMode -> "Pan On"
                else -> "Pan"
              },
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }

      if (!project.customGrid.isImageLocked && (zoomScale != 1f || panOffset != Offset.Zero)) {
        Surface(
          onClick = onResetTransform,
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.62f),
          contentColor = Color.White,
          modifier = Modifier.testTag("canvas_reset_zoom"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset zoom", modifier = Modifier.size(14.dp))
            Text("${"%.1f".format(zoomScale)}×", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }

    // Learning Mode Independent Reference Observation Window
    if (project.practiceMode == PracticeMode.LEARNING && showObservationWindow && reference != null) {
      Surface(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(10.dp)
            .width(126.dp)
            .testTag("learning_observation_window"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Observe by Eye",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          val bmp = drawingState.preparedBitmap
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
          ) {
            if (bmp != null && !bmp.isRecycled) {
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Prepared reference for independent observation",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              ReferenceImage(
                imagePath = reference.imagePath,
                contentDescription = reference.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
              )
            }
            CustomGridOverlay(
              config = project.customGrid,
              surfaceKind = GridSurfaceKind.REFERENCE,
              compactLabels = true,
              modifier = Modifier.fillMaxSize(),
            )
            val obsSteps = project.visionAnalysis?.stepsFor(project.activeTutorMethod).orEmpty()
            val obsStep =
              obsSteps.getOrNull(
                project.activeTutorStepIndex.coerceIn(0, (obsSteps.size - 1).coerceAtLeast(0))
              )
            SmartConstructionOverlay(
              analysis = project.visionAnalysis,
              smartLayers = project.smartLayers,
              activeFocusLayers = obsStep?.focusLayers.orEmpty().toSet(),
              showStepDemo = project.tutorShowStepDemo,
              showLightVector = project.tutorShowLightVector,
              compactLabels = true,
              surfaceTag = "smart_overlay_reference",
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PracticeModeControlBar(
  project: com.example.data.local.DrawingProjectData,
  isQuickPeeking: Boolean,
  showObservationWindow: Boolean,
  onSetMode: (PracticeMode) -> Unit,
  onToggleOverlay: () -> Unit,
  onToggleAboveLayers: () -> Unit,
  onCycleGrid: () -> Unit,
  onOpenGridPanel: () -> Unit,
  onOpenTutorPanel: () -> Unit,
  onStepGridLearning: () -> Unit,
  onSetGuideOpacity: (Float) -> Unit,
  onSetLearningStage: (LearningGuideStage) -> Unit,
  onFadeStep: () -> Unit,
  onToggleAutoFade: () -> Unit,
  onTogglePeek: () -> Unit,
  onToggleObservationWindow: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f))
        .padding(horizontal = 12.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PracticeMode.entries.forEach { mode ->
        val selected = project.practiceMode == mode
        FilterChip(
          selected = selected,
          onClick = { onSetMode(mode) },
          label = { Text(mode.label) },
          leadingIcon = {
            Icon(
              imageVector =
                if (mode == PracticeMode.LEARNING) Icons.Outlined.AutoAwesome
                else Icons.Outlined.CenterFocusStrong,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          modifier = Modifier.testTag("mode_toggle_${mode.name}"),
        )
      }

      FilterChip(
        selected = project.visionAnalysis != null,
        onClick = onOpenTutorPanel,
        label = {
          val steps = project.visionAnalysis?.stepsFor(project.activeTutorMethod).orEmpty()
          Text(
            if (steps.isNotEmpty())
              "Tutor ${project.activeTutorStepIndex.coerceIn(0, steps.lastIndex) + 1}/${steps.size}"
            else "AI Tutor"
          )
        },
        leadingIcon = {
          Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        modifier = Modifier.testTag("canvas_quick_tutor_button"),
      )

      FilterChip(
        selected = project.customGrid.enabled,
        onClick = onOpenGridPanel,
        label = {
          Text(
            if (project.customGrid.enabled) "Grid ${project.customGrid.summaryLabel}"
            else "Custom Grid"
          )
        },
        leadingIcon = {
          Icon(
            imageVector =
              if (project.customGrid.isGridLocked) Icons.Outlined.Lock else Icons.Outlined.GridOn,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.testTag("canvas_quick_grid_button"),
      )

      if (project.customGrid.enabled && project.customGrid.gridLearningEnabled) {
        FilterChip(
          selected = true,
          onClick = onStepGridLearning,
          label = { Text("Grid Fade ${project.customGrid.gridLearningStage.shortLabel}") },
          leadingIcon = {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier.testTag("canvas_quick_grid_fade_chip"),
        )
      }

      if (project.practiceMode == PracticeMode.ACCURATE_COPY) {
        FilterChip(
          selected = project.accurateShowReferenceOverlay,
          onClick = onToggleOverlay,
          label = { Text("Overlay") },
          leadingIcon = {
            Icon(
              imageVector =
                if (project.accurateShowReferenceOverlay) Icons.Outlined.Visibility
                else Icons.Outlined.VisibilityOff,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          modifier = Modifier.testTag("accurate_overlay_toggle"),
        )
        FilterChip(
          selected = project.accurateReferenceAboveLayers,
          onClick = onToggleAboveLayers,
          label = { Text(if (project.accurateReferenceAboveLayers) "Above Ink" else "Under Ink") },
          leadingIcon = {
            Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier.testTag("accurate_layer_order_toggle"),
        )
        if (!project.customGrid.enabled) {
          FilterChip(
            selected = project.accurateGuideGrid != com.example.data.local.GridOverlayMode.NONE,
            onClick = onCycleGrid,
            label = { Text(project.accurateGuideGrid.label) },
            leadingIcon = {
              Icon(Icons.Outlined.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            modifier = Modifier.testTag("accurate_grid_button"),
          )
        }
      } else {
        FilterChip(
          selected = false,
          onClick = onFadeStep,
          label = { Text("Fade Guides") },
          modifier = Modifier.testTag("learning_fade_step_button"),
        )
        FilterChip(
          selected = project.learningAutoFade,
          onClick = onToggleAutoFade,
          label = { Text("Auto-Fade") },
          modifier = Modifier.testTag("learning_autofade_toggle"),
        )
        FilterChip(
          selected = showObservationWindow,
          onClick = onToggleObservationWindow,
          label = { Text("Ref Window") },
          leadingIcon = {
            Icon(Icons.Outlined.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier.testTag("learning_obs_toggle"),
        )
        FilterChip(
          selected = isQuickPeeking,
          onClick = onTogglePeek,
          label = { Text("Peek") },
          leadingIcon = {
            Icon(Icons.Outlined.RemoveRedEye, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier.testTag("canvas_peek_button"),
        )
      }
    }

    if (project.practiceMode == PracticeMode.ACCURATE_COPY) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Guide Opacity ${(project.accurateGuideOpacity * 100f).roundToInt()}%",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
          value = project.accurateGuideOpacity,
          onValueChange = onSetGuideOpacity,
          valueRange = 0.05f..1.0f,
          modifier = Modifier.weight(1f).height(28.dp).testTag("accurate_opacity_slider"),
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LearningGuideStage.entries.forEachIndexed { idx, stage ->
          FilterChip(
            selected = project.learningStage == stage,
            onClick = { onSetLearningStage(stage) },
            label = { Text("${idx + 1}. ${stage.label.substringAfter("· ")}") },
            modifier = Modifier.testTag("learning_stage_${stage.name}"),
          )
        }
      }
    }
  }
}

@Composable
private fun ExportCompletedDialog(
  result: CanvasExportResult,
  onDismiss: () -> Unit,
  onShare: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.widthIn(min = 280.dp, max = 460.dp).fillMaxWidth(0.92f).testTag("export_done_dialog"),
    icon = {
      Icon(
        imageVector = Icons.Outlined.CheckCircle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = { Text("Artwork Exported", style = MaterialTheme.typography.headlineSmall) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text =
            if (result.savedToMediaStore) "Saved high-resolution PNG to Pictures/DrawMateAI and offline studio storage."
            else "Saved high-resolution PNG offline to your DrawMate AI studio.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Text(
          text = result.localFilePath,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onShare()
          onDismiss()
        },
        modifier = Modifier.testTag("export_share_button"),
      ) {
        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Share PNG")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("export_close_button"),
      ) {
        Text("Done")
      }
    },
  )
}

@Composable
private fun CanvasTutorStepHud(
  project: com.example.data.local.DrawingProjectData,
  onPrevStep: () -> Unit,
  onNextStep: () -> Unit,
  onOpenTutor: () -> Unit,
) {
  val steps = project.visionAnalysis?.stepsFor(project.activeTutorMethod).orEmpty()
  if (steps.isEmpty()) return
  val idx = project.activeTutorStepIndex.coerceIn(0, steps.lastIndex)
  val step = steps[idx]

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
        .padding(horizontal = 12.dp, vertical = 4.dp)
        .testTag("canvas_tutor_step_hud"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "${project.activeTutorMethod.shortLabel} · Step ${step.stepNumber}/${steps.size}: ${step.title}",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = step.action,
        style = MaterialTheme.typography.bodySmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    TextButton(
      onClick = onPrevStep,
      enabled = idx > 0,
      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
      modifier = Modifier.testTag("canvas_hud_prev_step"),
    ) {
      Text("Prev")
    }
    TextButton(
      onClick = onNextStep,
      enabled = idx < steps.lastIndex,
      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
      modifier = Modifier.testTag("canvas_hud_next_step"),
    ) {
      Text("Next")
    }
    TextButton(
      onClick = onOpenTutor,
      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
      modifier = Modifier.testTag("canvas_hud_open_guide"),
    ) {
      Text("Guide")
    }
  }
}
