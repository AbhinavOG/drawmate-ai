package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.LinearProgressIndicator
import com.example.data.local.CustomGridConfig
import com.example.data.local.FolderEntity
import com.example.data.local.GridOverlayMode
import com.example.data.local.PracticeStatus
import com.example.data.local.ReferenceCategory
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.ReferenceVisionAnalysis
import com.example.data.local.SmartLayerState
import com.example.data.local.SmartLayerType
import com.example.data.local.TutorAnalysisStatus
import com.example.data.local.TutorMethod
import com.example.ui.components.PracticeStatusPill
import com.example.ui.components.ReferenceImage
import com.example.ui.drawing.CustomGridOverlay
import com.example.ui.drawing.GridSurfaceKind
import com.example.ui.drawing.SmartConstructionOverlay
import com.example.ui.state.StudyToolsState
import com.example.ui.state.TimerState
import com.example.ui.theme.LocalStudioColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyStudioPane(
  reference: ReferenceItemEntity?,
  folders: List<FolderEntity>,
  studyTools: StudyToolsState,
  customGrid: CustomGridConfig = CustomGridConfig(),
  tutorAnalysisStatus: TutorAnalysisStatus = TutorAnalysisStatus.Idle,
  visionAnalysis: ReferenceVisionAnalysis? = null,
  smartLayers: List<SmartLayerState> = emptyList(),
  activeTutorMethod: TutorMethod = TutorMethod.LOOMIS,
  activeTutorStepIndex: Int = 0,
  tutorShowStepDemo: Boolean = true,
  tutorShowLightVector: Boolean = true,
  timerState: TimerState,
  showBackButton: Boolean = false,
  onBackClick: () -> Unit = {},
  onCycleGrid: () -> Unit,
  onOpenGridCustomizer: () -> Unit = {},
  onAnalyzeVision: () -> Unit = {},
  onOpenAiTutor: () -> Unit = {},
  onToggleGrayscale: () -> Unit,
  onToggleFlip: () -> Unit,
  onToggleFullscreen: () -> Unit,
  onToggleFavorite: (ReferenceItemEntity) -> Unit,
  onUpdateStatus: (Long, PracticeStatus) -> Unit,
  onUpdateTitle: (Long, String) -> Unit,
  onUpdateCategory: (Long, ReferenceCategory) -> Unit,
  onUpdateFolder: (Long, Long?) -> Unit,
  onUpdateNotes: (Long, String) -> Unit,
  onToggleTimer: (Long) -> Unit,
  onLogTimerSession: (Long) -> Unit,
  onRequestDelete: (ReferenceItemEntity) -> Unit,
  onOpenImagePrep: (ReferenceItemEntity) -> Unit = {},
  onOpenDrawingCanvas: (ReferenceItemEntity) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  if (reference == null) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Select a reference to study",
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = "Tap any artwork in your gallery to inspect values, proportions, and study notes.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (showBackButton) {
          OutlinedButton(onClick = onBackClick) {
            Text("Browse Gallery")
          }
        }
      }
    }
    return
  }

  var notesDraft by remember(reference.id) { mutableStateOf(reference.notes) }
  var notesDirty by remember(reference.id) { mutableStateOf(false) }
  val draftHolder = remember(reference.id) { NoteDraftHolder(reference.notes, false) }
  var showEditTitleDialog by remember { mutableStateOf(false) }
  val latestOnUpdateNotes by rememberUpdatedState(onUpdateNotes)

  // Keep draft synced if external update clears/modifies notes when not actively dirty
  LaunchedEffect(reference.notes) {
    if (!notesDirty && notesDraft != reference.notes) {
      notesDraft = reference.notes
      draftHolder.draft = reference.notes
      draftHolder.dirty = false
    }
  }

  // Debounced auto-save to Room offline DB
  LaunchedEffect(notesDraft, reference.id) {
    if (notesDirty) {
      delay(450L)
      onUpdateNotes(reference.id, notesDraft)
      notesDirty = false
      draftHolder.dirty = false
    }
  }

  // Flush unsaved note edits immediately when switching reference or navigating away
  DisposableEffect(reference.id) {
    onDispose {
      if (draftHolder.dirty) {
        latestOnUpdateNotes(reference.id, draftHolder.draft)
      }
    }
  }

  val isTimerForThis = timerState.referenceId == reference.id
  val elapsedSeconds = if (isTimerForThis) timerState.elapsedSeconds else 0
  val isTimerRunning = isTimerForThis && timerState.isRunning

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(bottom = 84.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top Studio Header
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (showBackButton) {
        IconButton(
          onClick = onBackClick,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back to gallery",
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = reference.title,
          style = MaterialTheme.typography.titleLarge,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PracticeStatusPill(status = reference.status, compact = true)
          if (reference.practiceMinutes > 0) {
            Text(
              text = "${formatStudioMinutes(reference.practiceMinutes)} practiced",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      IconButton(
        onClick = { showEditTitleDialog = true },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_rename_button"),
      ) {
        Icon(imageVector = Icons.Outlined.Edit, contentDescription = "Rename study")
      }
      IconButton(
        onClick = { onToggleFavorite(reference) },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_favorite_button"),
      ) {
        Icon(
          imageVector =
            if (reference.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
          contentDescription =
            if (reference.isFavorite) "Remove favorite" else "Favorite reference",
          tint =
            if (reference.isFavorite) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = { onRequestDelete(reference) },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_delete_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = "Delete reference",
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }

    val activeTutorSteps = visionAnalysis?.stepsFor(activeTutorMethod).orEmpty()
    val currentTutorStep =
      activeTutorSteps.getOrNull(
        activeTutorStepIndex.coerceIn(0, (activeTutorSteps.size - 1).coerceAtLeast(0))
      )
    val activeFocusLayers = currentTutorStep?.focusLayers.orEmpty().toSet()

    // Interactive Study Canvas with Synced Custom Grid, Smart Construction Layers, Value Check, Flip, Zoom/Pan
    InteractiveReferenceCanvas(
      imagePath = reference.imagePath,
      title = reference.title,
      studyTools = studyTools,
      customGrid = customGrid,
      visionAnalysis = visionAnalysis,
      smartLayers = smartLayers,
      activeFocusLayers = activeFocusLayers,
      showStepDemo = tutorShowStepDemo,
      showLightVector = tutorShowLightVector,
      onCycleGrid = onCycleGrid,
      onOpenGridCustomizer = onOpenGridCustomizer,
      onOpenAiTutor = onOpenAiTutor,
      onToggleGrayscale = onToggleGrayscale,
      onToggleFlip = onToggleFlip,
      onToggleFullscreen = onToggleFullscreen,
      isFullscreen = false,
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 640.dp)
          .heightIn(min = 180.dp, max = 290.dp)
          .padding(horizontal = 16.dp)
          .aspectRatio(4f / 3f, matchHeightConstraintsFirst = false)
          .align(Alignment.CenterHorizontally),
    )

    // Primary Studio Workflow Entry Actions: Image Preparation & Drawing Canvas
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = { onOpenImagePrep(reference) },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.weight(1f).testTag("studio_prepare_image_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Tune,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text("Prepare Image", maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Button(
        onClick = { onOpenDrawingCanvas(reference) },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.weight(1.1f).testTag("studio_draw_canvas_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Brush,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text("Drawing Canvas", maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }

    // Practice Session Timer Bar
    Surface(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Schedule,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Practice Timer",
            style = MaterialTheme.typography.labelLarge,
          )
          Text(
            text = formatSeconds(elapsedSeconds),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        FilledTonalButton(
          onClick = { onToggleTimer(reference.id) },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("studio_timer_toggle"),
        ) {
          Icon(
            imageVector = if (isTimerRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(4.dp))
          Text(if (isTimerRunning) "Pause" else "Start")
        }
        if (elapsedSeconds > 0) {
          OutlinedButton(
            onClick = { onLogTimerSession(reference.id) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.testTag("studio_timer_log"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Save,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text("Log")
          }
        }
      }
    }

    // Gemini Vision AI Tutor & 10 Smart Construction Layers Card
    StudioAiTutorCard(
      analysisStatus = tutorAnalysisStatus,
      visionAnalysis = visionAnalysis,
      smartLayers = smartLayers,
      activeMethod = activeTutorMethod,
      activeStepIndex = activeTutorStepIndex,
      onAnalyzeVision = onAnalyzeVision,
      onOpenAiTutor = onOpenAiTutor,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )

    // Practice Status Selector
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Practice Status",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PracticeStatus.entries.forEach { status ->
          FilterChip(
            selected = reference.status == status,
            onClick = { onUpdateStatus(reference.id, status) },
            label = { Text(status.label) },
            leadingIcon =
              if (reference.status == status) {
                {
                  Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else null,
            modifier = Modifier.testTag("studio_status_${status.name}"),
          )
        }
      }
    }

    // Category & Collection Assignment
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Category",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ReferenceCategory.entries.forEach { category ->
          FilterChip(
            selected = reference.category == category.label,
            onClick = { onUpdateCategory(reference.id, category) },
            label = { Text(category.label) },
          )
        }
      }

      if (folders.isNotEmpty()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "Collection",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = reference.folderId == null,
            onClick = { onUpdateFolder(reference.id, null) },
            label = { Text("Unsorted") },
          )
          folders.forEach { folder ->
            FilterChip(
              selected = reference.folderId == folder.id,
              onClick = { onUpdateFolder(reference.id, folder.id) },
              label = { Text(folder.name) },
            )
          }
        }
      }
    }

    HorizontalDivider(
      modifier = Modifier.padding(horizontal = 16.dp),
      color = MaterialTheme.colorScheme.outlineVariant,
    )

    // Artist Study Notes
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Artist Study Notes",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = if (notesDirty) "Saving..." else "Synced offline",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedTextField(
        value = notesDraft,
        onValueChange = {
          notesDraft = it
          notesDirty = true
          draftHolder.draft = it
          draftHolder.dirty = true
        },
        placeholder = {
          Text("Jot down proportion landmarks, light direction, palette mixes, or critique notes...")
        },
        minLines = 4,
        maxLines = 8,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("studio_notes_input"),
      )
    }
  }

  if (showEditTitleDialog) {
    var titleInput by remember(reference.title) { mutableStateOf(reference.title) }
    AlertDialog(
      onDismissRequest = { showEditTitleDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.widthIn(min = 280.dp, max = 460.dp).fillMaxWidth(0.92f),
      title = { Text("Rename Study", style = MaterialTheme.typography.headlineSmall) },
      text = {
        OutlinedTextField(
          value = titleInput,
          onValueChange = { titleInput = it },
          label = { Text("Study Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("rename_title_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateTitle(reference.id, titleInput)
            showEditTitleDialog = false
          },
          enabled = titleInput.trim().isNotEmpty(),
          modifier = Modifier.testTag("confirm_rename_button"),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditTitleDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
fun InteractiveReferenceCanvas(
  imagePath: String,
  title: String,
  studyTools: StudyToolsState,
  customGrid: CustomGridConfig = CustomGridConfig(),
  visionAnalysis: ReferenceVisionAnalysis? = null,
  smartLayers: List<SmartLayerState> = emptyList(),
  activeFocusLayers: Set<SmartLayerType> = emptySet(),
  showStepDemo: Boolean = true,
  showLightVector: Boolean = true,
  onCycleGrid: () -> Unit,
  onOpenGridCustomizer: () -> Unit = {},
  onOpenAiTutor: () -> Unit = {},
  onToggleGrayscale: () -> Unit,
  onToggleFlip: () -> Unit,
  onToggleFullscreen: () -> Unit,
  isFullscreen: Boolean,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  var scale by remember(imagePath) { mutableFloatStateOf(1f) }
  var offsetX by remember(imagePath) { mutableFloatStateOf(0f) }
  var offsetY by remember(imagePath) { mutableFloatStateOf(0f) }

  val grayscaleFilter =
    remember(studyTools.isGrayscale) {
      if (studyTools.isGrayscale) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
      } else {
        null
      }
    }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(studioColors.canvasBackdrop)
          .pointerInput(imagePath, customGrid.isImageLocked) {
            if (!customGrid.isImageLocked) {
              awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                  val event = awaitPointerEvent()
                  val pointerCount = event.changes.count { it.pressed }
                  val zoomChange = event.calculateZoom()
                  val panChange = event.calculatePan()
                  val isZooming = pointerCount > 1 && zoomChange != 1f
                  val isZoomed = scale > 1.01f
                  if (isZooming || isZoomed) {
                    val nextScale = (scale * zoomChange).coerceIn(1f, 5f)
                    scale = nextScale
                    if (nextScale > 1f) {
                      val maxPanX = (size.width * (nextScale - 1f)) / 2f
                      val maxPanY = (size.height * (nextScale - 1f)) / 2f
                      offsetX = (offsetX + panChange.x).coerceIn(-maxPanX, maxPanX)
                      offsetY = (offsetY + panChange.y).coerceIn(-maxPanY, maxPanY)
                    } else {
                      offsetX = 0f
                      offsetY = 0f
                    }
                    event.changes.forEach { it.consume() }
                  }
                } while (event.changes.any { it.pressed })
              }
            }
          }
          .pointerInput(imagePath, customGrid.isImageLocked) {
            if (!customGrid.isImageLocked) {
              detectTapGestures(
                onDoubleTap = {
                  scale = 1f
                  offsetX = 0f
                  offsetY = 0f
                }
              )
            }
          }
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            val flipSign = if (studyTools.isFlippedHorizontally) -1f else 1f
            scaleX = scale * flipSign
            scaleY = scale
            translationX = offsetX
            translationY = offsetY
          }
      ) {
        ReferenceImage(
          imagePath = imagePath,
          contentDescription = title,
          contentScale = ContentScale.Fit,
          colorFilter = grayscaleFilter,
          modifier = Modifier.fillMaxSize(),
        )
        SmartConstructionOverlay(
          analysis = visionAnalysis,
          smartLayers = smartLayers,
          activeFocusLayers = activeFocusLayers,
          showStepDemo = showStepDemo,
          showLightVector = showLightVector,
          compactLabels = !isFullscreen,
          surfaceTag = "smart_overlay_studio_ref",
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Study Grid Overlay Canvas (Method 3 CustomGridOverlay synced, or legacy StudyTools fallback)
      if (customGrid.enabled) {
        CustomGridOverlay(
          config = customGrid,
          surfaceKind = GridSurfaceKind.REFERENCE,
          modifier = Modifier.fillMaxSize(),
        )
      } else if (studyTools.gridMode != GridOverlayMode.NONE) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val lineColor = Color.White.copy(alpha = 0.65f)
          val shadowColor = Color.Black.copy(alpha = 0.35f)
          val strokePx = 1.5.dp.toPx()

          fun drawGridLine(start: Offset, end: Offset) {
            drawLine(color = shadowColor, start = start, end = end, strokeWidth = strokePx + 1.dp.toPx())
            drawLine(color = lineColor, start = start, end = end, strokeWidth = strokePx)
          }

          when (studyTools.gridMode) {
            GridOverlayMode.NONE -> Unit
            GridOverlayMode.THIRDS -> {
              listOf(1f / 3f, 2f / 3f).forEach { frac ->
                drawGridLine(Offset(size.width * frac, 0f), Offset(size.width * frac, size.height))
                drawGridLine(Offset(0f, size.height * frac), Offset(size.width, size.height * frac))
              }
            }
            GridOverlayMode.GRID_4X4 -> {
              listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                drawGridLine(Offset(size.width * frac, 0f), Offset(size.width * frac, size.height))
                drawGridLine(Offset(0f, size.height * frac), Offset(size.width, size.height * frac))
              }
            }
            GridOverlayMode.CROSSHAIR -> {
              drawGridLine(Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height))
              drawGridLine(Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f))
            }
          }
        }
      }

      if (scale > 1.05f) {
        Surface(
          modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.6f),
          contentColor = Color.White,
          onClick = {
            scale = 1f
            offsetX = 0f
            offsetY = 0f
          },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.RestartAlt,
              contentDescription = "Reset zoom",
              modifier = Modifier.size(16.dp),
            )
            Text("${"%.1f".format(scale)}×", style = MaterialTheme.typography.labelSmall)
          }
        }
      }

      Surface(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(8.dp)
            .minimumInteractiveComponentSize()
            .testTag("studio_fullscreen_button"),
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.55f),
        contentColor = Color.White,
        onClick = onToggleFullscreen,
      ) {
        Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              if (isFullscreen) Icons.Outlined.CloseFullscreen else Icons.Outlined.Fullscreen,
            contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen study mode",
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    // Studio Drawing Tools Strip
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilterChip(
        selected = customGrid.enabled || studyTools.gridMode != GridOverlayMode.NONE,
        onClick = onCycleGrid,
        label = {
          Text(
            if (customGrid.enabled) customGrid.summaryLabel
            else studyTools.gridMode.label
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.GridOn,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.testTag("studio_grid_toggle"),
      )

      FilterChip(
        selected = customGrid.enabled,
        onClick = onOpenGridCustomizer,
        label = { Text("Grid Studio") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.testTag("studio_custom_grid_button"),
      )

      FilterChip(
        selected = visionAnalysis != null,
        onClick = onOpenAiTutor,
        label = { Text(if (visionAnalysis != null) "AI Guides" else "AI Tutor") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.testTag("studio_ai_guides_chip"),
      )

      FilterChip(
        selected = studyTools.isGrayscale,
        onClick = onToggleGrayscale,
        label = { Text("Values (B&W)") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Contrast,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.testTag("studio_grayscale_toggle"),
      )

      FilterChip(
        selected = studyTools.isFlippedHorizontally,
        onClick = onToggleFlip,
        label = { Text("Mirror") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Flip,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        modifier = Modifier.testTag("studio_flip_toggle"),
      )

      if (scale > 1.05f) {
        FilterChip(
          selected = false,
          onClick = {
            scale = 1f
            offsetX = 0f
            offsetY = 0f
          },
          label = { Text("Reset Zoom") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.ZoomOutMap,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }
    }
  }
}

private class NoteDraftHolder(var draft: String, var dirty: Boolean)

private fun formatSeconds(totalSeconds: Int): String {
  val minutes = totalSeconds / 60
  val seconds = totalSeconds % 60
  return "%02d:%02d".format(minutes, seconds)
}

private fun formatStudioMinutes(minutes: Int): String {
  if (minutes < 60) return "${minutes}m"
  val hours = minutes / 60
  val rem = minutes % 60
  return if (rem == 0) "${hours}h" else "${hours}h ${rem}m"
}

@Composable
private fun StudioAiTutorCard(
  analysisStatus: TutorAnalysisStatus,
  visionAnalysis: ReferenceVisionAnalysis?,
  smartLayers: List<SmartLayerState>,
  activeMethod: TutorMethod,
  activeStepIndex: Int,
  onAnalyzeVision: () -> Unit,
  onOpenAiTutor: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isAnalyzing = analysisStatus is TutorAnalysisStatus.Analyzing
  Surface(
    modifier = modifier.testTag("studio_ai_tutor_card"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text("Gemini Vision AI Tutor", style = MaterialTheme.typography.titleSmall)
          Text(
            text =
              if (visionAnalysis != null)
                "${visionAnalysis.subject} · ${visionAnalysis.complexity}"
              else "Loomis (11 steps), Block-In (10 steps) & 10 Smart Layers",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (visionAnalysis != null) {
          val steps = visionAnalysis.stepsFor(activeMethod)
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text =
                "${activeMethod.shortLabel} · ${activeStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0)) + 1}/${steps.size}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      if (isAnalyzing) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      }

      if (analysisStatus is TutorAnalysisStatus.Error) {
        Text(
          text = analysisStatus.message,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      if (visionAnalysis != null) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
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
              Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(13.dp))
              Text(visionAnalysis.lightDirection, style = MaterialTheme.typography.labelSmall)
            }
          }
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
              Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(13.dp))
              Text(
                "${smartLayers.count { it.isVisible }}/10 Smart Layers",
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (visionAnalysis == null) {
          FilledTonalButton(
            onClick = onAnalyzeVision,
            enabled = !isAnalyzing,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).testTag("studio_analyze_vision_button"),
          ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(6.dp))
            Text(if (isAnalyzing) "Analyzing..." else "Analyze with Gemini")
          }
        } else {
          OutlinedButton(
            onClick = onAnalyzeVision,
            enabled = !isAnalyzing,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.testTag("studio_analyze_vision_button"),
          ) {
            Text(if (isAnalyzing) "Analyzing..." else "Re-analyze")
          }
        }
        FilledTonalButton(
          onClick = onOpenAiTutor,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).testTag("studio_open_ai_tutor_button"),
        ) {
          Text(if (visionAnalysis == null) "Open Tutor" else "Steps & 10 Layers")
        }
      }
    }
  }
}
