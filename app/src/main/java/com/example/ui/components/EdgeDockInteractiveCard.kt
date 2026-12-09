package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.DockEdgePreference
import com.example.model.OverlaySettings
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SandboxState {
  IDLE_BUBBLE,
  DRAGGING,
  DOCKED_TAB,
  MINI_PANEL,
}

@Composable
fun EdgeDockInteractiveCard(
  settings: OverlaySettings,
  hasOverlayPermission: Boolean,
  isOverlayRunning: Boolean,
  onStartAndDemoOverlay: () -> Unit,
  onDemoRealAutoDock: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  var sandboxState by remember {
    mutableStateOf(
      if (settings.autoDockEnabled) SandboxState.DOCKED_TAB else SandboxState.IDLE_BUBBLE
    )
  }
  var dockOnRight by remember(settings.dockEdgePreference) {
    mutableStateOf(settings.dockEdgePreference != DockEdgePreference.LEFT)
  }
  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  var statusHint by remember { mutableStateOf("拖动球体体验贴边，或点右下按钮在全屏实测") }
  var sandboxRunId by remember { mutableStateOf(0) }

  // Countdown from IDLE_BUBBLE -> DOCKED_TAB inside the interactive sandbox
  LaunchedEffect(sandboxRunId, settings.autoDockEnabled, settings.autoDockDelayMs) {
    if (sandboxState == SandboxState.IDLE_BUBBLE && settings.autoDockEnabled) {
      statusHint = "已停靠边缘，${String.format("%.1f", settings.autoDockDelayMs / 1000f)} 秒后自动隐身…"
      delay(settings.autoDockDelayMs)
      if (sandboxState == SandboxState.IDLE_BUBBLE) {
        sandboxState = SandboxState.DOCKED_TAB
        statusHint = "已缩为半透明贴边条，轻触边缘条可重新展开"
      }
    }
  }

  val bgColor = Color(settings.badgeBgColorArgb)
  val lineColor = Color(settings.badgeLineColorArgb)

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth().testTag("edge_dock_interactive_card"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "贴边隐藏互动演示与真实测试",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (settings.autoDockEnabled) "自动隐藏已开启" else "自动隐藏已关闭",
          style = MaterialTheme.typography.labelSmall,
          color =
            if (settings.autoDockEnabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Mini-Screen Sandbox
      BoxWithConstraints(
        modifier =
          Modifier.fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
      ) {
        val density = LocalDensity.current
        val boxW = with(density) { maxWidth.toPx() }
        val boxH = with(density) { maxHeight.toPx() }
        val bubbleDp = settings.handleSize.bubbleDp.dp
        val bubblePx = with(density) { bubbleDp.toPx() }
        val tabWidthDp by animateDpAsState(
          targetValue =
            if (sandboxState == SandboxState.DOCKED_TAB) settings.handleSize.tabWidthDp.dp
            else bubbleDp,
          animationSpec = spring(),
          label = "tabWidth",
        )
        val tabHeightDp by animateDpAsState(
          targetValue =
            if (sandboxState == SandboxState.DOCKED_TAB) settings.handleSize.tabHeightDp.dp
            else bubbleDp,
          animationSpec = spring(),
          label = "tabHeight",
        )
        val handleAlpha by animateFloatAsState(
          targetValue =
            if (sandboxState == SandboxState.DOCKED_TAB) settings.edgeOpacity.coerceIn(0.15f, 1.0f)
            else 1f,
          label = "tabAlpha",
        )

        val defaultRestingX = if (dockOnRight) (boxW - with(density) { tabWidthDp.toPx() }) else 0f
        val defaultRestingY = (boxH - with(density) { tabHeightDp.toPx() }) / 2f

        val targetX by animateFloatAsState(
          targetValue =
            if (sandboxState == SandboxState.DRAGGING) dragOffsetX else defaultRestingX,
          animationSpec = spring(),
          label = "xPos",
        )
        val targetY by animateFloatAsState(
          targetValue =
            if (sandboxState == SandboxState.DRAGGING) dragOffsetY else defaultRestingY,
          animationSpec = spring(),
          label = "yPos",
        )

        // Edge background markers so translucency is visually obvious behind the docked tab
        Text(
          text = "ABC\n123",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.align(Alignment.CenterStart).padding(start = 3.dp),
        )
        Text(
          text = "消息\n正文",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.align(Alignment.CenterEnd).padding(end = 3.dp),
        )

        // Subtle background instructional label
        Column(
          modifier = Modifier.align(Alignment.Center).padding(horizontal = 36.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = statusHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "尺寸 ${settings.handleSize.label} · 不透明度 ${(settings.edgeOpacity * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          )
        }

        // Mini expanded quick-copy panel inside sandbox
        androidx.compose.animation.AnimatedVisibility(
          visible = sandboxState == SandboxState.MINI_PANEL,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier =
            Modifier.align(if (dockOnRight) Alignment.CenterEnd else Alignment.CenterStart)
              .padding(horizontal = 12.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            shadowElevation = 4.dp,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              listOf("★", "α", "→", "∞").forEach { sym ->
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                  modifier =
                    Modifier.size(32.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .clickable {
                        statusHint = "演示复制「$sym」后自动缩回边缘"
                        sandboxState =
                          if (settings.autoDockEnabled) SandboxState.DOCKED_TAB
                          else SandboxState.IDLE_BUBBLE
                      },
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(sym, style = MaterialTheme.typography.titleMedium)
                  }
                }
              }
              Text(
                text = "收起",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                  Modifier.clickable {
                    sandboxState =
                      if (settings.autoDockEnabled) SandboxState.DOCKED_TAB
                      else SandboxState.IDLE_BUBBLE
                  },
              )
            }
          }
        }

        // Draggable Floating Ball / Docked Tab inside Sandbox
        if (sandboxState != SandboxState.MINI_PANEL) {
          val tabShape =
            when {
              sandboxState != SandboxState.DOCKED_TAB -> CircleShape
              dockOnRight ->
                RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
              else -> RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
            }

          Box(
            modifier =
              Modifier.offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                .width(tabWidthDp)
                .height(tabHeightDp)
                .graphicsLayer {
                  alpha = handleAlpha
                  compositingStrategy = CompositingStrategy.Offscreen
                }
                .clip(tabShape)
                .background(bgColor)
                .border(1.dp, lineColor.copy(alpha = 0.35f), tabShape)
                .clickable {
                  sandboxState = SandboxState.MINI_PANEL
                  statusHint = "已展开！点击任意演示符号可测试复制后收起"
                }
                .pointerInput(settings.dockEdgePreference, boxW, boxH) {
                  detectDragGestures(
                    onDragStart = {
                      dragOffsetX = defaultRestingX.coerceIn(0f, (boxW - bubblePx).coerceAtLeast(0f))
                      dragOffsetY = defaultRestingY.coerceIn(0f, (boxH - bubblePx).coerceAtLeast(0f))
                      sandboxState = SandboxState.DRAGGING
                      statusHint = "松手后将按设置自动贴边"
                    },
                    onDrag = { change, dragAmount ->
                      change.consume()
                      dragOffsetX =
                        (dragOffsetX + dragAmount.x).coerceIn(0f, (boxW - bubblePx).coerceAtLeast(0f))
                      dragOffsetY =
                        (dragOffsetY + dragAmount.y).coerceIn(0f, (boxH - bubblePx).coerceAtLeast(0f))
                    },
                    onDragEnd = {
                      val centerX = dragOffsetX + bubblePx / 2f
                      dockOnRight =
                        when (settings.dockEdgePreference) {
                          DockEdgePreference.LEFT -> false
                          DockEdgePreference.RIGHT -> true
                          DockEdgePreference.NEAREST -> centerX >= boxW / 2f
                        }
                      sandboxState = SandboxState.IDLE_BUBBLE
                      sandboxRunId++
                      if (!settings.autoDockEnabled) {
                        statusHint = "已吸边（当前关闭了自动缩窄隐藏）"
                      }
                    },
                  )
                },
            contentAlignment = Alignment.Center,
          ) {
            if (sandboxState == SandboxState.DOCKED_TAB) {
              Box(
                modifier =
                  Modifier.width(3.dp)
                    .height((settings.handleSize.tabHeightDp * 0.44f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(lineColor)
              )
            } else {
              ShifuEmblemCanvas(lineColor = lineColor, modifier = Modifier.fillMaxSize())
            }
          }
        }
      }

      // Action Buttons: In-box demo + Real System Overlay Demo
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = {
            scope.launch {
              sandboxState = SandboxState.IDLE_BUBBLE
              sandboxRunId++
              if (!settings.autoDockEnabled) {
                statusHint = "请先打开下方「闲置自动贴边隐藏」再观察自动缩窄效果"
              }
            }
          },
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).height(42.dp).testTag("sandbox_demo_dock_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.TouchApp,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("模拟演示贴边", style = MaterialTheme.typography.labelMedium)
        }

        Button(
          onClick = {
            if (isOverlayRunning) {
              onDemoRealAutoDock()
            } else {
              onStartAndDemoOverlay()
            }
          },
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1.15f).height(42.dp).testTag("real_demo_dock_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text =
              when {
                !hasOverlayPermission -> "去授权并实测贴边"
                isOverlayRunning -> "在屏上实测自动隐藏"
                else -> "开启并实测自动隐藏"
              },
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }
  }
}
