package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FolderEntity
import com.example.data.local.GalleryViewMode
import com.example.data.local.PracticeStatus
import com.example.data.local.ReferenceCategory
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.SortOption
import com.example.ui.components.FolderAccentDot
import com.example.ui.components.ReferenceGridCard
import com.example.ui.components.ReferenceListRow
import com.example.ui.state.FilterState

@Composable
fun GalleryPane(
  references: List<ReferenceItemEntity>,
  folders: List<FolderEntity>,
  selectedReferenceId: Long?,
  filterState: FilterState,
  sortOption: SortOption,
  viewMode: GalleryViewMode,
  favoritesTabMode: Boolean = false,
  onSearchChange: (String) -> Unit,
  onCategorySelected: (ReferenceCategory?) -> Unit,
  onStatusSelected: (PracticeStatus?) -> Unit,
  onToggleFavoritesFilter: () -> Unit,
  onClearFilters: () -> Unit,
  onSortSelected: (SortOption) -> Unit,
  onToggleViewMode: () -> Unit,
  onSelectReference: (ReferenceItemEntity) -> Unit,
  onToggleFavorite: (ReferenceItemEntity) -> Unit,
  onImportClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val folderMap = remember(folders) { folders.associateBy { it.id } }
  val activeFolder =
    remember(filterState.folderFilterId, folderMap) { filterState.folderFilterId?.let { folderMap[it] } }
  var showSortMenu by remember { mutableStateOf(false) }

  val hasActiveSubFilters =
    if (favoritesTabMode) {
      filterState.searchQuery.isNotBlank() ||
        filterState.categoryFilter != null ||
        filterState.statusFilter != null
    } else {
      filterState.hasActiveFilters
    }

  Column(modifier = modifier.fillMaxSize()) {
    // Search & View/Sort Controls
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (activeFolder != null || favoritesTabMode) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (activeFolder != null) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                FolderAccentDot(accentName = activeFolder.accentName)
                Text(
                  text = activeFolder.name,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          if (favoritesTabMode) {
            Text(
              text = "Starred Studies",
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          Spacer(modifier = Modifier.weight(1f))
          if (hasActiveSubFilters) {
            OutlinedButton(
              onClick = onClearFilters,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier = Modifier.testTag("gallery_reset_filters_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.FilterListOff,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Reset")
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = filterState.searchQuery,
          onValueChange = onSearchChange,
          placeholder = {
            Text(
              text = "Search studies, notes, tags...",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = "Search references",
            )
          },
          trailingIcon = {
            if (filterState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchChange("") }) {
                Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surface,
              unfocusedContainerColor = MaterialTheme.colorScheme.surface,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
          modifier = Modifier.weight(1f).testTag("gallery_search_input"),
        )

        Box {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("sort_button"),
            onClick = { showSortMenu = true },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Sort,
                contentDescription = "Sort references",
                modifier = Modifier.size(20.dp),
              )
            }
          }

          DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
            SortOption.entries.forEach { option ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = option.label,
                    color =
                      if (sortOption == option) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurface,
                  )
                },
                onClick = {
                  onSortSelected(option)
                  showSortMenu = false
                },
                modifier = Modifier.testTag("sort_option_${option.name}"),
              )
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("view_mode_toggle"),
          onClick = onToggleViewMode,
        ) {
          Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
            Icon(
              imageVector =
                if (viewMode == GalleryViewMode.GRID) Icons.AutoMirrored.Outlined.ViewList
                else Icons.Outlined.GridView,
              contentDescription =
                if (viewMode == GalleryViewMode.GRID) "Switch to list view"
                else "Switch to grid view",
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // Filter Chips: Categories + Status + Favorites
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!favoritesTabMode) {
          FilterChip(
            selected = filterState.favoritesOnly,
            onClick = onToggleFavoritesFilter,
            label = { Text("Favorites") },
            leadingIcon = {
              Icon(
                imageVector =
                  if (filterState.favoritesOnly) Icons.Filled.Favorite
                  else Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("filter_favorites_chip"),
          )
        }

        PracticeStatus.entries.forEach { status ->
          val selected = filterState.statusFilter == status
          FilterChip(
            selected = selected,
            onClick = { onStatusSelected(status) },
            label = { Text(status.label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
              ),
            modifier = Modifier.testTag("filter_status_${status.name}"),
          )
        }

        ReferenceCategory.entries.forEach { category ->
          val selected = filterState.categoryFilter == category
          FilterChip(
            selected = selected,
            onClick = { onCategorySelected(category) },
            label = { Text(category.label) },
            modifier = Modifier.testTag("filter_category_${category.name}"),
          )
        }
      }
    }

    // Count & Sort Label Strip
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "${references.size} ${if (references.size == 1) "reference" else "references"}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = sortOption.label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Gallery Content (Grid or List) or Empty State
    if (references.isEmpty()) {
      GalleryEmptyState(
        hasFilters = hasActiveSubFilters,
        favoritesMode = favoritesTabMode,
        onClearFilters = onClearFilters,
        onImportClick = onImportClick,
        modifier = Modifier.weight(1f).fillMaxWidth(),
      )
    } else {
      AnimatedContent(
        targetState = viewMode,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "gallery_view_mode_transition",
        modifier = Modifier.weight(1f).fillMaxWidth(),
      ) { mode ->
        when (mode) {
          GalleryViewMode.GRID -> {
            LazyVerticalGrid(
              columns = GridCells.Adaptive(minSize = 164.dp),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.fillMaxSize().testTag("gallery_grid"),
            ) {
              items(items = references, key = { it.id }) { item ->
                ReferenceGridCard(
                  item = item,
                  folder = item.folderId?.let { folderMap[it] },
                  isSelected = item.id == selectedReferenceId,
                  onClick = { onSelectReference(item) },
                  onToggleFavorite = { onToggleFavorite(item) },
                  modifier = Modifier.animateItem(),
                )
              }
            }
          }
          GalleryViewMode.LIST -> {
            LazyColumn(
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxSize().testTag("gallery_list"),
            ) {
              items(items = references, key = { it.id }) { item ->
                ReferenceListRow(
                  item = item,
                  folder = item.folderId?.let { folderMap[it] },
                  isSelected = item.id == selectedReferenceId,
                  onClick = { onSelectReference(item) },
                  onToggleFavorite = { onToggleFavorite(item) },
                  modifier = Modifier.animateItem(),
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
private fun GalleryEmptyState(
  hasFilters: Boolean,
  favoritesMode: Boolean,
  onClearFilters: () -> Unit,
  onImportClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.padding(24.dp), contentAlignment = Alignment.Center) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Icon(
          imageVector = if (favoritesMode) Icons.Outlined.FavoriteBorder else Icons.Outlined.Palette,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(18.dp).size(36.dp),
        )
      }
      Text(
        text =
          when {
            hasFilters -> "No matching studies"
            favoritesMode -> "No starred references yet"
            else -> "Your reference studio is ready"
          },
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
      )
      Text(
        text =
          when {
            hasFilters ->
              "Try clearing a filter or searching with another keyword."
            favoritesMode ->
              "Tap the heart icon on any drawing reference to keep your go-to studies here."
            else ->
              "Import reference photos from your device or camera to organize, annotate, and practice offline."
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      if (hasFilters) {
        OutlinedButton(onClick = onClearFilters) {
          Icon(
            imageVector = Icons.Outlined.FilterListOff,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(if (favoritesMode) "Clear Filters" else "Show All References")
        }
      } else if (!favoritesMode) {
        Button(onClick = onImportClick) {
          Icon(
            imageVector = Icons.Outlined.AddPhotoAlternate,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text("Import Reference")
        }
      }
    }
  }
}
