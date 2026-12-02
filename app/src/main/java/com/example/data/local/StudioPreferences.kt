package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "drawmate_studio_prefs")

data class StudioPrefsState(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val viewMode: GalleryViewMode = GalleryViewMode.GRID,
  val sortOption: SortOption = SortOption.NEWEST,
  val leftPanelRatio: Float = 0.22f,
  val rightPanelRatio: Float = 0.34f,
)

class StudioPreferences(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val VIEW_MODE = stringPreferencesKey("view_mode")
    val SORT_OPTION = stringPreferencesKey("sort_option")
    val LEFT_PANEL_RATIO = floatPreferencesKey("left_panel_ratio")
    val RIGHT_PANEL_RATIO = floatPreferencesKey("right_panel_ratio")
    val SEEDED_STARTER_PACK = booleanPreferencesKey("seeded_starter_pack")
  }

  val prefsFlow: Flow<StudioPrefsState> =
    context.studioDataStore.data.map { prefs ->
      StudioPrefsState(
        themeMode =
          runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "") }
            .getOrDefault(ThemeMode.SYSTEM),
        viewMode =
          runCatching { GalleryViewMode.valueOf(prefs[Keys.VIEW_MODE] ?: "") }
            .getOrDefault(GalleryViewMode.GRID),
        sortOption =
          runCatching { SortOption.valueOf(prefs[Keys.SORT_OPTION] ?: "") }
            .getOrDefault(SortOption.NEWEST),
        leftPanelRatio = (prefs[Keys.LEFT_PANEL_RATIO] ?: 0.22f).coerceIn(0.16f, 0.32f),
        rightPanelRatio = (prefs[Keys.RIGHT_PANEL_RATIO] ?: 0.34f).coerceIn(0.25f, 0.48f),
      )
    }

  suspend fun isStarterPackSeeded(): Boolean =
    context.studioDataStore.data.first()[Keys.SEEDED_STARTER_PACK] == true

  suspend fun markStarterPackSeeded() {
    context.studioDataStore.edit { it[Keys.SEEDED_STARTER_PACK] = true }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setViewMode(mode: GalleryViewMode) {
    context.studioDataStore.edit { it[Keys.VIEW_MODE] = mode.name }
  }

  suspend fun setSortOption(option: SortOption) {
    context.studioDataStore.edit { it[Keys.SORT_OPTION] = option.name }
  }

  suspend fun setPanelRatios(leftRatio: Float, rightRatio: Float) {
    context.studioDataStore.edit {
      it[Keys.LEFT_PANEL_RATIO] = leftRatio.coerceIn(0.16f, 0.32f)
      it[Keys.RIGHT_PANEL_RATIO] = rightRatio.coerceIn(0.25f, 0.48f)
    }
  }
}
