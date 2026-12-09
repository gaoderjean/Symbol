package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DockEdgePreference
import com.example.model.HandleSizeOption
import com.example.model.OverlaySettings
import com.example.model.SymbolCategory
import com.example.model.SymbolItem
import com.example.model.TapBehaviorOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "minimal_symbols_prefs")

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val RECENT_SYMBOLS = stringPreferencesKey("recent_symbols")
    val FAVORITE_SYMBOLS = stringPreferencesKey("favorite_symbols")
    val CUSTOM_SYMBOLS = stringPreferencesKey("custom_symbols")
    val AUTO_DOCK = booleanPreferencesKey("auto_dock")
    val AUTO_DOCK_DELAY_MS = longPreferencesKey("auto_dock_delay_ms")
    val EDGE_OPACITY = floatPreferencesKey("edge_opacity")
    val HANDLE_SIZE = stringPreferencesKey("handle_size")
    val AUTO_COLLAPSE_AFTER_COPY = booleanPreferencesKey("auto_collapse_after_copy")
    val COLLAPSE_ON_OUTSIDE_TOUCH = booleanPreferencesKey("collapse_on_outside_touch")
    val DOCK_EDGE_PREFERENCE = stringPreferencesKey("dock_edge_preference")
    val TAP_BEHAVIOR = stringPreferencesKey("tap_behavior")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    val LAST_EDGE_IS_RIGHT = booleanPreferencesKey("last_edge_is_right")
    val LAST_Y_FRACTION = floatPreferencesKey("last_y_fraction")
    val PALETTE_PRESET_ID = stringPreferencesKey("palette_preset_id")
    val BADGE_BG_COLOR = longPreferencesKey("badge_bg_color")
    val BADGE_LINE_COLOR = longPreferencesKey("badge_line_color")
    val SYNC_THEME_WITH_BADGE = booleanPreferencesKey("sync_theme_with_badge")
  }

  private val separator = "\u001F"
  private val fieldSeparator = "\u001E"

  val recentSymbolsFlow: Flow<List<String>> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.RECENT_SYMBOLS]
      if (raw.isNullOrEmpty()) emptyList() else raw.split(separator).filter { it.isNotEmpty() }
    }

  val favoriteSymbolsFlow: Flow<List<String>> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.FAVORITE_SYMBOLS]
      if (raw == null) {
        SymbolCatalog.defaultFavorites
      } else if (raw.isEmpty()) {
        emptyList()
      } else {
        raw.split(separator).filter { it.isNotEmpty() }
      }
    }

  val customSymbolsFlow: Flow<List<SymbolItem>> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.CUSTOM_SYMBOLS].orEmpty()
      if (raw.isEmpty()) {
        emptyList()
      } else {
        raw.split(separator).mapNotNull { entry ->
          val parts = entry.split(fieldSeparator)
          if (parts.isNotEmpty() && parts[0].isNotEmpty()) {
            val ch = parts[0]
            val name = parts.getOrNull(1)?.ifBlank { "自定义符号" } ?: "自定义符号"
            SymbolItem(
              char = ch,
              name = name,
              keywords = "$ch $name custom 自定义",
              category = SymbolCategory.CUSTOM,
              englishName = "Custom symbol",
              isCustom = true,
            )
          } else {
            null
          }
        }
      }
    }

  val overlaySettingsFlow: Flow<OverlaySettings> =
    context.dataStore.data.map { prefs ->
      OverlaySettings(
        autoDockEnabled = prefs[Keys.AUTO_DOCK] ?: true,
        autoDockDelayMs = prefs[Keys.AUTO_DOCK_DELAY_MS] ?: 2200L,
        edgeOpacity = (prefs[Keys.EDGE_OPACITY] ?: 0.55f).coerceIn(0.20f, 0.95f),
        handleSize =
          HandleSizeOption.entries.find { it.id == prefs[Keys.HANDLE_SIZE] }
            ?: HandleSizeOption.STANDARD,
        autoCollapseAfterCopy = prefs[Keys.AUTO_COLLAPSE_AFTER_COPY] ?: true,
        collapseOnOutsideTouch = prefs[Keys.COLLAPSE_ON_OUTSIDE_TOUCH] ?: true,
        dockEdgePreference =
          DockEdgePreference.entries.find { it.id == prefs[Keys.DOCK_EDGE_PREFERENCE] }
            ?: DockEdgePreference.NEAREST,
        tapBehavior =
          TapBehaviorOption.entries.find { it.id == prefs[Keys.TAP_BEHAVIOR] }
            ?: TapBehaviorOption.INSTANT_COPY,
        hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        lastSavedEdgeIsRight = prefs[Keys.LAST_EDGE_IS_RIGHT] ?: true,
        lastSavedYFraction = (prefs[Keys.LAST_Y_FRACTION] ?: 0.42f).coerceIn(0.08f, 0.85f),
        palettePresetId = prefs[Keys.PALETTE_PRESET_ID] ?: "amber_ink",
        badgeBgColorArgb = prefs[Keys.BADGE_BG_COLOR] ?: 0xFFF59E0BL,
        badgeLineColorArgb = prefs[Keys.BADGE_LINE_COLOR] ?: 0xFF18181BL,
        syncThemeWithBadge = prefs[Keys.SYNC_THEME_WITH_BADGE] ?: true,
      )
    }

  suspend fun recordRecentSymbol(symbolChar: String) {
    context.dataStore.edit { prefs ->
      val current =
        prefs[Keys.RECENT_SYMBOLS]
          ?.split(separator)
          ?.filter { it.isNotEmpty() }
          ?.toMutableList()
          ?: mutableListOf()
      current.remove(symbolChar)
      current.add(0, symbolChar)
      val trimmed = current.take(24)
      prefs[Keys.RECENT_SYMBOLS] = trimmed.joinToString(separator)
    }
  }

  suspend fun toggleFavorite(symbolChar: String) {
    context.dataStore.edit { prefs ->
      val current =
        (prefs[Keys.FAVORITE_SYMBOLS]?.split(separator)?.filter { it.isNotEmpty() }
            ?: SymbolCatalog.defaultFavorites)
          .toMutableList()
      if (current.contains(symbolChar)) {
        current.remove(symbolChar)
      } else {
        current.add(0, symbolChar)
      }
      prefs[Keys.FAVORITE_SYMBOLS] = current.joinToString(separator)
    }
  }

  suspend fun addCustomSymbol(symbolChar: String, label: String) {
    val cleanChar = symbolChar.trim()
    if (cleanChar.isEmpty()) return
    val cleanLabel = label.trim().ifEmpty { "自定义符号" }
    context.dataStore.edit { prefs ->
      val entries =
        prefs[Keys.CUSTOM_SYMBOLS]
          ?.split(separator)
          ?.filter { it.isNotEmpty() }
          ?.toMutableList()
          ?: mutableListOf()
      entries.removeAll { it.substringBefore(fieldSeparator) == cleanChar }
      entries.add(0, "$cleanChar$fieldSeparator$cleanLabel")
      prefs[Keys.CUSTOM_SYMBOLS] = entries.joinToString(separator)
    }
  }

  suspend fun removeCustomSymbol(symbolChar: String) {
    context.dataStore.edit { prefs ->
      val entries =
        prefs[Keys.CUSTOM_SYMBOLS]
          ?.split(separator)
          ?.filter { it.isNotEmpty() && it.substringBefore(fieldSeparator) != symbolChar }
          ?: emptyList()
      prefs[Keys.CUSTOM_SYMBOLS] = entries.joinToString(separator)
    }
  }

  suspend fun updateOverlaySettings(transform: (OverlaySettings) -> OverlaySettings) {
    context.dataStore.edit { prefs ->
      val current =
        OverlaySettings(
          autoDockEnabled = prefs[Keys.AUTO_DOCK] ?: true,
          autoDockDelayMs = prefs[Keys.AUTO_DOCK_DELAY_MS] ?: 2200L,
          edgeOpacity = (prefs[Keys.EDGE_OPACITY] ?: 0.55f).coerceIn(0.20f, 0.95f),
          handleSize =
            HandleSizeOption.entries.find { it.id == prefs[Keys.HANDLE_SIZE] }
              ?: HandleSizeOption.STANDARD,
          autoCollapseAfterCopy = prefs[Keys.AUTO_COLLAPSE_AFTER_COPY] ?: true,
          collapseOnOutsideTouch = prefs[Keys.COLLAPSE_ON_OUTSIDE_TOUCH] ?: true,
          dockEdgePreference =
            DockEdgePreference.entries.find { it.id == prefs[Keys.DOCK_EDGE_PREFERENCE] }
              ?: DockEdgePreference.NEAREST,
          tapBehavior =
            TapBehaviorOption.entries.find { it.id == prefs[Keys.TAP_BEHAVIOR] }
              ?: TapBehaviorOption.INSTANT_COPY,
          hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
          lastSavedEdgeIsRight = prefs[Keys.LAST_EDGE_IS_RIGHT] ?: true,
          lastSavedYFraction = (prefs[Keys.LAST_Y_FRACTION] ?: 0.42f).coerceIn(0.08f, 0.85f),
          palettePresetId = prefs[Keys.PALETTE_PRESET_ID] ?: "amber_ink",
          badgeBgColorArgb = prefs[Keys.BADGE_BG_COLOR] ?: 0xFFF59E0BL,
          badgeLineColorArgb = prefs[Keys.BADGE_LINE_COLOR] ?: 0xFF18181BL,
          syncThemeWithBadge = prefs[Keys.SYNC_THEME_WITH_BADGE] ?: true,
        )
      val updated = transform(current)
      prefs[Keys.AUTO_DOCK] = updated.autoDockEnabled
      prefs[Keys.AUTO_DOCK_DELAY_MS] = updated.autoDockDelayMs
      prefs[Keys.EDGE_OPACITY] = updated.edgeOpacity
      prefs[Keys.HANDLE_SIZE] = updated.handleSize.id
      prefs[Keys.AUTO_COLLAPSE_AFTER_COPY] = updated.autoCollapseAfterCopy
      prefs[Keys.COLLAPSE_ON_OUTSIDE_TOUCH] = updated.collapseOnOutsideTouch
      prefs[Keys.DOCK_EDGE_PREFERENCE] = updated.dockEdgePreference.id
      prefs[Keys.TAP_BEHAVIOR] = updated.tapBehavior.id
      prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedbackEnabled
      prefs[Keys.LAST_EDGE_IS_RIGHT] = updated.lastSavedEdgeIsRight
      prefs[Keys.LAST_Y_FRACTION] = updated.lastSavedYFraction
      prefs[Keys.PALETTE_PRESET_ID] = updated.palettePresetId
      prefs[Keys.BADGE_BG_COLOR] = updated.badgeBgColorArgb
      prefs[Keys.BADGE_LINE_COLOR] = updated.badgeLineColorArgb
      prefs[Keys.SYNC_THEME_WITH_BADGE] = updated.syncThemeWithBadge
    }
  }
}
