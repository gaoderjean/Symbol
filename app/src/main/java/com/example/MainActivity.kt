package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.overlay.FloatingSymbolService
import com.example.ui.MainViewModel
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SymbolsScreen
import com.example.ui.theme.MinimalSymbolsTheme

private enum class AppTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  SYMBOLS("symbols", "符号库", Icons.Rounded.GridView, Icons.Outlined.GridView),
  SETTINGS("settings", "配置", Icons.Rounded.Tune, Icons.Outlined.Tune),
  GUIDE("guide", "关于", Icons.Rounded.Help, Icons.Outlined.HelpOutline),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MinimalSymbolsApp()
    }
  }
}

@Composable
private fun MinimalSymbolsApp(viewModel: MainViewModel = viewModel()) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf(AppTab.SYMBOLS) }
  var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
  var isImeEnabled by remember { mutableStateOf(isSymbolImeEnabled(context)) }
  var hasAskedNotificationPermission by remember { mutableStateOf(false) }
  var pendingDemoAfterPermission by remember { mutableStateOf(false) }

  // Re-check overlay & IME state whenever user returns from System Settings
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasOverlayPermission = Settings.canDrawOverlays(context)
        isImeEnabled = isSymbolImeEnabled(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val overlayPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      hasOverlayPermission = Settings.canDrawOverlays(context)
      if (hasOverlayPermission && !uiState.isOverlayRunning) {
        if (pendingDemoAfterPermission) {
          pendingDemoAfterPermission = false
          FloatingSymbolService.demoAutoDock(context)
        } else {
          FloatingSymbolService.start(context)
        }
      }
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
      // Start service regardless; notification is optional if user declines
      if (Settings.canDrawOverlays(context)) {
        if (pendingDemoAfterPermission) {
          pendingDemoAfterPermission = false
          FloatingSymbolService.demoAutoDock(context)
        } else {
          FloatingSymbolService.start(context)
        }
      }
    }

  val requestOverlayPermission = {
    val intent =
      Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
      )
    overlayPermissionLauncher.launch(intent)
  }

  val openImeSettings = {
    context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
  }

  val showImePicker = {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.showInputMethodPicker()
    Unit
  }

  val startOverlay = {
    pendingDemoAfterPermission = false
    if (!Settings.canDrawOverlays(context)) {
      requestOverlayPermission()
    } else if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !hasAskedNotificationPermission &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      hasAskedNotificationPermission = true
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      FloatingSymbolService.start(context)
    }
  }

  val startAndDemoOverlay = {
    if (!Settings.canDrawOverlays(context)) {
      pendingDemoAfterPermission = true
      requestOverlayPermission()
    } else if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !hasAskedNotificationPermission &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      hasAskedNotificationPermission = true
      pendingDemoAfterPermission = true
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      pendingDemoAfterPermission = false
      FloatingSymbolService.demoAutoDock(context)
    }
  }

  BackHandler(enabled = currentTab != AppTab.SYMBOLS) {
    currentTab = AppTab.SYMBOLS
  }

  MinimalSymbolsTheme(overlaySettings = uiState.overlaySettings) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavigationRail = maxWidth >= 640.dp

      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_${tab.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_${tab.route}"),
              )
            }
          }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          val constrainedModifier = Modifier.widthIn(max = 760.dp).fillMaxSize()
          when (currentTab) {
            AppTab.SYMBOLS -> {
              SymbolsScreen(
                uiState = uiState,
                hasOverlayPermission = hasOverlayPermission,
                onRequestOverlayPermission = requestOverlayPermission,
                onStartOverlay = startOverlay,
                onExpandOverlay = { FloatingSymbolService.expand(context) },
                onStopOverlay = { FloatingSymbolService.stop(context) },
                onSelectCategory = viewModel::selectCategory,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onToggleShowEnglishNames = viewModel::toggleShowEnglishNames,
                onSymbolTap = viewModel::onSymbolTap,
                onCopyText = viewModel::copyText,
                onToggleComposerMode = viewModel::toggleComposerMode,
                onBackspaceComposer = viewModel::backspaceComposer,
                onClearComposer = viewModel::clearComposer,
                onCopyComposer = viewModel::copyComposer,
                onAppendToComposer = viewModel::appendToComposer,
                onToggleFavorite = viewModel::toggleFavorite,
                onAddCustomSymbol = viewModel::addCustomSymbol,
                onRemoveCustomSymbol = viewModel::removeCustomSymbol,
                modifier = constrainedModifier,
              )
            }
            AppTab.SETTINGS -> {
              SettingsScreen(
                settings = uiState.overlaySettings,
                hasOverlayPermission = hasOverlayPermission,
                isOverlayRunning = uiState.isOverlayRunning,
                isImeEnabled = isImeEnabled,
                onUpdateSettings = viewModel::updateOverlaySettings,
                onStartAndDemoOverlay = startAndDemoOverlay,
                onDemoRealAutoDock = { FloatingSymbolService.demoAutoDock(context) },
                onOpenImeSettings = openImeSettings,
                onShowImePicker = showImePicker,
                modifier = constrainedModifier,
              )
            }
            AppTab.GUIDE -> {
              GuideScreen(
                hasOverlayPermission = hasOverlayPermission,
                isOverlayRunning = uiState.isOverlayRunning,
                isImeEnabled = isImeEnabled,
                onRequestOverlayPermission = requestOverlayPermission,
                onStartOverlay = startOverlay,
                onExpandOverlay = { FloatingSymbolService.expand(context) },
                onOpenImeSettings = openImeSettings,
                onShowImePicker = showImePicker,
                modifier = constrainedModifier,
              )
            }
          }
        }
      }
    }
  }
  }
}

private fun isSymbolImeEnabled(context: Context): Boolean {
  val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    ?: return false
  return imm.enabledInputMethodList.any { it.packageName == context.packageName }
}
