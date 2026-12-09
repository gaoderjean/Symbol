package com.example.ime

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.AppContainer
import com.example.model.OverlaySettings
import com.example.model.SymbolItem
import com.example.overlay.OverlayLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight Android InputMethodService ("拾符符号键盘") that lets users switch with one tap
 * from Gboard, tap any symbol to commitText directly at the cursor, and switch right back.
 */
class SymbolInputMethodService : InputMethodService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var lifecycleOwner: OverlayLifecycleOwner? = null
  private var badgeJob: Job? = null

  private var currentSettings by mutableStateOf(OverlaySettings())
  private var recentSymbols by mutableStateOf<List<String>>(emptyList())
  private var favoriteSymbols by mutableStateOf<List<String>>(emptyList())
  private var customSymbols by mutableStateOf<List<SymbolItem>>(emptyList())
  private var lastInsertedBadge by mutableStateOf<String?>(null)

  override fun onCreate() {
    super.onCreate()
    val owner =
      OverlayLifecycleOwner().apply {
        onCreate()
        onResume()
      }
    lifecycleOwner = owner

    val repository = AppContainer.getRepository(this)
    serviceScope.launch { repository.overlaySettingsFlow.collect { currentSettings = it } }
    serviceScope.launch { repository.recentSymbolsFlow.collect { recentSymbols = it } }
    serviceScope.launch { repository.favoriteSymbolsFlow.collect { favoriteSymbols = it } }
    serviceScope.launch { repository.customSymbolsFlow.collect { customSymbols = it } }
  }

  override fun onEvaluateFullscreenMode(): Boolean = false

  override fun onCreateInputView(): View {
    val owner = lifecycleOwner
    if (owner != null) {
      window?.window?.decorView?.let { decor ->
        decor.setViewTreeLifecycleOwner(owner)
        decor.setViewTreeSavedStateRegistryOwner(owner)
        decor.setViewTreeViewModelStoreOwner(owner)
      }
    }

    return ComposeView(this).apply {
      if (owner != null) {
        setViewTreeLifecycleOwner(owner)
        setViewTreeSavedStateRegistryOwner(owner)
        setViewTreeViewModelStoreOwner(owner)
      }
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        SymbolImeKeyboard(
          settings = currentSettings,
          recentSymbols = recentSymbols,
          favoriteSymbols = favoriteSymbols,
          customSymbols = customSymbols,
          lastInsertedBadge = lastInsertedBadge,
          onCommitSymbol = { symbol -> commitSymbolDirectly(symbol) },
          onCommitSpace = { commitPlainText(" ") },
          onCommitEnter = { sendEnterKey() },
          onBackspace = { handleBackspace() },
          onSwitchBack = { switchToPreviousKeyboard() },
          onShowPicker = { showKeyboardPicker() },
          onHideKeyboard = { requestHideSelf(0) },
        )
      }
    }
  }

  override fun onDestroy() {
    badgeJob?.cancel()
    lifecycleOwner?.onDestroy()
    lifecycleOwner = null
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun commitSymbolDirectly(item: SymbolItem) {
    val ic = currentInputConnection ?: return
    ic.commitText(item.char, 1)
    performHapticIfEnabled()
    serviceScope.launch {
      AppContainer.getRepository(this@SymbolInputMethodService).recordRecentSymbol(item.char)
    }
    lastInsertedBadge = item.char
    badgeJob?.cancel()
    badgeJob =
      serviceScope.launch {
        delay(1200L)
        lastInsertedBadge = null
      }
  }

  private fun commitPlainText(text: String) {
    currentInputConnection?.commitText(text, 1)
    performHapticIfEnabled()
  }

  private fun sendEnterKey() {
    val ic = currentInputConnection ?: return
    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    performHapticIfEnabled()
  }

  private fun handleBackspace() {
    val ic = currentInputConnection ?: return
    val selected = ic.getSelectedText(0)
    if (!selected.isNullOrEmpty()) {
      ic.commitText("", 1)
    } else {
      ic.deleteSurroundingText(1, 0)
    }
    performHapticIfEnabled()
  }

  private fun switchToPreviousKeyboard() {
    val switched =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        try {
          switchToPreviousInputMethod()
        } catch (_: Exception) {
          false
        }
      } else {
        @Suppress("DEPRECATION")
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val token = window?.window?.attributes?.token
        if (imm != null && token != null) {
          imm.switchToLastInputMethod(token)
        } else {
          false
        }
      }
    if (!switched) {
      showKeyboardPicker()
    }
  }

  private fun showKeyboardPicker() {
    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.showInputMethodPicker()
  }

  private fun performHapticIfEnabled() {
    if (!currentSettings.hapticFeedbackEnabled) return
    try {
      val vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          manager?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator?.vibrate(VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE))
      } else {
        @Suppress("DEPRECATION") vibrator?.vibrate(14L)
      }
    } catch (_: Exception) {
      // Ignore if vibrator unavailable
    }
  }
}
