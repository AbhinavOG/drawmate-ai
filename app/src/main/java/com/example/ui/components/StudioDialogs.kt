package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.FolderAccent
import com.example.data.local.FolderEntity
import com.example.data.local.PracticeStatus
import com.example.data.local.ReferenceCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportSourceSheet(
  onDismiss: () -> Unit,
  onPickFromGallery: () -> Unit,
  onCaptureFromCamera: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Import Reference",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Images are copied safely to your offline studio library.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))

      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable {
              onDismiss()
              onPickFromGallery()
            }
            .testTag("import_gallery_option"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ) {
            Icon(
              imageVector = Icons.Outlined.Collections,
              contentDescription = null,
              modifier = Modifier.padding(12.dp).size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Choose from Photo Library",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Import one or multiple photos via Android Photo Picker",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable {
              onDismiss()
              onCaptureFromCamera()
            }
            .testTag("import_camera_option"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          ) {
            Icon(
              imageVector = Icons.Outlined.PhotoCamera,
              contentDescription = null,
              modifier = Modifier.padding(12.dp).size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Take Reference Photo",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Capture a still life, pose, or sketchbook page with Camera",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportReferenceDialog(
  uris: List<Uri>,
  folders: List<FolderEntity>,
  defaultFolderId: Long?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String, ReferenceCategory, Long?, PracticeStatus, String) -> Unit,
) {
  var title by remember(uris) {
    mutableStateOf(if (uris.size == 1) "New Drawing Study" else "Reference Batch")
  }
  var selectedCategory by remember { mutableStateOf(ReferenceCategory.SKETCH) }
  var selectedFolderId by remember(defaultFolderId) { mutableStateOf(defaultFolderId) }
  var selectedStatus by remember { mutableStateOf(PracticeStatus.NOT_STARTED) }
  var notes by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.widthIn(min = 280.dp, max = 520.dp).fillMaxWidth(0.92f),
    title = {
      Text(
        text = if (uris.size == 1) "Save Reference Study" else "Save ${uris.size} References",
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          uris.take(4).forEach { uri ->
            AsyncImage(
              model = uri,
              contentDescription = "Selected reference preview",
              modifier =
                Modifier.size(width = 96.dp, height = 72.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerLow),
              contentScale = ContentScale.Crop,
            )
          }
          if (uris.size > 4) {
            Surface(
              modifier = Modifier.size(width = 72.dp, height = 72.dp),
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text("+${uris.size - 4}", style = MaterialTheme.typography.titleMedium)
              }
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(if (uris.size == 1) "Study Title" else "Batch Title Prefix") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("import_title_input"),
        )

        Text(
          text = "Category",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ReferenceCategory.entries.forEach { category ->
            FilterChip(
              selected = selectedCategory == category,
              onClick = { selectedCategory = category },
              label = { Text(category.label) },
            )
          }
        }

        Text(
          text = "Practice Status",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PracticeStatus.entries.forEach { status ->
            FilterChip(
              selected = selectedStatus == status,
              onClick = { selectedStatus = status },
              label = { Text(status.label) },
            )
          }
        }

        if (folders.isNotEmpty()) {
          Text(
            text = "Collection Folder",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = selectedFolderId == null,
              onClick = { selectedFolderId = null },
              label = { Text("Unsorted") },
            )
            folders.forEach { folder ->
              FilterChip(
                selected = selectedFolderId == folder.id,
                onClick = { selectedFolderId = folder.id },
                label = { Text(folder.name) },
              )
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Initial Study Notes (optional)") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("import_notes_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(title, selectedCategory, selectedFolderId, selectedStatus, notes) },
        enabled = !isSaving,
        modifier = Modifier.testTag("confirm_import_button"),
      ) {
        Text(if (isSaving) "Saving..." else "Save Offline")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSaving) {
        Text("Cancel")
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderEditorDialog(
  initialName: String = "",
  initialDescription: String = "",
  initialAccent: FolderAccent = FolderAccent.TERRACOTTA,
  isEditing: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (String, String, FolderAccent) -> Unit,
) {
  var name by remember(initialName) { mutableStateOf(initialName) }
  var description by remember(initialDescription) { mutableStateOf(initialDescription) }
  var selectedAccent by remember(initialAccent) { mutableStateOf(initialAccent) }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.widthIn(min = 280.dp, max = 500.dp).fillMaxWidth(0.92f),
    title = {
      Text(
        text = if (isEditing) "Edit Collection" else "New Collection",
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Collection Name") },
          placeholder = { Text("e.g., Gesture Studies") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("folder_name_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description (optional)") },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("folder_desc_input"),
        )
        Text(
          text = "Studio Accent",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FolderAccent.entries.forEach { accent ->
            val selected = selectedAccent == accent
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .clickable { selectedAccent = accent }
                  .testTag("folder_accent_${accent.name}"),
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = Color(accent.hex),
                border =
                  if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
              ) {
                if (selected) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Outlined.Check,
                      contentDescription = accent.label,
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, description, selectedAccent) },
        enabled = name.trim().isNotEmpty(),
        modifier = Modifier.testTag("save_folder_button"),
      ) {
        Text(if (isEditing) "Update" else "Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun DeleteConfirmDialog(
  title: String,
  message: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.widthIn(min = 280.dp, max = 440.dp).fillMaxWidth(0.9f),
    title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        modifier = Modifier.testTag("confirm_delete_button"),
      ) {
        Text("Delete")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text("Keep")
      }
    },
  )
}
