package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FolderEntity
import com.example.data.local.PracticeStatus
import com.example.ui.components.FolderAccentDot
import com.example.ui.state.FilterState
import com.example.ui.state.StudioStats

@Composable
fun CollectionsPane(
  folders: List<FolderEntity>,
  folderCounts: Map<Long, Int>,
  stats: StudioStats,
  filterState: FilterState,
  isCompactRail: Boolean,
  onSelectAll: () -> Unit,
  onSelectFavorites: () -> Unit,
  onSelectStatus: (PracticeStatus) -> Unit,
  onSelectFolder: (Long) -> Unit,
  onCreateFolderClick: () -> Unit,
  onEditFolderClick: (FolderEntity) -> Unit,
  onDeleteFolderClick: (FolderEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding =
      PaddingValues(
        horizontal = if (isCompactRail) 12.dp else 16.dp,
        vertical = if (isCompactRail) 12.dp else 16.dp,
      ),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Studio Practice Summary Card
    item(key = "studio_summary") {
      val progress =
        if (stats.totalCount > 0) stats.completedCount.toFloat() / stats.totalCount.toFloat()
        else 0f
      Surface(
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Studio Progress",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${stats.completedCount}/${stats.totalCount} done",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
            strokeCap = StrokeCap.Round,
          )
          Text(
            text = "${formatMinutesLabel(stats.totalPracticeMinutes)} logged offline",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Library Views
    item(key = "library_header") {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "LIBRARY",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
    }

    item(key = "all_refs") {
      SidebarNavItem(
        icon = Icons.Outlined.CollectionsBookmark,
        label = "All References",
        count = stats.totalCount,
        selected =
          filterState.folderFilterId == null &&
            !filterState.favoritesOnly &&
            filterState.statusFilter == null &&
            filterState.categoryFilter == null,
        onClick = onSelectAll,
        testTag = "nav_all_references",
      )
    }

    item(key = "favorites_refs") {
      SidebarNavItem(
        icon = Icons.Outlined.FavoriteBorder,
        label = "Favorites",
        count = stats.favoritesCount,
        selected = filterState.favoritesOnly,
        onClick = onSelectFavorites,
        testTag = "nav_favorites_filter",
      )
    }

    // Collections / Folders Section
    item(key = "folders_header") {
      HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "COLLECTIONS",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilledTonalButton(
          onClick = onCreateFolderClick,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier.testTag("new_collection_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(4.dp))
          Text("New", style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    if (folders.isEmpty()) {
      item(key = "empty_folders") {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Organize by subject or project",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = "Create collections like Portrait Lighting, Hands, or Perspective Studies.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(items = folders, key = { it.id }) { folder ->
        FolderRowItem(
          folder = folder,
          count = folderCounts[folder.id] ?: 0,
          selected = filterState.folderFilterId == folder.id,
          onClick = { onSelectFolder(folder.id) },
          onEdit = { onEditFolderClick(folder) },
          onDelete = { onDeleteFolderClick(folder) },
        )
      }
    }

    // Status Quick Filters
    item(key = "status_header") {
      HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
      )
      Text(
        text = "PRACTICE STATUS",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
    }

    item(key = "status_not_started") {
      SidebarNavItem(
        icon = Icons.Outlined.RadioButtonUnchecked,
        label = PracticeStatus.NOT_STARTED.label,
        count = stats.notStartedCount,
        selected = filterState.statusFilter == PracticeStatus.NOT_STARTED,
        onClick = { onSelectStatus(PracticeStatus.NOT_STARTED) },
        testTag = "nav_status_not_started",
      )
    }

    item(key = "status_in_progress") {
      SidebarNavItem(
        icon = Icons.Outlined.Timelapse,
        label = PracticeStatus.IN_PROGRESS.label,
        count = stats.inProgressCount,
        selected = filterState.statusFilter == PracticeStatus.IN_PROGRESS,
        onClick = { onSelectStatus(PracticeStatus.IN_PROGRESS) },
        testTag = "nav_status_in_progress",
      )
    }

    item(key = "status_completed") {
      SidebarNavItem(
        icon = Icons.Outlined.CheckCircle,
        label = PracticeStatus.COMPLETED.label,
        count = stats.completedCount,
        selected = filterState.statusFilter == PracticeStatus.COMPLETED,
        onClick = { onSelectStatus(PracticeStatus.COMPLETED) },
        testTag = "nav_status_completed",
      )
    }

    item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
  }
}

@Composable
private fun SidebarNavItem(
  icon: ImageVector,
  label: String,
  count: Int,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surface,
    contentColor =
      if (selected) MaterialTheme.colorScheme.onPrimaryContainer
      else MaterialTheme.colorScheme.onSurface,
    border =
      if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
      else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelMedium,
      )
    }
  }
}

@Composable
private fun FolderRowItem(
  folder: FolderEntity,
  count: Int,
  selected: Boolean,
  onClick: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag("folder_item_${folder.id}"),
    shape = RoundedCornerShape(12.dp),
    color =
      if (selected) MaterialTheme.colorScheme.secondaryContainer
      else MaterialTheme.colorScheme.surface,
    contentColor =
      if (selected) MaterialTheme.colorScheme.onSecondaryContainer
      else MaterialTheme.colorScheme.onSurface,
    border =
      BorderStroke(
        1.dp,
        if (selected) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.outlineVariant,
      ),
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      FolderAccentDot(accentName = folder.accentName)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = folder.name,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (folder.description.isNotBlank()) {
          Text(
            text = folder.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Box {
        IconButton(
          onClick = { showMenu = true },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("folder_menu_${folder.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.MoreVert,
            contentDescription = "Collection options for ${folder.name}",
            modifier = Modifier.size(18.dp),
          )
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
          DropdownMenuItem(
            text = { Text("Edit Collection") },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
            onClick = {
              showMenu = false
              onEdit()
            },
            modifier = Modifier.testTag("edit_folder_${folder.id}"),
          )
          DropdownMenuItem(
            text = { Text("Delete Collection") },
            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
            onClick = {
              showMenu = false
              onDelete()
            },
            modifier = Modifier.testTag("delete_folder_${folder.id}"),
          )
        }
      }
    }
  }
}

private fun formatMinutesLabel(minutes: Int): String {
  if (minutes < 60) return "$minutes min"
  val hours = minutes / 60
  val rem = minutes % 60
  return if (rem == 0) "${hours}h" else "${hours}h ${rem}m"
}
