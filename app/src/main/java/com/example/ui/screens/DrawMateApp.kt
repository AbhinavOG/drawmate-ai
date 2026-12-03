package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FolderAccent
import com.example.data.local.FolderEntity
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.ThemeMode
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.ImportReferenceDialog
import com.example.ui.components.ImportSourceSheet
import com.example.ui.state.MobileTab
import com.example.ui.state.StudioDestination
import com.example.ui.state.StudioUiState
import com.example.ui.state.StudioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawMateApp(
  uiState: StudioUiState,
  viewModel: StudioViewModel,
) {
  val snackbarHostState = remember { SnackbarHostState() }

  var showCreateFolderDialog by remember { mutableStateOf(false) }
  var editingFolder by remember { mutableStateOf<FolderEntity?>(null) }
  var deletingFolder by remember { mutableStateOf<FolderEntity?>(null) }
  var deletingReference by remember { mutableStateOf<ReferenceItemEntity?>(null) }
  var showGridStudioSheet by remember { mutableStateOf(false) }
  var showAiTutorSheet by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
      viewModel.onPhotosPicked(uris)
    }

  val cameraLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.TakePicture()) { success ->
      viewModel.onCameraCaptureResult(success)
    }

  fun launchGalleryPicker() {
    runCatching {
      photoPickerLauncher.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
      )
    }.onFailure {
      viewModel.postUserNotice("Photo picker unavailable on this device")
    }
  }

  fun launchCameraCapture() {
    val uri = viewModel.prepareCameraCapture()
    runCatching {
      cameraLauncher.launch(uri)
    }.onFailure {
      viewModel.onCameraLaunchFailed()
    }
  }

  LaunchedEffect(uiState.statusMessage) {
    val message = uiState.statusMessage
    if (message != null) {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message)
      viewModel.clearStatusMessage()
    }
  }

  LaunchedEffect(uiState.drawing.destination) {
    snackbarHostState.currentSnackbarData?.dismiss()
    if (uiState.drawing.destination != StudioDestination.MAIN_STUDIO) {
      showGridStudioSheet = false
      showAiTutorSheet = false
    }
  }

  val coordinator = viewModel.drawingCoordinator

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
  ) {
    val isTabletStudio = maxWidth >= 840.dp && maxHeight >= 480.dp
    val useNavigationRail = !isTabletStudio && (maxWidth >= 600.dp || maxHeight < 480.dp)
    val isNarrowPhone = maxWidth < 380.dp
    val destination = uiState.drawing.destination

    if (destination == StudioDestination.MAIN_STUDIO &&
      !isTabletStudio &&
      uiState.mobileTab != MobileTab.GALLERY &&
      !uiState.isFullscreenStudy
    ) {
      BackHandler { viewModel.setMobileTab(MobileTab.GALLERY) }
    }

    if (destination == StudioDestination.MAIN_STUDIO && uiState.isFullscreenStudy) {
      BackHandler { viewModel.setFullscreenStudy(false) }
    }

    if (destination != StudioDestination.MAIN_STUDIO) {
      BackHandler { coordinator.closeToMainStudio() }
    }

    when (destination) {
      StudioDestination.IMAGE_PREP -> {
        ImagePreparationScreen(
          references = uiState.allReferences,
          selectedReference = uiState.selectedReference,
          prepConfig = uiState.drawing.prepConfig,
          customGrid = uiState.drawing.project.customGrid,
          onSelectReference = { item -> viewModel.selectReference(item.id, openStudioOnMobile = false) },
          onOpenImportSheet = { viewModel.openImportSourceSheet(true) },
          onUpdatePrep = coordinator::updatePrepConfig,
          onApplyAspectPreset = coordinator::applyAspectPresetCrop,
          onRotateBy = coordinator::rotatePrepBy,
          onResetAll = coordinator::resetPrepConfig,
          onSavePrep = coordinator::savePrepNow,
          onBack = coordinator::closeToMainStudio,
          onProceedToCanvas = { coordinator.openDrawingCanvas(uiState.selectedReference) },
        )
        StudioStatusSnackbarHost(
          hostState = snackbarHostState,
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .windowInsetsPadding(WindowInsets.safeDrawing)
              .padding(bottom = 16.dp),
        )
      }
      StudioDestination.DRAWING_CANVAS -> {
        DrawingCanvasScreen(
          reference = uiState.selectedReference,
          drawingState = uiState.drawing,
          viewModel = viewModel,
          onBack = coordinator::closeToMainStudio,
          onOpenImagePrep = { coordinator.openImagePrep(uiState.selectedReference) },
          onCommitStroke = coordinator::commitStroke,
          onUndo = coordinator::undo,
          onRedo = coordinator::redo,
          onClearActiveLayer = coordinator::clearActiveLayer,
          onClearAllLayers = coordinator::clearAllLayers,
          onRotateCanvas = coordinator::rotateCanvas90,
          onSelectTool = coordinator::selectTool,
          onBrushSizeChange = coordinator::setBrushSize,
          onBrushOpacityChange = coordinator::setBrushOpacity,
          onBrushTextureChange = coordinator::setBrushTexture,
          onBrushHardnessChange = coordinator::setBrushHardness,
          onSelectColor = coordinator::selectColor,
          onSelectLayer = coordinator::selectLayer,
          onToggleLayerVisibility = coordinator::toggleLayerVisibility,
          onToggleLayerLock = coordinator::toggleLayerLock,
          onSetLayerOpacity = coordinator::setLayerOpacity,
          onSelectBackground = coordinator::setCanvasBackground,
          onSetPracticeMode = coordinator::setPracticeMode,
          onSetAccurateGuideOpacity = coordinator::setAccurateGuideOpacity,
          onCycleAccurateGrid = coordinator::cycleAccurateGrid,
          onToggleAccurateOverlay = coordinator::toggleAccurateReferenceOverlay,
          onToggleAccurateAboveLayers = coordinator::toggleAccurateReferenceAboveLayers,
          onSetLearningStage = coordinator::setLearningStage,
          onFadeLearningStep = coordinator::fadeLearningGuideStep,
          onToggleLearningAutoFade = coordinator::toggleLearningAutoFade,
          onApplyGridPreset = coordinator::applyGridPreset,
          onSetGridDimensions = coordinator::setCustomGridDimensions,
          onSelectGridDiagonal = coordinator::setGridDiagonalMode,
          onGridCustomAngleChange = coordinator::setGridCustomAngle,
          onSelectGridLabelMode = coordinator::setGridLabelMode,
          onSelectGridColor = coordinator::setGridColor,
          onGridOpacityChange = coordinator::setGridOpacity,
          onGridThicknessChange = coordinator::setGridThickness,
          onSelectGridLineStyle = coordinator::setGridLineStyle,
          onSelectGridDisplayTarget = coordinator::setGridDisplayTarget,
          onToggleGridLock = coordinator::toggleGridLock,
          onToggleImageLock = coordinator::toggleImageLock,
          onToggleGridLearning = coordinator::toggleGridLearningMode,
          onSelectGridLearningStage = coordinator::setGridLearningStage,
          onStepGridLearning = coordinator::stepGridLearningStage,
          onToggleGridLearningAutoFade = coordinator::toggleGridLearningAutoFade,
          onAnalyzeReference = {
            coordinator.aiTutor.analyzeReference(uiState.selectedReference, uiState.drawing.prepConfig)
          },
          onSelectTutorMethod = coordinator.aiTutor::selectTutorMethod,
          onGoToTutorStep = coordinator.aiTutor::goToTutorStep,
          onPrevTutorStep = coordinator.aiTutor::prevTutorStep,
          onNextTutorStep = coordinator.aiTutor::nextTutorStep,
          onToggleTutorStepDemo = coordinator.aiTutor::toggleTutorStepDemo,
          onToggleTutorLightVector = coordinator.aiTutor::toggleTutorLightVector,
          onToggleTutorAutoSyncLayers = coordinator.aiTutor::toggleTutorAutoSyncLayers,
          onToggleSmartLayerVisibility = coordinator.aiTutor::toggleSmartLayerVisibility,
          onToggleSmartLayerLock = coordinator.aiTutor::toggleSmartLayerLock,
          onSmartLayerOpacityChange = coordinator.aiTutor::setSmartLayerOpacity,
          onShowAllSmartLayers = { coordinator.aiTutor.setAllSmartLayersVisible(true) },
          onHideAllSmartLayers = { coordinator.aiTutor.setAllSmartLayersVisible(false) },
          onSpotlightStepLayers = coordinator.aiTutor::spotlightCurrentStepLayers,
          onExportPng = coordinator::exportDrawingPng,
          onDismissExportDialog = coordinator::dismissExportDialog,
        )
        StudioStatusSnackbarHost(
          hostState = snackbarHostState,
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .windowInsetsPadding(WindowInsets.safeDrawing)
              .padding(bottom = 76.dp),
        )
      }
      StudioDestination.MAIN_STUDIO -> {
        Scaffold(
          modifier = Modifier.fillMaxSize(),
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { StudioStatusSnackbarHost(hostState = snackbarHostState) },
      topBar = {
        StudioTopBar(
          isTabletStudio = isTabletStudio,
          isNarrowPhone = isNarrowPhone,
          themeMode = uiState.themeMode,
          totalCount = uiState.stats.totalCount,
          onCycleTheme = viewModel::cycleThemeMode,
          onImportPhotos = ::launchGalleryPicker,
          onCaptureCamera = ::launchCameraCapture,
          onOpenImportSheet = { viewModel.openImportSourceSheet(true) },
        )
      },
      bottomBar = {
        if (!isTabletStudio && !useNavigationRail) {
          MobileStudioBottomBar(
            currentTab = uiState.mobileTab,
            onSelectTab = viewModel::setMobileTab,
          )
        }
      },
      floatingActionButton = {
        if (!isTabletStudio && uiState.mobileTab != MobileTab.STUDIO) {
          FloatingActionButton(
            onClick = { viewModel.openImportSourceSheet(true) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("mobile_import_fab"),
          ) {
            Icon(
              imageVector = Icons.Outlined.AddPhotoAlternate,
              contentDescription = "Import reference image",
            )
          }
        }
      },
    ) { innerPadding ->
      if (isTabletStudio) {
        TabletThreePanelStudio(
          uiState = uiState,
          viewModel = viewModel,
          onCreateFolder = { showCreateFolderDialog = true },
          onEditFolder = { editingFolder = it },
          onDeleteFolder = { deletingFolder = it },
          onRequestDeleteRef = { deletingReference = it },
          onOpenImportSheet = { viewModel.openImportSourceSheet(true) },
          onOpenGridCustomizer = { showGridStudioSheet = true },
          onOpenAiTutor = { showAiTutorSheet = true },
          modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
      } else if (useNavigationRail) {
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          MobileStudioNavigationRail(
            currentTab = uiState.mobileTab,
            onSelectTab = viewModel::setMobileTab,
          )
          VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          MobileAdaptiveContent(
            uiState = uiState,
            viewModel = viewModel,
            onCreateFolder = { showCreateFolderDialog = true },
            onEditFolder = { editingFolder = it },
            onDeleteFolder = { deletingFolder = it },
            onRequestDeleteRef = { deletingReference = it },
            onOpenImportSheet = { viewModel.openImportSourceSheet(true) },
            onOpenGridCustomizer = { showGridStudioSheet = true },
            onOpenAiTutor = { showAiTutorSheet = true },
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      } else {
        MobileAdaptiveContent(
          uiState = uiState,
          viewModel = viewModel,
          onCreateFolder = { showCreateFolderDialog = true },
          onEditFolder = { editingFolder = it },
          onDeleteFolder = { deletingFolder = it },
          onRequestDeleteRef = { deletingReference = it },
          onOpenImportSheet = { viewModel.openImportSourceSheet(true) },
          onOpenGridCustomizer = { showGridStudioSheet = true },
          onOpenAiTutor = { showAiTutorSheet = true },
          modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
      }
    }

    // Fullscreen Focus Study Overlay
    AnimatedVisibility(
      visible = uiState.isFullscreenStudy && uiState.selectedReference != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      val selected = uiState.selectedReference
      if (selected != null) {
        Surface(
          modifier =
            Modifier.fillMaxSize().pointerInput(Unit) {
              awaitPointerEventScope {
                while (true) {
                  awaitPointerEvent().changes.forEach { it.consume() }
                }
              }
            },
          color = MaterialTheme.colorScheme.background,
        ) {
          Column(
            modifier =
              Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = selected.title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              FilledTonalButton(
                onClick = { viewModel.setFullscreenStudy(false) },
                modifier = Modifier.testTag("fullscreen_done_button"),
              ) {
                Text("Done")
              }
            }
            val fullSteps =
              uiState.drawing.project.visionAnalysis
                ?.stepsFor(uiState.drawing.project.activeTutorMethod)
                .orEmpty()
            val fullStep =
              fullSteps.getOrNull(
                uiState.drawing.project.activeTutorStepIndex.coerceIn(
                  0,
                  (fullSteps.size - 1).coerceAtLeast(0),
                )
              )
            InteractiveReferenceCanvas(
              imagePath = selected.imagePath,
              title = selected.title,
              studyTools = uiState.studyTools,
              customGrid = uiState.drawing.project.customGrid,
              visionAnalysis = uiState.drawing.project.visionAnalysis,
              smartLayers = uiState.drawing.project.smartLayers,
              activeFocusLayers = fullStep?.focusLayers.orEmpty().toSet(),
              showStepDemo = uiState.drawing.project.tutorShowStepDemo,
              showLightVector = uiState.drawing.project.tutorShowLightVector,
              onCycleGrid = viewModel::cycleGridOverlay,
              onOpenGridCustomizer = { showGridStudioSheet = true },
              onOpenAiTutor = { showAiTutorSheet = true },
              onToggleGrayscale = viewModel::toggleGrayscale,
              onToggleFlip = viewModel::toggleFlipHorizontal,
              onToggleFullscreen = { viewModel.setFullscreenStudy(false) },
              isFullscreen = true,
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
          }
        }
      }
    }
      }
    }
  }

  // Modals & Dialogs
  if (uiState.showImportSourceSheet) {
    ImportSourceSheet(
      onDismiss = { viewModel.openImportSourceSheet(false) },
      onPickFromGallery = ::launchGalleryPicker,
      onCaptureFromCamera = ::launchCameraCapture,
    )
  }

  if (uiState.pendingImportUris.isNotEmpty()) {
    ImportReferenceDialog(
      uris = uiState.pendingImportUris,
      folders = uiState.folders,
      defaultFolderId = uiState.filterState.folderFilterId,
      isSaving = uiState.isImporting,
      onDismiss = viewModel::cancelPendingImport,
      onConfirm = viewModel::confirmImport,
    )
  }

  if (showCreateFolderDialog) {
    FolderEditorDialog(
      onDismiss = { showCreateFolderDialog = false },
      onSave = { name, desc, accent ->
        viewModel.createFolder(name, desc, accent)
        showCreateFolderDialog = false
      },
    )
  }

  val activeEditFolder = editingFolder
  if (activeEditFolder != null) {
    val accent =
      runCatching { FolderAccent.valueOf(activeEditFolder.accentName) }
        .getOrDefault(FolderAccent.TERRACOTTA)
    FolderEditorDialog(
      initialName = activeEditFolder.name,
      initialDescription = activeEditFolder.description,
      initialAccent = accent,
      isEditing = true,
      onDismiss = { editingFolder = null },
      onSave = { name, desc, newAccent ->
        viewModel.updateFolderDetails(activeEditFolder, name, desc, newAccent)
        editingFolder = null
      },
    )
  }

  val activeDeleteFolder = deletingFolder
  if (activeDeleteFolder != null) {
    DeleteConfirmDialog(
      title = "Delete Collection?",
      message =
        "\"${activeDeleteFolder.name}\" will be removed. References inside it will remain safely in your library.",
      onDismiss = { deletingFolder = null },
      onConfirm = {
        viewModel.deleteFolder(activeDeleteFolder)
        deletingFolder = null
      },
    )
  }

  val activeDeleteRef = deletingReference
  if (activeDeleteRef != null) {
    DeleteConfirmDialog(
      title = "Delete Reference?",
      message =
        "Remove \"${activeDeleteRef.title}\" and its notes from your offline studio? This cannot be undone.",
      onDismiss = { deletingReference = null },
      onConfirm = {
        viewModel.deleteReference(activeDeleteRef)
        deletingReference = null
      },
    )
  }

  if (showGridStudioSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showGridStudioSheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
      modifier = Modifier.testTag("studio_grid_sheet"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Reference & Canvas Grid Studio", style = MaterialTheme.typography.titleLarge)
          TextButton(
            onClick = { showGridStudioSheet = false },
            modifier = Modifier.testTag("studio_grid_sheet_done"),
          ) {
            Text("Done")
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 12.dp)
              .padding(bottom = 24.dp),
        ) {
          GridControlPanel(
            config = uiState.drawing.project.customGrid,
            onApplyPreset = coordinator::applyGridPreset,
            onSetDimensions = coordinator::setCustomGridDimensions,
            onSelectDiagonalMode = coordinator::setGridDiagonalMode,
            onCustomAngleChange = coordinator::setGridCustomAngle,
            onSelectLabelMode = coordinator::setGridLabelMode,
            onSelectColor = coordinator::setGridColor,
            onOpacityChange = coordinator::setGridOpacity,
            onThicknessChange = coordinator::setGridThickness,
            onSelectLineStyle = coordinator::setGridLineStyle,
            onSelectDisplayTarget = coordinator::setGridDisplayTarget,
            onToggleGridLock = coordinator::toggleGridLock,
            onToggleImageLock = coordinator::toggleImageLock,
            onToggleGridLearning = coordinator::toggleGridLearningMode,
            onSelectGridLearningStage = coordinator::setGridLearningStage,
            onStepGridLearning = coordinator::stepGridLearningStage,
            onToggleGridLearningAutoFade = coordinator::toggleGridLearningAutoFade,
          )
        }
      }
    }
  }

  if (showAiTutorSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showAiTutorSheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
      modifier = Modifier.testTag("studio_ai_tutor_sheet"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Gemini Vision Tutor & Smart Layers", style = MaterialTheme.typography.titleLarge)
          TextButton(
            onClick = { showAiTutorSheet = false },
            modifier = Modifier.testTag("studio_ai_tutor_sheet_done"),
          ) {
            Text("Done")
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 12.dp)
              .padding(bottom = 24.dp),
        ) {
          val proj = uiState.drawing.project
          AiTutorPanel(
            reference = uiState.selectedReference,
            preparedBitmap = uiState.drawing.preparedBitmap,
            analysisStatus = uiState.drawing.tutorAnalysisStatus,
            visionAnalysis = proj.visionAnalysis,
            smartLayers = proj.smartLayers,
            activeMethod = proj.activeTutorMethod,
            activeStepIndex = proj.activeTutorStepIndex,
            showStepDemo = proj.tutorShowStepDemo,
            showLightVector = proj.tutorShowLightVector,
            autoSyncLayers = proj.tutorAutoSyncLayers,
            onAnalyzeReference = {
              coordinator.aiTutor.analyzeReference(uiState.selectedReference, uiState.drawing.prepConfig)
            },
            onSelectMethod = coordinator.aiTutor::selectTutorMethod,
            onGoToStep = coordinator.aiTutor::goToTutorStep,
            onPrevStep = coordinator.aiTutor::prevTutorStep,
            onNextStep = coordinator.aiTutor::nextTutorStep,
            onToggleStepDemo = coordinator.aiTutor::toggleTutorStepDemo,
            onToggleLightVector = coordinator.aiTutor::toggleTutorLightVector,
            onToggleAutoSyncLayers = coordinator.aiTutor::toggleTutorAutoSyncLayers,
            onToggleSmartLayerVisibility = coordinator.aiTutor::toggleSmartLayerVisibility,
            onToggleSmartLayerLock = coordinator.aiTutor::toggleSmartLayerLock,
            onSmartLayerOpacityChange = coordinator.aiTutor::setSmartLayerOpacity,
            onShowAllSmartLayers = { coordinator.aiTutor.setAllSmartLayersVisible(true) },
            onHideAllSmartLayers = { coordinator.aiTutor.setAllSmartLayersVisible(false) },
            onSpotlightStepLayers = coordinator.aiTutor::spotlightCurrentStepLayers,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioTopBar(
  isTabletStudio: Boolean,
  isNarrowPhone: Boolean,
  themeMode: ThemeMode,
  totalCount: Int,
  onCycleTheme: () -> Unit,
  onImportPhotos: () -> Unit,
  onCaptureCamera: () -> Unit,
  onOpenImportSheet: () -> Unit,
) {
  Column {
    TopAppBar(
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "DrawMate AI",
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.CloudDone,
                contentDescription = "Offline database synced",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(14.dp),
              )
              if (!isNarrowPhone) {
                Text(
                  text = if (isTabletStudio) "Offline Studio · $totalCount" else "Offline",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      },
      actions = {
        if (isTabletStudio) {
          FilledTonalButton(
            onClick = onImportPhotos,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("tablet_import_photos_btn"),
          ) {
            Icon(
              imageVector = Icons.Outlined.AddPhotoAlternate,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import")
          }
          Spacer(modifier = Modifier.width(8.dp))
          IconButton(
            onClick = onCaptureCamera,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("tablet_camera_btn"),
          ) {
            Icon(
              imageVector = Icons.Outlined.PhotoCamera,
              contentDescription = "Capture reference photo",
            )
          }
        } else {
          IconButton(
            onClick = onOpenImportSheet,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("topbar_import_btn"),
          ) {
            Icon(
              imageVector = Icons.Outlined.AddPhotoAlternate,
              contentDescription = "Import reference",
            )
          }
        }

        IconButton(
          onClick = onCycleTheme,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("theme_toggle_button"),
        ) {
          Icon(
            imageVector =
              when (themeMode) {
                ThemeMode.LIGHT -> Icons.Outlined.LightMode
                ThemeMode.DARK -> Icons.Outlined.DarkMode
                ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
              },
            contentDescription = "Switch theme (${themeMode.label})",
          )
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
}

@Composable
private fun MobileStudioBottomBar(
  currentTab: MobileTab,
  onSelectTab: (MobileTab) -> Unit,
) {
  NavigationBar(
    containerColor = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    windowInsets = WindowInsets.navigationBars,
  ) {
    MobileTab.entries.forEach { tab ->
      val selected = currentTab == tab
      val icon =
        when (tab) {
          MobileTab.GALLERY ->
            if (selected) Icons.Filled.CollectionsBookmark else Icons.Outlined.CollectionsBookmark
          MobileTab.COLLECTIONS ->
            if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
          MobileTab.STUDIO -> if (selected) Icons.Filled.Brush else Icons.Outlined.Brush
          MobileTab.FAVORITES ->
            if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
        }
      NavigationBarItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        icon = { Icon(imageVector = icon, contentDescription = tab.label) },
        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}"),
      )
    }
  }
}

@Composable
private fun MobileStudioNavigationRail(
  currentTab: MobileTab,
  onSelectTab: (MobileTab) -> Unit,
) {
  NavigationRail(
    containerColor = MaterialTheme.colorScheme.surface,
    windowInsets = WindowInsets.displayCutout,
  ) {
    Spacer(modifier = Modifier.weight(1f))
    MobileTab.entries.forEach { tab ->
      val selected = currentTab == tab
      val icon =
        when (tab) {
          MobileTab.GALLERY ->
            if (selected) Icons.Filled.CollectionsBookmark else Icons.Outlined.CollectionsBookmark
          MobileTab.COLLECTIONS ->
            if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
          MobileTab.STUDIO -> if (selected) Icons.Filled.Brush else Icons.Outlined.Brush
          MobileTab.FAVORITES ->
            if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
        }
      NavigationRailItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        icon = { Icon(imageVector = icon, contentDescription = tab.label) },
        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("rail_nav_${tab.name.lowercase()}"),
      )
    }
    Spacer(modifier = Modifier.weight(1f))
  }
}

@Composable
private fun MobileAdaptiveContent(
  uiState: StudioUiState,
  viewModel: StudioViewModel,
  onCreateFolder: () -> Unit,
  onEditFolder: (FolderEntity) -> Unit,
  onDeleteFolder: (FolderEntity) -> Unit,
  onRequestDeleteRef: (ReferenceItemEntity) -> Unit,
  onOpenImportSheet: () -> Unit,
  onOpenGridCustomizer: () -> Unit,
  onOpenAiTutor: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedContent(
    targetState = uiState.mobileTab,
    transitionSpec = { fadeIn() togetherWith fadeOut() },
    label = "mobile_tab_transition",
    modifier = modifier,
  ) { tab ->
    when (tab) {
      MobileTab.GALLERY -> {
        GalleryPane(
          references = uiState.filteredReferences,
          folders = uiState.folders,
          selectedReferenceId = uiState.selectedReference?.id,
          filterState = uiState.filterState,
          sortOption = uiState.sortOption,
          viewMode = uiState.viewMode,
          onSearchChange = viewModel::setSearchQuery,
          onCategorySelected = viewModel::setCategoryFilter,
          onStatusSelected = viewModel::setStatusFilter,
          onToggleFavoritesFilter = viewModel::toggleFavoritesOnlyFilter,
          onClearFilters = viewModel::clearAllFilters,
          onSortSelected = viewModel::setSortOption,
          onToggleViewMode = viewModel::toggleViewMode,
          onSelectReference = { item -> viewModel.selectReference(item.id, openStudioOnMobile = true) },
          onToggleFavorite = viewModel::toggleFavorite,
          onImportClick = onOpenImportSheet,
        )
      }
      MobileTab.COLLECTIONS -> {
        CollectionsPane(
          folders = uiState.folders,
          folderCounts = uiState.folderItemCounts,
          stats = uiState.stats,
          filterState = uiState.filterState,
          isCompactRail = false,
          onSelectAll = {
            viewModel.selectAllReferencesFilter()
            viewModel.setMobileTab(MobileTab.GALLERY)
          },
          onSelectFavorites = {
            viewModel.setMobileTab(MobileTab.FAVORITES)
          },
          onSelectStatus = { status ->
            viewModel.selectAllReferencesFilter()
            viewModel.setStatusFilter(status)
            viewModel.setMobileTab(MobileTab.GALLERY)
          },
          onSelectFolder = { folderId -> viewModel.openFolderInGallery(folderId) },
          onCreateFolderClick = onCreateFolder,
          onEditFolderClick = onEditFolder,
          onDeleteFolderClick = onDeleteFolder,
        )
      }
      MobileTab.STUDIO -> {
        StudyStudioPane(
          reference = uiState.selectedReference,
          folders = uiState.folders,
          studyTools = uiState.studyTools,
          customGrid = uiState.drawing.project.customGrid,
          tutorAnalysisStatus = uiState.drawing.tutorAnalysisStatus,
          visionAnalysis = uiState.drawing.project.visionAnalysis,
          smartLayers = uiState.drawing.project.smartLayers,
          activeTutorMethod = uiState.drawing.project.activeTutorMethod,
          activeTutorStepIndex = uiState.drawing.project.activeTutorStepIndex,
          tutorShowStepDemo = uiState.drawing.project.tutorShowStepDemo,
          tutorShowLightVector = uiState.drawing.project.tutorShowLightVector,
          timerState = uiState.timerState,
          showBackButton = true,
          onBackClick = { viewModel.setMobileTab(MobileTab.GALLERY) },
          onCycleGrid = viewModel::cycleGridOverlay,
          onOpenGridCustomizer = onOpenGridCustomizer,
          onAnalyzeVision = {
            viewModel.drawingCoordinator.aiTutor.analyzeReference(
              uiState.selectedReference,
              uiState.drawing.prepConfig,
            )
          },
          onOpenAiTutor = onOpenAiTutor,
          onToggleGrayscale = viewModel::toggleGrayscale,
          onToggleFlip = viewModel::toggleFlipHorizontal,
          onToggleFullscreen = { viewModel.setFullscreenStudy(true) },
          onToggleFavorite = viewModel::toggleFavorite,
          onUpdateStatus = viewModel::updateStatus,
          onUpdateTitle = viewModel::updateTitle,
          onUpdateCategory = viewModel::updateCategory,
          onUpdateFolder = viewModel::updateFolder,
          onUpdateNotes = viewModel::updateNotes,
          onToggleTimer = viewModel::togglePracticeTimer,
          onLogTimerSession = viewModel::saveAndResetTimer,
          onRequestDelete = onRequestDeleteRef,
          onOpenImagePrep = { ref -> viewModel.drawingCoordinator.openImagePrep(ref) },
          onOpenDrawingCanvas = { ref -> viewModel.drawingCoordinator.openDrawingCanvas(ref) },
        )
      }
      MobileTab.FAVORITES -> {
        GalleryPane(
          references = uiState.favoriteReferences,
          folders = uiState.folders,
          selectedReferenceId = uiState.selectedReference?.id,
          filterState = uiState.filterState.copy(favoritesOnly = true, folderFilterId = null),
          sortOption = uiState.sortOption,
          viewMode = uiState.viewMode,
          favoritesTabMode = true,
          onSearchChange = viewModel::setSearchQuery,
          onCategorySelected = viewModel::setCategoryFilter,
          onStatusSelected = viewModel::setStatusFilter,
          onToggleFavoritesFilter = {},
          onClearFilters = viewModel::clearAllFilters,
          onSortSelected = viewModel::setSortOption,
          onToggleViewMode = viewModel::toggleViewMode,
          onSelectReference = { item -> viewModel.selectReference(item.id, openStudioOnMobile = true) },
          onToggleFavorite = viewModel::toggleFavorite,
          onImportClick = onOpenImportSheet,
        )
      }
    }
  }
}

@Composable
private fun TabletThreePanelStudio(
  uiState: StudioUiState,
  viewModel: StudioViewModel,
  onCreateFolder: () -> Unit,
  onEditFolder: (FolderEntity) -> Unit,
  onDeleteFolder: (FolderEntity) -> Unit,
  onRequestDeleteRef: (ReferenceItemEntity) -> Unit,
  onOpenImportSheet: () -> Unit,
  onOpenGridCustomizer: () -> Unit,
  onOpenAiTutor: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var leftRatio by remember(uiState.leftPanelRatio) { mutableFloatStateOf(uiState.leftPanelRatio) }
  var rightRatio by remember(uiState.rightPanelRatio) { mutableFloatStateOf(uiState.rightPanelRatio) }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
    val handleWidth = 10.dp
    val availableWidth = (maxWidth - handleWidth * 2).coerceAtLeast(300.dp)

    val leftWidth = (availableWidth * leftRatio).coerceIn(190.dp, 320.dp)
    val rightWidth = (availableWidth * rightRatio).coerceIn(300.dp, 500.dp)

    Row(modifier = Modifier.fillMaxSize()) {
      // Panel 1: Collections & Library Filters
      CollectionsPane(
        folders = uiState.folders,
        folderCounts = uiState.folderItemCounts,
        stats = uiState.stats,
        filterState = uiState.filterState,
        isCompactRail = true,
        onSelectAll = viewModel::selectAllReferencesFilter,
        onSelectFavorites = viewModel::selectFavoritesLibrary,
        onSelectStatus = viewModel::setStatusFilter,
        onSelectFolder = viewModel::setFolderFilter,
        onCreateFolderClick = onCreateFolder,
        onEditFolderClick = onEditFolder,
        onDeleteFolderClick = onDeleteFolder,
        modifier =
          Modifier.width(leftWidth)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
            .testTag("tablet_left_panel"),
      )

      // Resizable Handle 1
      ResizablePanelHandle(
        onDragDelta = { deltaPx ->
          val deltaFraction = deltaPx / totalWidthPx
          leftRatio = (leftRatio + deltaFraction).coerceIn(0.16f, 0.32f)
        },
        onDragEnd = { viewModel.updatePanelRatios(leftRatio, rightRatio) },
        testTag = "resize_handle_left",
      )

      // Panel 2: Center Home Reference Gallery
      GalleryPane(
        references = uiState.filteredReferences,
        folders = uiState.folders,
        selectedReferenceId = uiState.selectedReference?.id,
        filterState = uiState.filterState,
        sortOption = uiState.sortOption,
        viewMode = uiState.viewMode,
        onSearchChange = viewModel::setSearchQuery,
        onCategorySelected = viewModel::setCategoryFilter,
        onStatusSelected = viewModel::setStatusFilter,
        onToggleFavoritesFilter = viewModel::toggleFavoritesOnlyFilter,
        onClearFilters = viewModel::clearAllFilters,
        onSortSelected = viewModel::setSortOption,
        onToggleViewMode = viewModel::toggleViewMode,
        onSelectReference = { item -> viewModel.selectReference(item.id, openStudioOnMobile = false) },
        onToggleFavorite = viewModel::toggleFavorite,
        onImportClick = onOpenImportSheet,
        modifier = Modifier.weight(1f).fillMaxHeight().testTag("tablet_center_panel"),
      )

      // Resizable Handle 2
      ResizablePanelHandle(
        onDragDelta = { deltaPx ->
          val deltaFraction = deltaPx / totalWidthPx
          rightRatio = (rightRatio - deltaFraction).coerceIn(0.25f, 0.48f)
        },
        onDragEnd = { viewModel.updatePanelRatios(leftRatio, rightRatio) },
        testTag = "resize_handle_right",
      )

      // Panel 3: Reference Study & Inspector Studio
      StudyStudioPane(
        reference = uiState.selectedReference,
        folders = uiState.folders,
        studyTools = uiState.studyTools,
        customGrid = uiState.drawing.project.customGrid,
        tutorAnalysisStatus = uiState.drawing.tutorAnalysisStatus,
        visionAnalysis = uiState.drawing.project.visionAnalysis,
        smartLayers = uiState.drawing.project.smartLayers,
        activeTutorMethod = uiState.drawing.project.activeTutorMethod,
        activeTutorStepIndex = uiState.drawing.project.activeTutorStepIndex,
        tutorShowStepDemo = uiState.drawing.project.tutorShowStepDemo,
        tutorShowLightVector = uiState.drawing.project.tutorShowLightVector,
        timerState = uiState.timerState,
        showBackButton = false,
        onCycleGrid = viewModel::cycleGridOverlay,
        onOpenGridCustomizer = onOpenGridCustomizer,
        onAnalyzeVision = {
          viewModel.drawingCoordinator.aiTutor.analyzeReference(
            uiState.selectedReference,
            uiState.drawing.prepConfig,
          )
        },
        onOpenAiTutor = onOpenAiTutor,
        onToggleGrayscale = viewModel::toggleGrayscale,
        onToggleFlip = viewModel::toggleFlipHorizontal,
        onToggleFullscreen = { viewModel.setFullscreenStudy(true) },
        onToggleFavorite = viewModel::toggleFavorite,
        onUpdateStatus = viewModel::updateStatus,
        onUpdateTitle = viewModel::updateTitle,
        onUpdateCategory = viewModel::updateCategory,
        onUpdateFolder = viewModel::updateFolder,
        onUpdateNotes = viewModel::updateNotes,
        onToggleTimer = viewModel::togglePracticeTimer,
        onLogTimerSession = viewModel::saveAndResetTimer,
        onRequestDelete = onRequestDeleteRef,
        onOpenImagePrep = { ref -> viewModel.drawingCoordinator.openImagePrep(ref) },
        onOpenDrawingCanvas = { ref -> viewModel.drawingCoordinator.openDrawingCanvas(ref) },
        modifier =
          Modifier.width(rightWidth)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("tablet_right_panel"),
      )
    }
  }
}

@Composable
private fun ResizablePanelHandle(
  onDragDelta: (Float) -> Unit,
  onDragEnd: () -> Unit,
  testTag: String,
) {
  Box(
    modifier =
      Modifier.width(10.dp)
        .fillMaxHeight()
        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        .pointerHoverIcon(PointerIcon.Crosshair)
        .pointerInput(Unit) {
          detectHorizontalDragGestures(
            onDragEnd = onDragEnd,
            onDragCancel = onDragEnd,
          ) { change, dragAmount ->
            change.consume()
            onDragDelta(dragAmount)
          }
        }
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.width(3.dp)
          .height(36.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
    )
  }
}

@Composable
private fun StudioStatusSnackbarHost(
  hostState: SnackbarHostState,
  modifier: Modifier = Modifier,
) {
  SnackbarHost(hostState = hostState, modifier = modifier) { data: SnackbarData ->
    Box(
      modifier =
        Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
          .shadow(4.dp, RoundedCornerShape(12.dp))
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.inverseSurface)
          .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
      Text(
        text = data.visuals.message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.inverseOnSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

