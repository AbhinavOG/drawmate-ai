package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RotateLeft
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CropAspectPreset
import com.example.data.local.CropRectNormalized
import com.example.data.local.CustomGridConfig
import com.example.data.local.ImagePrepConfig
import com.example.data.local.ImagePrepRenderer
import com.example.data.local.ReferenceItemEntity
import com.example.ui.components.ReferenceImage
import com.example.ui.drawing.CustomGridOverlay
import com.example.ui.drawing.GridSurfaceKind
import com.example.ui.theme.LocalStudioColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePreparationScreen(
  references: List<ReferenceItemEntity>,
  selectedReference: ReferenceItemEntity?,
  prepConfig: ImagePrepConfig,
  customGrid: CustomGridConfig = CustomGridConfig(),
  onSelectReference: (ReferenceItemEntity) -> Unit,
  onOpenImportSheet: () -> Unit,
  onUpdatePrep: ((ImagePrepConfig) -> ImagePrepConfig) -> Unit,
  onApplyAspectPreset: (CropAspectPreset) -> Unit,
  onRotateBy: (Float) -> Unit,
  onResetAll: () -> Unit,
  onSavePrep: () -> Unit,
  onBack: () -> Unit,
  onProceedToCanvas: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isCropEditing by remember { mutableStateOf(false) }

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
              modifier = Modifier.minimumInteractiveComponentSize().testTag("prep_back_button"),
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
                text = "Image Preparation",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (selectedReference != null) {
                Text(
                  text = selectedReference.title,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          },
          actions = {
            IconButton(
              onClick = onResetAll,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("prep_reset_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.RestartAlt,
                contentDescription = "Reset adjustments",
              )
            }
            IconButton(
              onClick = onSavePrep,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("prep_save_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Save,
                contentDescription = "Save preparation",
              )
            }
            FilledTonalButton(
              onClick = onProceedToCanvas,
              enabled = selectedReference != null,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier.padding(end = 8.dp).testTag("prep_open_canvas_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Brush,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Draw")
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
      // Image Selection Strip
      ImageSelectionStrip(
        references = references,
        selectedReferenceId = selectedReference?.id,
        onSelectReference = onSelectReference,
        onImportClick = onOpenImportSheet,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (selectedReference == null) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
          ) {
            Text("Choose or import a reference image", style = MaterialTheme.typography.headlineSmall)
            Button(onClick = onOpenImportSheet) {
              Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("Import Reference")
            }
          }
        }
      } else {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
          val isWide = maxWidth >= 720.dp
          if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
              PrepPreviewViewport(
                reference = selectedReference,
                prep = prepConfig,
                customGrid = customGrid,
                isCropEditing = isCropEditing,
                onUpdatePrep = onUpdatePrep,
                modifier = Modifier.weight(1.1f).fillMaxHeight().padding(16.dp),
              )
              VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              PrepControlsPanel(
                prep = prepConfig,
                isCropEditing = isCropEditing,
                onToggleCropEditing = { isCropEditing = !isCropEditing },
                onUpdatePrep = onUpdatePrep,
                onApplyAspectPreset = onApplyAspectPreset,
                onRotateBy = onRotateBy,
                onResetAll = onResetAll,
                onProceedToCanvas = onProceedToCanvas,
                modifier =
                  Modifier.widthIn(min = 310.dp, max = 420.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
              )
            }
          } else {
            Column(modifier = Modifier.fillMaxSize()) {
              PrepPreviewViewport(
                reference = selectedReference,
                prep = prepConfig,
                customGrid = customGrid,
                isCropEditing = isCropEditing,
                onUpdatePrep = onUpdatePrep,
                modifier =
                  Modifier.fillMaxWidth()
                    .heightIn(min = 210.dp, max = 310.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              PrepControlsPanel(
                prep = prepConfig,
                isCropEditing = isCropEditing,
                onToggleCropEditing = { isCropEditing = !isCropEditing },
                onUpdatePrep = onUpdatePrep,
                onApplyAspectPreset = onApplyAspectPreset,
                onRotateBy = onRotateBy,
                onResetAll = onResetAll,
                onProceedToCanvas = onProceedToCanvas,
                modifier =
                  Modifier.weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ImageSelectionStrip(
  references: List<ReferenceItemEntity>,
  selectedReferenceId: Long?,
  onSelectReference: (ReferenceItemEntity) -> Unit,
  onImportClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f))
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      modifier =
        Modifier.height(54.dp)
          .clip(RoundedCornerShape(10.dp))
          .clickable(onClick = onImportClick)
          .testTag("prep_import_chip"),
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Import new", modifier = Modifier.size(18.dp))
        Text("Import", style = MaterialTheme.typography.labelLarge)
      }
    }

    references.forEach { item ->
      val selected = item.id == selectedReferenceId
      Surface(
        modifier =
          Modifier.size(width = 68.dp, height = 54.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelectReference(item) }
            .testTag("prep_select_ref_${item.id}"),
        shape = RoundedCornerShape(10.dp),
        border =
          BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
          ),
      ) {
        ReferenceImage(
          imagePath = item.imagePath,
          contentDescription = item.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun PrepPreviewViewport(
  reference: ReferenceItemEntity,
  prep: ImagePrepConfig,
  customGrid: CustomGridConfig,
  isCropEditing: Boolean,
  onUpdatePrep: ((ImagePrepConfig) -> ImagePrepConfig) -> Unit,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  val colorFilter =
    remember(prep.brightness, prep.contrast, prep.isGrayscale) {
      ColorFilter.colorMatrix(
        ImagePrepRenderer.buildComposeColorMatrix(
          brightness = prep.brightness,
          contrast = prep.contrast,
          isGrayscale = prep.isGrayscale,
        )
      )
    }

  Surface(
    modifier = modifier.clipToBounds(),
    shape = RoundedCornerShape(16.dp),
    color = studioColors.canvasBackdrop,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(isCropEditing, reference.id, customGrid.isImageLocked) {
            if (!isCropEditing && !customGrid.isImageLocked) {
              detectTransformGestures { _, pan, zoom, _ ->
                onUpdatePrep { curr ->
                  val nextZoom = (curr.zoomScale * zoom).coerceIn(0.5f, 4.5f)
                  val limit = 400f * nextZoom
                  curr.copy(
                    zoomScale = nextZoom,
                    panX = (curr.panX + pan.x).coerceIn(-limit, limit),
                    panY = (curr.panY + pan.y).coerceIn(-limit, limit),
                  )
                }
              }
            }
          }
          .pointerInput(reference.id, customGrid.isImageLocked) {
            if (!customGrid.isImageLocked) {
              detectTapGestures(
                onDoubleTap = {
                  onUpdatePrep { it.copy(zoomScale = 1f, panX = 0f, panY = 0f) }
                }
              )
            }
          },
      contentAlignment = Alignment.Center,
    ) {
      // Subtle checkerboard grid behind the preview so opacity adjustments are clear
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cell = 18.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        val c1 = Color.Black.copy(alpha = 0.04f)
        for (r in 0..rows) {
          for (c in 0..cols) {
            if ((r + c) % 2 == 0) {
              drawRect(c1, Offset(c * cell, r * cell), Size(cell, cell))
            }
          }
        }
      }

      Box(
        modifier =
          Modifier.fillMaxSize().padding(12.dp).graphicsLayer {
            val sx = if (prep.flipHorizontal) -1f else 1f
            val sy = if (prep.flipVertical) -1f else 1f
            scaleX = prep.zoomScale * sx
            scaleY = prep.zoomScale * sy
            translationX = prep.panX
            translationY = prep.panY
            rotationZ = prep.rotationDegrees
            alpha = prep.opacity
          },
        contentAlignment = Alignment.Center,
      ) {
        ReferenceImage(
          imagePath = reference.imagePath,
          contentDescription = reference.title,
          contentScale = ContentScale.Fit,
          colorFilter = colorFilter,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Interactive Crop Overlay
      if (isCropEditing || !prep.cropRect.isDefault) {
        InteractiveCropOverlay(
          cropRect = prep.cropRect,
          interactive = isCropEditing,
          onCropChange = { nextRect -> onUpdatePrep { it.copy(cropRect = nextRect) } },
          modifier = Modifier.fillMaxSize().padding(12.dp),
        )
      }

      // Synced Method 3 Grid Overlay on Reference Preview
      CustomGridOverlay(
        config = customGrid,
        surfaceKind = GridSurfaceKind.REFERENCE,
        modifier = Modifier.fillMaxSize().padding(12.dp),
      )

      // Status Pill Badges
      Row(
        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.62f),
          contentColor = Color.White,
        ) {
          Text(
            text = "${"%.1f".format(prep.zoomScale)}× · ${prep.rotationDegrees.roundToInt()}°",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
        if (isCropEditing) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Text(
              text = "Drag corners to crop",
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }
    }
  }
}

private enum class DragHandle {
  TOP_LEFT,
  TOP_RIGHT,
  BOTTOM_LEFT,
  BOTTOM_RIGHT,
  CENTER,
}

@Composable
private fun InteractiveCropOverlay(
  cropRect: CropRectNormalized,
  interactive: Boolean,
  onCropChange: (CropRectNormalized) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeHandle by remember { mutableStateOf<DragHandle?>(null) }

  Canvas(
    modifier =
      modifier.then(
        if (interactive) {
          Modifier.pointerInput(cropRect) {
            detectDragGestures(
              onDragStart = { start ->
                val w = size.width.toFloat().coerceAtLeast(1f)
                val h = size.height.toFloat().coerceAtLeast(1f)
                val nx = start.x / w
                val ny = start.y / h
                val thresh = 0.14f
                activeHandle =
                  when {
                    kotlin.math.abs(nx - cropRect.left) < thresh &&
                      kotlin.math.abs(ny - cropRect.top) < thresh -> DragHandle.TOP_LEFT
                    kotlin.math.abs(nx - cropRect.right) < thresh &&
                      kotlin.math.abs(ny - cropRect.top) < thresh -> DragHandle.TOP_RIGHT
                    kotlin.math.abs(nx - cropRect.left) < thresh &&
                      kotlin.math.abs(ny - cropRect.bottom) < thresh -> DragHandle.BOTTOM_LEFT
                    kotlin.math.abs(nx - cropRect.right) < thresh &&
                      kotlin.math.abs(ny - cropRect.bottom) < thresh -> DragHandle.BOTTOM_RIGHT
                    nx in cropRect.left..cropRect.right && ny in cropRect.top..cropRect.bottom ->
                      DragHandle.CENTER
                    else -> null
                  }
              },
              onDragEnd = { activeHandle = null },
              onDragCancel = { activeHandle = null },
            ) { change, dragAmount ->
              val handle = activeHandle ?: return@detectDragGestures
              change.consume()
              val w = size.width.toFloat().coerceAtLeast(1f)
              val h = size.height.toFloat().coerceAtLeast(1f)
              val dx = dragAmount.x / w
              val dy = dragAmount.y / h
              val minSpan = 0.15f

              val next =
                when (handle) {
                  DragHandle.TOP_LEFT ->
                    cropRect.copy(
                      left = (cropRect.left + dx).coerceIn(0f, cropRect.right - minSpan),
                      top = (cropRect.top + dy).coerceIn(0f, cropRect.bottom - minSpan),
                    )
                  DragHandle.TOP_RIGHT ->
                    cropRect.copy(
                      right = (cropRect.right + dx).coerceIn(cropRect.left + minSpan, 1f),
                      top = (cropRect.top + dy).coerceIn(0f, cropRect.bottom - minSpan),
                    )
                  DragHandle.BOTTOM_LEFT ->
                    cropRect.copy(
                      left = (cropRect.left + dx).coerceIn(0f, cropRect.right - minSpan),
                      bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minSpan, 1f),
                    )
                  DragHandle.BOTTOM_RIGHT ->
                    cropRect.copy(
                      right = (cropRect.right + dx).coerceIn(cropRect.left + minSpan, 1f),
                      bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minSpan, 1f),
                    )
                  DragHandle.CENTER -> {
                    val rw = cropRect.width
                    val rh = cropRect.height
                    val newLeft = (cropRect.left + dx).coerceIn(0f, 1f - rw)
                    val newTop = (cropRect.top + dy).coerceIn(0f, 1f - rh)
                    CropRectNormalized(newLeft, newTop, newLeft + rw, newTop + rh)
                  }
                }
              onCropChange(next)
            }
          }
        } else {
          Modifier
        }
      )
  ) {
    val l = cropRect.left * size.width
    val t = cropRect.top * size.height
    val r = cropRect.right * size.width
    val b = cropRect.bottom * size.height
    val rect = Rect(l, t, r, b)

    val maskColor = Color.Black.copy(alpha = 0.45f)
    // Shade outside crop frame
    drawRect(maskColor, Offset.Zero, Size(size.width, t))
    drawRect(maskColor, Offset(0f, b), Size(size.width, size.height - b))
    drawRect(maskColor, Offset(0f, t), Size(l, b - t))
    drawRect(maskColor, Offset(r, t), Size(size.width - r, b - t))

    // Crop border
    val borderColor = if (interactive) Color(0xFFD97E5C) else Color.White.copy(alpha = 0.85f)
    drawRect(borderColor, rect.topLeft, rect.size, style = Stroke(width = 2.dp.toPx()))

    // Thirds guide inside crop box
    val thirdColor = Color.White.copy(alpha = 0.35f)
    listOf(1f / 3f, 2f / 3f).forEach { f ->
      val gx = l + rect.width * f
      val gy = t + rect.height * f
      drawLine(thirdColor, Offset(gx, t), Offset(gx, b), 1.dp.toPx())
      drawLine(thirdColor, Offset(l, gy), Offset(r, gy), 1.dp.toPx())
    }

    if (interactive) {
      val handleRadius = 8.dp.toPx()
      listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { corner ->
        drawCircle(Color.White, radius = handleRadius, center = corner)
        drawCircle(borderColor, radius = handleRadius, center = corner, style = Stroke(2.dp.toPx()))
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrepControlsPanel(
  prep: ImagePrepConfig,
  isCropEditing: Boolean,
  onToggleCropEditing: () -> Unit,
  onUpdatePrep: ((ImagePrepConfig) -> ImagePrepConfig) -> Unit,
  onApplyAspectPreset: (CropAspectPreset) -> Unit,
  onRotateBy: (Float) -> Unit,
  onResetAll: () -> Unit,
  onProceedToCanvas: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Crop Card
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Crop & Framing", style = MaterialTheme.typography.titleSmall)
          }
          FilterChip(
            selected = isCropEditing,
            onClick = onToggleCropEditing,
            label = { Text(if (isCropEditing) "Done Cropping" else "Edit Handles") },
            modifier = Modifier.testTag("prep_crop_toggle"),
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          CropAspectPreset.entries.forEach { preset ->
            FilterChip(
              selected = preset == CropAspectPreset.FREE && prep.cropRect.isDefault,
              onClick = { onApplyAspectPreset(preset) },
              label = { Text(preset.label) },
              modifier = Modifier.testTag("prep_crop_${preset.name}"),
            )
          }
        }
      }
    }

    // 2. Transform Card (Rotate, Flip H/V, Zoom/Pan)
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Rotate, Flip & Zoom", style = MaterialTheme.typography.titleSmall)

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { onRotateBy(-90f) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.testTag("prep_rotate_ccw"),
          ) {
            Icon(Icons.Outlined.RotateLeft, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("-90°")
          }
          OutlinedButton(
            onClick = { onRotateBy(90f) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.testTag("prep_rotate_cw"),
          ) {
            Icon(Icons.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("+90°")
          }
          FilterChip(
            selected = prep.flipHorizontal,
            onClick = { onUpdatePrep { it.copy(flipHorizontal = !it.flipHorizontal) } },
            label = { Text("Flip H") },
            leadingIcon = { Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("prep_flip_h"),
          )
          FilterChip(
            selected = prep.flipVertical,
            onClick = { onUpdatePrep { it.copy(flipVertical = !it.flipVertical) } },
            label = { Text("Flip V") },
            leadingIcon = { Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("prep_flip_v"),
          )
        }

        PrepSliderRow(
          label = "Rotation",
          valueText = "${prep.rotationDegrees.roundToInt()}°",
          value = prep.rotationDegrees,
          valueRange = -180f..180f,
          onValueChange = { deg -> onUpdatePrep { it.copy(rotationDegrees = deg) } },
        )

        PrepSliderRow(
          label = "Zoom & Pan",
          valueText = "${"%.1f".format(prep.zoomScale)}×",
          value = prep.zoomScale,
          valueRange = 0.5f..4.0f,
          onValueChange = { z -> onUpdatePrep { it.copy(zoomScale = z) } },
        )

        if (prep.zoomScale != 1f || prep.panX != 0f || prep.panY != 0f) {
          OutlinedButton(
            onClick = { onUpdatePrep { it.copy(zoomScale = 1f, panX = 0f, panY = 0f) } },
            modifier = Modifier.testTag("prep_reset_zoom"),
          ) {
            Text("Reset Zoom & Pan")
          }
        }
      }
    }

    // 3. Tone & Value Card (Brightness, Contrast, Grayscale, Opacity)
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.Contrast, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Value & Opacity", style = MaterialTheme.typography.titleSmall)
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text("Grayscale", style = MaterialTheme.typography.labelLarge)
            Switch(
              checked = prep.isGrayscale,
              onCheckedChange = { checked -> onUpdatePrep { it.copy(isGrayscale = checked) } },
              modifier = Modifier.testTag("prep_grayscale_toggle"),
            )
          }
        }

        PrepSliderRow(
          label = "Brightness",
          valueText = "${(prep.brightness * 100f).roundToInt()}%",
          value = prep.brightness,
          valueRange = -0.5f..0.5f,
          onValueChange = { b -> onUpdatePrep { it.copy(brightness = b) } },
        )

        PrepSliderRow(
          label = "Contrast",
          valueText = "${(prep.contrast * 100f).roundToInt()}%",
          value = prep.contrast,
          valueRange = 0.4f..2.0f,
          onValueChange = { c -> onUpdatePrep { it.copy(contrast = c) } },
        )

        PrepSliderRow(
          label = "Guide Opacity",
          valueText = "${(prep.opacity * 100f).roundToInt()}%",
          value = prep.opacity,
          valueRange = 0.1f..1.0f,
          onValueChange = { op -> onUpdatePrep { it.copy(opacity = op) } },
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onResetAll,
        modifier = Modifier.weight(1f),
      ) {
        Text("Reset All")
      }
      Button(
        onClick = onProceedToCanvas,
        modifier = Modifier.weight(1.4f).testTag("prep_cta_start_drawing"),
      ) {
        Icon(Icons.Outlined.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Start Drawing")
      }
    }
  }
}

@Composable
private fun PrepSliderRow(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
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
    )
  }
}
