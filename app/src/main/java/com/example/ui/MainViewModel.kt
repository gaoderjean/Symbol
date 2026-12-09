package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppContainer
import com.example.data.SymbolCatalog
import com.example.model.OverlaySettings
import com.example.model.SymbolCategory
import com.example.model.SymbolItem
import com.example.model.TapBehaviorOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
  val selectedCategory: SymbolCategory = SymbolCategory.ALL,
  val searchQuery: String = "",
  val recentSymbols: List<String> = emptyList(),
  val favoriteSymbols: List<String> = SymbolCatalog.defaultFavorites,
  val customSymbols: List<SymbolItem> = emptyList(),
  val displayedSymbols: List<SymbolItem> = SymbolCatalog.builtInSymbols,
  val overlaySettings: OverlaySettings = OverlaySettings(),
  val isOverlayRunning: Boolean = false,
  val composerEnabled: Boolean = false,
  val composerText: String = "",
  val showEnglishNames: Boolean = false,
  val lastTappedSymbol: SymbolItem? = null,
  val copiedBadgeText: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = AppContainer.getRepository(application)

  private val selectedCategory = MutableStateFlow(SymbolCategory.ALL)
  private val searchQuery = MutableStateFlow("")
  private val composerEnabled = MutableStateFlow(false)
  private val composerText = MutableStateFlow("")
  private val showEnglishNames = MutableStateFlow(false)
  private val lastTappedSymbol = MutableStateFlow<SymbolItem?>(null)
  private val copiedBadgeText = MutableStateFlow<String?>(null)
  private var copiedJob: Job? = null

  private val catalogFlows =
    combine(
      selectedCategory,
      searchQuery,
      repository.recentSymbolsFlow,
      repository.favoriteSymbolsFlow,
      repository.customSymbolsFlow,
    ) { category, query, recent, favorites, custom ->
      CatalogSlice(category, query, recent, favorites, custom)
    }

  private val uiControlFlows =
    combine(
      repository.overlaySettingsFlow,
      AppContainer.isOverlayRunning,
      composerEnabled,
      composerText,
      showEnglishNames,
    ) { settings, running, composerOn, composerBuf, showEn ->
      UiControlSlice(settings, running, composerOn, composerBuf, showEn)
    }

  val uiState: StateFlow<MainUiState> =
    combine(catalogFlows, uiControlFlows, lastTappedSymbol, copiedBadgeText) {
        catalog,
        controls,
        lastSymbol,
        copied ->
        val allItems = catalog.custom + SymbolCatalog.builtInSymbols
        val byChar = allItems.associateBy { it.char }
        val filtered =
          if (catalog.query.isNotBlank()) {
            val q = catalog.query.trim().lowercase()
            allItems.filter {
              it.char.lowercase().contains(q) ||
                it.name.lowercase().contains(q) ||
                it.englishName.lowercase().contains(q) ||
                it.keywords.lowercase().contains(q)
            }
          } else {
            when (catalog.category) {
              SymbolCategory.ALL -> allItems
              SymbolCategory.RECENT ->
                catalog.recent.map { ch ->
                  byChar[ch]
                    ?: SymbolItem(
                      char = ch,
                      name = "常用符号",
                      keywords = ch,
                      category = SymbolCategory.RECENT,
                      englishName = "Recent symbol",
                    )
                }
              SymbolCategory.FAVORITES ->
                catalog.favorites.map { ch ->
                  byChar[ch]
                    ?: SymbolItem(
                      char = ch,
                      name = "收藏符号",
                      keywords = ch,
                      category = SymbolCategory.FAVORITES,
                      englishName = "Favorite symbol",
                    )
                }
              SymbolCategory.CUSTOM -> catalog.custom
              else -> allItems.filter { it.category == catalog.category }
            }
          }

        MainUiState(
          selectedCategory = catalog.category,
          searchQuery = catalog.query,
          recentSymbols = catalog.recent,
          favoriteSymbols = catalog.favorites,
          customSymbols = catalog.custom,
          displayedSymbols = filtered,
          overlaySettings = controls.settings,
          isOverlayRunning = controls.running,
          composerEnabled =
            controls.composerOn || controls.settings.tapBehavior == TapBehaviorOption.COMPOSER,
          composerText = controls.composerBuf,
          showEnglishNames = controls.showEnglishNames,
          lastTappedSymbol = lastSymbol,
          copiedBadgeText = copied,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MainUiState(),
      )

  fun selectCategory(category: SymbolCategory) {
    selectedCategory.value = category
  }

  fun updateSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun toggleShowEnglishNames() {
    showEnglishNames.value = !showEnglishNames.value
  }

  fun onSymbolTap(item: SymbolItem) {
    lastTappedSymbol.value = item
    val state = uiState.value
    if (state.composerEnabled) {
      composerText.value += item.char
    } else {
      copyText(item.char)
    }
  }

  fun copyText(text: String, feedbackLabel: String = text) {
    if (text.isEmpty()) return
    val vibrate = uiState.value.overlaySettings.hapticFeedbackEnabled
    AppContainer.copyToClipboard(getApplication(), text, vibrate)
    if (feedbackLabel == text) {
      viewModelScope.launch { repository.recordRecentSymbol(text) }
    }
    showCopiedFeedback(feedbackLabel)
  }

  fun toggleComposerMode() {
    composerEnabled.value = !composerEnabled.value
  }

  fun appendToComposer(text: String) {
    composerText.value += text
  }

  fun backspaceComposer() {
    val current = composerText.value
    if (current.isNotEmpty()) {
      composerText.value = current.dropLast(1)
    }
  }

  fun clearComposer() {
    composerText.value = ""
  }

  fun copyComposer() {
    val text = composerText.value
    if (text.isNotEmpty()) {
      copyText(text)
    }
  }

  fun toggleFavorite(symbolChar: String) {
    viewModelScope.launch { repository.toggleFavorite(symbolChar) }
  }

  fun addCustomSymbol(char: String, label: String) {
    viewModelScope.launch { repository.addCustomSymbol(char, label) }
  }

  fun removeCustomSymbol(char: String) {
    viewModelScope.launch { repository.removeCustomSymbol(char) }
  }

  fun updateOverlaySettings(transform: (OverlaySettings) -> OverlaySettings) {
    viewModelScope.launch { repository.updateOverlaySettings(transform) }
  }

  private fun showCopiedFeedback(text: String) {
    copiedBadgeText.value = text
    copiedJob?.cancel()
    copiedJob =
      viewModelScope.launch {
        delay(1800L)
        copiedBadgeText.value = null
      }
  }

  private data class CatalogSlice(
    val category: SymbolCategory,
    val query: String,
    val recent: List<String>,
    val favorites: List<String>,
    val custom: List<SymbolItem>,
  )

  private data class UiControlSlice(
    val settings: OverlaySettings,
    val running: Boolean,
    val composerOn: Boolean,
    val composerBuf: String,
    val showEnglishNames: Boolean,
  )
}
