package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppContainer {
  @Volatile private var repository: PreferencesRepository? = null

  private val _isOverlayRunning = MutableStateFlow(false)
  val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

  fun getRepository(context: Context): PreferencesRepository {
    return repository
      ?: synchronized(this) {
        repository ?: PreferencesRepository(context.applicationContext).also { repository = it }
      }
  }

  fun setOverlayRunning(running: Boolean) {
    _isOverlayRunning.value = running
  }

  fun copyToClipboard(context: Context, text: String, vibrate: Boolean) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("symbol", text)
    clipboard.setPrimaryClip(clip)
    if (vibrate) {
      triggerLightHaptic(context)
    }
  }

  private fun triggerLightHaptic(context: Context) {
    try {
      val vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          manager?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
      if (vibrator?.hasVibrator() == true) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
        } else {
          @Suppress("DEPRECATION")
          vibrator.vibrate(18L)
        }
      }
    } catch (_: Exception) {
      // Ignore haptic failures on devices without vibrator
    }
  }
}
