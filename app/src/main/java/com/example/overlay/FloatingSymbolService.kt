package com.example.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.AppContainer
import com.example.model.DockEdgePreference
import com.example.model.OverlaySettings
import com.example.model.SymbolItem
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FloatingSymbolService : Service() {

  companion object {
    const val ACTION_START = "com.example.action.START_FLOATING"
    const val ACTION_STOP = "com.example.action.STOP_FLOATING"
    const val ACTION_EXPAND = "com.example.action.EXPAND_FLOATING"
    const val ACTION_COLLAPSE = "com.example.action.COLLAPSE_FLOATING"
    const val ACTION_DEMO_DOCK = "com.example.action.DEMO_AUTO_DOCK"
    private const val CHANNEL_ID = "floating_symbol_channel"
    private const val NOTIFICATION_ID = 1001

    fun start(context: Context) {
      val intent = Intent(context, FloatingSymbolService::class.java).apply { action = ACTION_START }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      val intent = Intent(context, FloatingSymbolService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }

    fun expand(context: Context) {
      val intent = Intent(context, FloatingSymbolService::class.java).apply { action = ACTION_EXPAND }
      context.startService(intent)
    }

    fun demoAutoDock(context: Context) {
      val intent = Intent(context, FloatingSymbolService::class.java).apply { action = ACTION_DEMO_DOCK }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }
  }

  private lateinit var windowManager: WindowManager
  private lateinit var windowLayoutParams: WindowManager.LayoutParams
  private var overlayRoot: OverlayTouchContainer? = null
  private var lifecycleOwner: OverlayLifecycleOwner? = null

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var autoDockJob: Job? = null
  private var copiedBadgeJob: Job? = null
  private var snapAnimator: ValueAnimator? = null

  private var overlayMode by mutableStateOf(OverlayMode.BUBBLE)
  private var isDockedRight by mutableStateOf(true)
  private var currentSettings by mutableStateOf(OverlaySettings())
  private var recentSymbols by mutableStateOf<List<String>>(emptyList())
  private var favoriteSymbols by mutableStateOf<List<String>>(emptyList())
  private var customSymbols by mutableStateOf<List<SymbolItem>>(emptyList())
  private var lastCopiedBadge by mutableStateOf<String?>(null)
  private var isSearchFocusable by mutableStateOf(false)

  private var lastBubbleY = 400
  private var hasInitializedPosition = false
  private var pendingDemoDock = false

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    createNotificationChannel()
    startForegroundWithType()

    if (!Settings.canDrawOverlays(this)) {
      AppContainer.setOverlayRunning(false)
      stopSelf()
      return
    }

    val repository = AppContainer.getRepository(this)
    serviceScope.launch {
      repository.overlaySettingsFlow.collect { updated ->
        val sizeChanged = currentSettings.handleSize != updated.handleSize
        val outsideTouchChanged = currentSettings.collapseOnOutsideTouch != updated.collapseOnOutsideTouch
        val autoDockChanged = currentSettings.autoDockEnabled != updated.autoDockEnabled
        val edgePrefChanged = currentSettings.dockEdgePreference != updated.dockEdgePreference
        val opacityChanged = currentSettings.edgeOpacity != updated.edgeOpacity
        currentSettings = updated
        if (!hasInitializedPosition) {
          hasInitializedPosition = true
          isDockedRight =
            when (updated.dockEdgePreference) {
              DockEdgePreference.LEFT -> false
              DockEdgePreference.RIGHT -> true
              DockEdgePreference.NEAREST -> updated.lastSavedEdgeIsRight
            }
          val (_, screenH) = getScreenSizePx()
          lastBubbleY = (screenH * updated.lastSavedYFraction).roundToInt()
          attachOverlayWindow()
          if (pendingDemoDock) {
            pendingDemoDock = false
            runRealAutoDockDemo()
          } else if (updated.autoDockEnabled) {
            scheduleAutoDock()
          }
        } else if (overlayRoot != null) {
          if (edgePrefChanged) {
            when (updated.dockEdgePreference) {
              DockEdgePreference.LEFT -> isDockedRight = false
              DockEdgePreference.RIGHT -> isDockedRight = true
              DockEdgePreference.NEAREST -> Unit
            }
          }
          if (autoDockChanged) {
            if (updated.autoDockEnabled && overlayMode == OverlayMode.BUBBLE) {
              scheduleAutoDock()
            } else if (!updated.autoDockEnabled && overlayMode == OverlayMode.DOCKED_TAB) {
              autoDockJob?.cancel()
              overlayMode = OverlayMode.BUBBLE
            }
          }
          if (sizeChanged || outsideTouchChanged || autoDockChanged || edgePrefChanged || opacityChanged) {
            applyWindowState(overlayMode)
          }
        }
      }
    }
    serviceScope.launch { repository.recentSymbolsFlow.collect { recentSymbols = it } }
    serviceScope.launch { repository.favoriteSymbolsFlow.collect { favoriteSymbols = it } }
    serviceScope.launch { repository.customSymbolsFlow.collect { customSymbols = it } }

    AppContainer.setOverlayRunning(true)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_EXPAND -> {
        if (overlayRoot != null) {
          switchToExpandedPanel()
        }
      }
      ACTION_COLLAPSE -> {
        if (overlayRoot != null) {
          collapseToEdge()
        }
      }
      ACTION_DEMO_DOCK -> {
        if (overlayRoot != null) {
          runRealAutoDockDemo()
        } else {
          pendingDemoDock = true
        }
      }
    }
    return START_STICKY
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    if (overlayRoot != null) {
      applyWindowState(overlayMode)
    }
  }

  override fun onDestroy() {
    autoDockJob?.cancel()
    copiedBadgeJob?.cancel()
    snapAnimator?.cancel()
    detachOverlayWindow()
    AppContainer.setOverlayRunning(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun startForegroundWithType() {
    val notification = buildNotification()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
          }
      val manager = getSystemService(NotificationManager::class.java)
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    val expandIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, FloatingSymbolService::class.java).apply { action = ACTION_EXPAND },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    val stopIntent =
      PendingIntent.getService(
        this,
        2,
        Intent(this, FloatingSymbolService::class.java).apply { action = ACTION_STOP },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notif_symbol)
      .setContentTitle(getString(R.string.notif_title))
      .setContentText(getString(R.string.notif_text))
      .setOngoing(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setContentIntent(openAppIntent)
      .addAction(0, getString(R.string.notif_action_expand), expandIntent)
      .addAction(0, getString(R.string.notif_action_stop), stopIntent)
      .build()
  }

  private fun attachOverlayWindow() {
    if (overlayRoot != null) return

    val owner = OverlayLifecycleOwner().apply { onCreate() }
    lifecycleOwner = owner

    val (screenW, screenH) = getScreenSizePx()
    val bubblePx = dpToPx(currentSettings.handleSize.bubbleDp)
    val startX = if (isDockedRight) screenW - bubblePx else 0
    val clampedY = lastBubbleY.coerceIn(dpToPx(36), (screenH - bubblePx - dpToPx(36)).coerceAtLeast(dpToPx(36)))
    lastBubbleY = clampedY

    val windowType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
      }

    windowLayoutParams =
      WindowManager.LayoutParams(
        bubblePx,
        bubblePx,
        windowType,
        baseFlags(focusable = false, watchOutside = false),
        PixelFormat.TRANSLUCENT,
      )
        .apply {
          gravity = Gravity.TOP or Gravity.START
          x = startX
          y = clampedY
        }

    val container =
      OverlayTouchContainer(this).apply {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
      }
    container.setViewTreeLifecycleOwner(owner)
    container.setViewTreeSavedStateRegistryOwner(owner)
    container.setViewTreeViewModelStoreOwner(owner)

    val composeView =
      ComposeView(this).apply {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
          FloatingOverlayRoot(
            mode = overlayMode,
            isDockedRight = isDockedRight,
            settings = currentSettings,
            recentSymbols = recentSymbols,
            favoriteSymbols = favoriteSymbols,
            customSymbols = customSymbols,
            lastCopiedBadge = lastCopiedBadge,
            isSearchFocusable = isSearchFocusable,
            onToggleSearchFocusable = { focusable ->
              isSearchFocusable = focusable
              applyWindowState(OverlayMode.EXPANDED_PANEL)
            },
            onSymbolTap = { item, _ -> handleSymbolCopied(item.char) },
            onCopyComposerText = { text -> handleSymbolCopied(text) },
            onCollapseToEdge = { collapseToEdge() },
            onStopService = { stopSelf() },
          )
        }
      }

    container.addView(
      composeView,
      FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT,
      ),
    )

    overlayRoot = container
    windowManager.addView(container, windowLayoutParams)
    owner.onResume()
  }

  private fun detachOverlayWindow() {
    val root = overlayRoot ?: return
    overlayRoot = null
    try {
      windowManager.removeView(root)
    } catch (_: Exception) {
      // Ignore if already removed
    }
    lifecycleOwner?.onDestroy()
    lifecycleOwner = null
  }

  private fun handleSymbolCopied(text: String) {
    AppContainer.copyToClipboard(this, text, currentSettings.hapticFeedbackEnabled)
    serviceScope.launch { AppContainer.getRepository(this@FloatingSymbolService).recordRecentSymbol(text) }

    lastCopiedBadge = text
    copiedBadgeJob?.cancel()
    copiedBadgeJob =
      serviceScope.launch {
        delay(1300L)
        lastCopiedBadge = null
      }

    if (currentSettings.autoCollapseAfterCopy) {
      autoDockJob?.cancel()
      autoDockJob =
        serviceScope.launch {
          delay(340L)
          collapseToEdge()
        }
    }
  }

  private fun switchToExpandedPanel() {
    autoDockJob?.cancel()
    snapAnimator?.cancel()
    isSearchFocusable = false
    overlayMode = OverlayMode.EXPANDED_PANEL
    applyWindowState(OverlayMode.EXPANDED_PANEL)
  }

  private fun collapseToEdge() {
    autoDockJob?.cancel()
    snapAnimator?.cancel()
    isSearchFocusable = false
    val targetMode =
      if (currentSettings.autoDockEnabled) OverlayMode.DOCKED_TAB else OverlayMode.BUBBLE
    overlayMode = targetMode
    applyWindowState(targetMode)
  }

  private fun scheduleAutoDock() {
    autoDockJob?.cancel()
    if (!currentSettings.autoDockEnabled) return
    autoDockJob =
      serviceScope.launch {
        delay(currentSettings.autoDockDelayMs)
        if (overlayMode == OverlayMode.BUBBLE) {
          overlayMode = OverlayMode.DOCKED_TAB
          applyWindowState(OverlayMode.DOCKED_TAB)
        }
      }
  }

  private fun runRealAutoDockDemo() {
    val root = overlayRoot ?: return
    autoDockJob?.cancel()
    snapAnimator?.cancel()
    isSearchFocusable = false
    overlayMode = OverlayMode.BUBBLE

    val (screenW, screenH) = getScreenSizePx()
    val bubblePx = dpToPx(currentSettings.handleSize.bubbleDp)
    val startX =
      if (isDockedRight) {
        (screenW - bubblePx - dpToPx(84)).coerceAtLeast(dpToPx(24))
      } else {
        dpToPx(84).coerceAtMost((screenW - bubblePx - dpToPx(24)).coerceAtLeast(0))
      }
    val edgeX = if (isDockedRight) screenW - bubblePx else 0
    lastBubbleY = lastBubbleY.coerceIn(dpToPx(48), (screenH - bubblePx - dpToPx(48)).coerceAtLeast(dpToPx(48)))

    windowLayoutParams.width = bubblePx
    windowLayoutParams.height = bubblePx
    windowLayoutParams.alpha = 1.0f
    windowLayoutParams.flags = baseFlags(focusable = false, watchOutside = false)
    windowLayoutParams.x = startX
    windowLayoutParams.y = lastBubbleY
    try {
      windowManager.updateViewLayout(root, windowLayoutParams)
    } catch (_: Exception) {
    }

    autoDockJob =
      serviceScope.launch {
        delay(350L)
        snapAnimator?.cancel()
        snapAnimator =
          ValueAnimator.ofInt(startX, edgeX).apply {
            duration = 280L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
              windowLayoutParams.x = anim.animatedValue as Int
              windowLayoutParams.y = lastBubbleY
              try {
                windowManager.updateViewLayout(root, windowLayoutParams)
              } catch (_: Exception) {
              }
            }
            start()
          }
        delay(950L)
        if (overlayMode == OverlayMode.BUBBLE) {
          overlayMode = OverlayMode.DOCKED_TAB
          applyWindowState(OverlayMode.DOCKED_TAB)
        }
      }
  }

  private fun applyWindowState(mode: OverlayMode) {
    val root = overlayRoot ?: return
    val (screenW, screenH) = getScreenSizePx()
    when (mode) {
      OverlayMode.BUBBLE -> {
        val sizePx = dpToPx(currentSettings.handleSize.bubbleDp)
        windowLayoutParams.width = sizePx
        windowLayoutParams.height = sizePx
        windowLayoutParams.alpha = 1.0f
        windowLayoutParams.flags = baseFlags(focusable = false, watchOutside = false)
        windowLayoutParams.x = if (isDockedRight) screenW - sizePx else 0
        windowLayoutParams.y = lastBubbleY.coerceIn(dpToPx(32), (screenH - sizePx - dpToPx(32)).coerceAtLeast(dpToPx(32)))
      }
      OverlayMode.DOCKED_TAB -> {
        val tabW = dpToPx(currentSettings.handleSize.tabWidthDp)
        val tabH = dpToPx(currentSettings.handleSize.tabHeightDp)
        windowLayoutParams.width = tabW
        windowLayoutParams.height = tabH
        windowLayoutParams.alpha = currentSettings.edgeOpacity.coerceIn(0.15f, 1.0f)
        windowLayoutParams.flags = baseFlags(focusable = false, watchOutside = false)
        windowLayoutParams.x = if (isDockedRight) screenW - tabW else 0
        windowLayoutParams.y = lastBubbleY.coerceIn(dpToPx(32), (screenH - tabH - dpToPx(32)).coerceAtLeast(dpToPx(32)))
      }
      OverlayMode.EXPANDED_PANEL -> {
        val panelW = dpToPx(316).coerceAtMost((screenW - dpToPx(24)).coerceAtLeast(dpToPx(220)))
        val panelH = dpToPx(340).coerceAtMost((screenH - dpToPx(96)).coerceAtLeast(dpToPx(240)))
        val margin = dpToPx(12)
        windowLayoutParams.width = panelW
        windowLayoutParams.height = panelH
        windowLayoutParams.alpha = 1.0f
        windowLayoutParams.flags =
          baseFlags(
            focusable = isSearchFocusable,
            watchOutside = currentSettings.collapseOnOutsideTouch,
          )
        windowLayoutParams.x =
          if (isDockedRight) (screenW - panelW - margin).coerceAtLeast(margin) else margin
        windowLayoutParams.y =
          lastBubbleY.coerceIn(dpToPx(44), (screenH - panelH - dpToPx(48)).coerceAtLeast(dpToPx(44)))
      }
    }
    try {
      windowManager.updateViewLayout(root, windowLayoutParams)
    } catch (_: Exception) {
      // Ignore if view was detached
    }
  }

  private fun snapBubbleToEdgeAndPersist() {
    val root = overlayRoot ?: return
    val (screenW, screenH) = getScreenSizePx()
    val bubblePx = dpToPx(currentSettings.handleSize.bubbleDp)

    val centerX = windowLayoutParams.x + bubblePx / 2
    val targetRight =
      when (currentSettings.dockEdgePreference) {
        DockEdgePreference.LEFT -> false
        DockEdgePreference.RIGHT -> true
        DockEdgePreference.NEAREST -> centerX >= screenW / 2
      }
    isDockedRight = targetRight
    val targetX = if (targetRight) screenW - bubblePx else 0
    val startX = windowLayoutParams.x
    lastBubbleY = windowLayoutParams.y.coerceIn(dpToPx(32), (screenH - bubblePx - dpToPx(32)).coerceAtLeast(dpToPx(32)))

    val yFraction = (lastBubbleY.toFloat() / screenH.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 0.85f)
    serviceScope.launch {
      AppContainer.getRepository(this@FloatingSymbolService).updateOverlaySettings {
        it.copy(lastSavedEdgeIsRight = targetRight, lastSavedYFraction = yFraction)
      }
    }

    snapAnimator?.cancel()
    snapAnimator =
      ValueAnimator.ofInt(startX, targetX).apply {
        duration = 190L
        interpolator = DecelerateInterpolator()
        addUpdateListener { anim ->
          windowLayoutParams.x = anim.animatedValue as Int
          windowLayoutParams.y = lastBubbleY
          try {
            windowManager.updateViewLayout(root, windowLayoutParams)
          } catch (_: Exception) {
          }
        }
        start()
      }

    scheduleAutoDock()
  }

  private fun baseFlags(focusable: Boolean, watchOutside: Boolean): Int {
    var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    if (!focusable) {
      flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    }
    if (watchOutside) {
      flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
    }
    return flags
  }

  private fun getScreenSizePx(): Pair<Int, Int> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.currentWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      val metrics = DisplayMetrics()
      @Suppress("DEPRECATION") windowManager.defaultDisplay.getMetrics(metrics)
      metrics.widthPixels to metrics.heightPixels
    }
  }

  private fun dpToPx(dp: Int): Int {
    return (dp * resources.displayMetrics.density).roundToInt()
  }

  private inner class OverlayTouchContainer(context: Context) : FrameLayout(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downRawX = 0f
    private var downRawY = 0f
    private var initialWindowX = 0
    private var initialWindowY = 0
    private var isDragging = false
    private var canDragHeader = false

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
      if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE && overlayMode == OverlayMode.EXPANDED_PANEL) {
        if (currentSettings.collapseOnOutsideTouch) {
          collapseToEdge()
        }
        return true
      }

      if (overlayMode == OverlayMode.BUBBLE || overlayMode == OverlayMode.DOCKED_TAB) {
        when (ev.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            autoDockJob?.cancel()
            snapAnimator?.cancel()
            downRawX = ev.rawX
            downRawY = ev.rawY
            initialWindowX = windowLayoutParams.x
            initialWindowY = windowLayoutParams.y
            isDragging = false
            return true
          }
          MotionEvent.ACTION_MOVE -> {
            val dx = ev.rawX - downRawX
            val dy = ev.rawY - downRawY
            if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
              isDragging = true
              if (overlayMode == OverlayMode.DOCKED_TAB) {
                overlayMode = OverlayMode.BUBBLE
                val bubblePx = dpToPx(currentSettings.handleSize.bubbleDp)
                val (screenW, _) = getScreenSizePx()
                if (isDockedRight) {
                  initialWindowX = screenW - bubblePx
                }
                windowLayoutParams.width = bubblePx
                windowLayoutParams.height = bubblePx
                windowLayoutParams.alpha = 1.0f
              }
            }
            if (isDragging) {
              val (screenW, screenH) = getScreenSizePx()
              val maxX = (screenW - windowLayoutParams.width).coerceAtLeast(0)
              val maxY = (screenH - windowLayoutParams.height).coerceAtLeast(0)
              windowLayoutParams.x = (initialWindowX + dx.roundToInt()).coerceIn(0, maxX)
              windowLayoutParams.y = (initialWindowY + dy.roundToInt()).coerceIn(dpToPx(24), maxY)
              lastBubbleY = windowLayoutParams.y
              try {
                windowManager.updateViewLayout(this, windowLayoutParams)
              } catch (_: Exception) {
              }
            }
            return true
          }
          MotionEvent.ACTION_UP,
          MotionEvent.ACTION_CANCEL -> {
            if (isDragging) {
              snapBubbleToEdgeAndPersist()
            } else {
              switchToExpandedPanel()
            }
            isDragging = false
            return true
          }
        }
      } else if (overlayMode == OverlayMode.EXPANDED_PANEL) {
        // Allow dragging expanded panel from its top header bar (top 44dp)
        val headerHeightPx = dpToPx(44)
        when (ev.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            canDragHeader = ev.y <= headerHeightPx && ev.x <= width - dpToPx(156)
            if (canDragHeader) {
              downRawX = ev.rawX
              downRawY = ev.rawY
              initialWindowX = windowLayoutParams.x
              initialWindowY = windowLayoutParams.y
              isDragging = false
            }
          }
          MotionEvent.ACTION_MOVE -> {
            if (canDragHeader) {
              val dx = ev.rawX - downRawX
              val dy = ev.rawY - downRawY
              if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                isDragging = true
              }
              if (isDragging) {
                val (screenW, screenH) = getScreenSizePx()
                val maxX = (screenW - windowLayoutParams.width).coerceAtLeast(0)
                val maxY = (screenH - windowLayoutParams.height).coerceAtLeast(0)
                windowLayoutParams.x = (initialWindowX + dx.roundToInt()).coerceIn(0, maxX)
                windowLayoutParams.y = (initialWindowY + dy.roundToInt()).coerceIn(dpToPx(24), maxY)
                lastBubbleY = windowLayoutParams.y
                isDockedRight = windowLayoutParams.x + windowLayoutParams.width / 2 >= screenW / 2
                try {
                  windowManager.updateViewLayout(this, windowLayoutParams)
                } catch (_: Exception) {
                }
                return true
              }
            }
          }
          MotionEvent.ACTION_UP,
          MotionEvent.ACTION_CANCEL -> {
            canDragHeader = false
            if (isDragging) {
              isDragging = false
              return true
            }
          }
        }
      }

      return super.dispatchTouchEvent(ev)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
      return if (overlayMode == OverlayMode.BUBBLE || overlayMode == OverlayMode.DOCKED_TAB) {
        true
      } else {
        super.onTouchEvent(event)
      }
    }
  }
}
