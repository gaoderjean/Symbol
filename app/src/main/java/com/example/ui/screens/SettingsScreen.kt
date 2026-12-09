package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DockEdgePreference
import com.example.model.HandleSizeOption
import com.example.model.OverlaySettings
import com.example.model.TapBehaviorOption
import com.example.ui.components.EdgeDockInteractiveCard
import com.example.ui.components.ImeSetupCard
import com.example.ui.components.ThemeCustomizerCard
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  settings: OverlaySettings,
  hasOverlayPermission: Boolean,
  isOverlayRunning: Boolean,
  isImeEnabled: Boolean,
  onUpdateSettings: ((OverlaySettings) -> OverlaySettings) -> Unit,
  onStartAndDemoOverlay: () -> Unit,
  onDemoRealAutoDock: () -> Unit,
  onOpenImeSettings: () -> Unit,
  onShowImePicker: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Spacer(modifier = Modifier.height(8.dp))

    Column {
      Text(
        text = "配置",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = "自由定制配色、线条与底色，并可随时演示贴边自动隐身",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Group 0: Interactive Edge Docking Sandbox & Real Overlay Test
    EdgeDockInteractiveCard(
      settings = settings,
      hasOverlayPermission = hasOverlayPermission,
      isOverlayRunning = isOverlayRunning,
      onStartAndDemoOverlay = onStartAndDemoOverlay,
      onDemoRealAutoDock = onDemoRealAutoDock,
    )

    // Group 0.5: Direct Input Keyboard (No Paste Required)
    SectionTitle("直接输入（免粘贴）")
    ImeSetupCard(
      isImeEnabled = isImeEnabled,
      onOpenImeSettings = onOpenImeSettings,
      onShowImePicker = onShowImePicker,
    )

    // Group 1: Color Scheme & Free Line/Background Customizer
    SectionTitle("外观与自由配色")
    ThemeCustomizerCard(
      settings = settings,
      onUpdateSettings = onUpdateSettings,
    )

    // Group 2: Edge Docking & Stealth Behavior
    SectionTitle("贴边自动收起")
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingSwitchRow(
          title = "闲置自动贴边隐藏",
          subtitle = "拖拽松手后自动贴靠屏幕边缘，并缩窄为半透明细条，不遮挡视野",
          checked = settings.autoDockEnabled,
          testTag = "switch_auto_dock",
          onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoDockEnabled = enabled) } },
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (settings.autoDockEnabled) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "自动收起延迟",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            val delays = listOf(1500L to "1.5 秒", 2200L to "2.2 秒", 4000L to "4.0 秒")
            SegmentedOptionRow(
              options = delays,
              selectedValue = settings.autoDockDelayMs,
              onSelect = { delayMs -> onUpdateSettings { it.copy(autoDockDelayMs = delayMs) } },
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "默认停靠边缘",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          SegmentedOptionRow(
            options = DockEdgePreference.entries.map { it to it.label },
            selectedValue = settings.dockEdgePreference,
            onSelect = { edge -> onUpdateSettings { it.copy(dockEdgePreference = edge) } },
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          val pct = (settings.edgeOpacity * 100).roundToInt()
          val levelHint =
            when {
              pct <= 30 -> "高透明"
              pct <= 65 -> "半透明"
              pct < 98 -> "微透明"
              else -> "实色不透明"
            }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "贴边不透明度",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "$pct%（$levelHint）",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Text(
            text = "左滑更透明（最低 15% 可透出底层文字），右滑至 100% 为实色",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Slider(
            value = settings.edgeOpacity.coerceIn(0.15f, 1.00f),
            onValueChange = { value -> onUpdateSettings { it.copy(edgeOpacity = value) } },
            valueRange = 0.15f..1.00f,
            modifier = Modifier.testTag("slider_edge_opacity"),
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "悬浮标尺寸",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          SegmentedOptionRow(
            options = HandleSizeOption.entries.map { it to it.label },
            selectedValue = settings.handleSize,
            onSelect = { size -> onUpdateSettings { it.copy(handleSize = size) } },
          )
        }
      }
    }

    // Group 3: Symbol Interaction & Input Behavior
    SectionTitle("快捷输入体验")
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "悬浮面板点击行为",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          SegmentedOptionRow(
            options = TapBehaviorOption.entries.map { it to it.label },
            selectedValue = settings.tapBehavior,
            onSelect = { behavior -> onUpdateSettings { it.copy(tapBehavior = behavior) } },
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingSwitchRow(
          title = "复制后自动收起面板",
          subtitle = "点选符号复制后立刻缩回边缘，直接切回输入法粘贴",
          checked = settings.autoCollapseAfterCopy,
          testTag = "switch_auto_collapse_copy",
          onCheckedChange = { enabled ->
            onUpdateSettings { it.copy(autoCollapseAfterCopy = enabled) }
          },
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingSwitchRow(
          title = "点击面板外部自动收起",
          subtitle = "点击输入框或 Gboard 键盘时自动隐藏符号面板",
          checked = settings.collapseOnOutsideTouch,
          testTag = "switch_outside_collapse",
          onCheckedChange = { enabled ->
            onUpdateSettings { it.copy(collapseOnOutsideTouch = enabled) }
          },
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingSwitchRow(
          title = "复制轻震动反馈",
          subtitle = "成功复制符号时提供轻微触感提示",
          checked = settings.hapticFeedbackEnabled,
          testTag = "switch_haptic_feedback",
          onCheckedChange = { enabled ->
            onUpdateSettings { it.copy(hapticFeedbackEnabled = enabled) }
          },
        )
      }
    }
  }
}

@Composable
private fun SectionTitle(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelMedium,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(start = 4.dp),
  )
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun <T> SegmentedOptionRow(
  options: List<Pair<T, String>>,
  selectedValue: T,
  onSelect: (T) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    options.forEach { (value, label) ->
      val selected = value == selectedValue
      Surface(
        shape = RoundedCornerShape(10.dp),
        color =
          if (selected) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border =
          BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline,
          ),
        modifier =
          Modifier.weight(1f)
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelect(value) },
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color =
              if (selected) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
