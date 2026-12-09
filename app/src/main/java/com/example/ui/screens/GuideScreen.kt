package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppContainer
import com.example.data.DailyQuoteCatalog
import com.example.ui.components.DonateSupportCard
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.EmeraldSuccessDarkText
import kotlinx.coroutines.delay

@Composable
fun GuideScreen(
  hasOverlayPermission: Boolean,
  isOverlayRunning: Boolean,
  isImeEnabled: Boolean,
  onRequestOverlayPermission: () -> Unit,
  onStartOverlay: () -> Unit,
  onExpandOverlay: () -> Unit,
  onOpenImeSettings: () -> Unit,
  onShowImePicker: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var sandboxText by remember { mutableStateOf("") }
  var quoteOffset by remember { mutableIntStateOf(0) }
  var copiedNotice by remember { mutableStateOf<String?>(null) }

  val currentQuote = remember(quoteOffset) { DailyQuoteCatalog.quoteForToday(quoteOffset) }

  LaunchedEffect(copiedNotice) {
    if (copiedNotice != null) {
      delay(1600L)
      copiedNotice = null
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Spacer(modifier = Modifier.height(8.dp))

      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "关于",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "使用指南、版本与开发者信息",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

    // Daily Quote Box (Top of screen, daily auto-updated, authentic bilingual/single-language)
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth().testTag("daily_quote_card"),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.FormatQuote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (quoteOffset == 0) "每日一句" else "灵感短句",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.weight(1f))
          IconButton(
            onClick = { quoteOffset += 1 },
            modifier = Modifier.size(32.dp).testTag("next_quote_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "换一句",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(17.dp),
            )
          }
          IconButton(
            onClick = {
              val fullQuote =
                buildString {
                  append(currentQuote.primaryText)
                  if (!currentQuote.secondaryText.isNullOrBlank()) {
                    append("\n")
                    append(currentQuote.secondaryText)
                  }
                }
              AppContainer.copyToClipboard(context, fullQuote, vibrate = true)
              copiedNotice = "已复制短句"
            },
            modifier = Modifier.size(32.dp).testTag("copy_quote_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = "复制短句",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
          }
        }

        SelectionContainer {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = currentQuote.primaryText,
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (!currentQuote.secondaryText.isNullOrBlank()) {
              Text(
                text = currentQuote.secondaryText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (!currentQuote.author.isNullOrBlank()) {
              Text(
                text = "— ${currentQuote.author}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
              )
            }
          }
        }
      }
    }

    GuideStepCard(
      stepNumber = "01",
      icon = Icons.Rounded.Layers,
      title = "开启顶层悬浮权限",
      description = "在系统设置中允许「拾符」显示在其他应用上层。悬浮球仅在需要时展开，平时不会打断你的操作。",
      actionContent = {
        if (!hasOverlayPermission) {
          Button(
            onClick = onRequestOverlayPermission,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("guide_grant_permission_button"),
          ) {
            Text("立即授权悬浮窗")
          }
        } else if (!isOverlayRunning) {
          Button(
            onClick = onStartOverlay,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("guide_start_overlay_button"),
          ) {
            Text("开启悬浮球")
          }
        } else {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.CheckCircleOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "悬浮球已运行",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      },
    )

    GuideStepCard(
      stepNumber = "02",
      icon = Icons.Rounded.Swipe,
      title = "贴边自动隐身手势",
      description =
        "• 拖动悬浮球可自由调整高度，松手后自动吸靠左/右边缘\n" +
          "• 闲置 2 秒后自动缩窄为半透明边缘细条，透出底层内容不遮挡视野\n" +
          "• 轻触边缘细条即可弹出符号面板，点选符号或点击面板外立即自动收起",
    )

    GuideStepCard(
      stepNumber = "03",
      icon = Icons.Rounded.Keyboard,
      title = "两种输入方式随心选",
      description =
        "• 直接上屏（免粘贴）：在「配置」中启用「拾符符号键盘」，聊天时点键盘切换键即可把符号直接打进输入框，点右上角「切回键盘」秒回 Gboard。\n" +
          "• 悬浮球粘贴（不切键盘）：开启 Gboard 工具栏「剪贴板」，点选悬浮面板符号后直接点顶部候选条即可粘贴。",
      actionContent = {
        FilledTonalButton(
          onClick = if (isImeEnabled) onShowImePicker else onOpenImeSettings,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("guide_ime_action_button"),
        ) {
          Text(if (isImeEnabled) "切换输入法体验" else "开启拾符直输键盘")
        }
      },
    )

    // Interactive Test Sandbox
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "实操测试区",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
              onClick = if (isImeEnabled) onShowImePicker else onOpenImeSettings,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.height(36.dp).testTag("guide_test_ime_button"),
            ) {
              Text(
                text = if (isImeEnabled) "切换拾符键盘" else "启用直输键盘",
                style = MaterialTheme.typography.labelMedium,
              )
            }
            if (hasOverlayPermission && isOverlayRunning) {
              FilledTonalButton(
                onClick = onExpandOverlay,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(36.dp).testTag("guide_test_expand_button"),
              ) {
                Text("呼出悬浮面板", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }

        OutlinedTextField(
          value = sandboxText,
          onValueChange = { sandboxText = it },
          label = { Text("在此测试直接输入或 Gboard 粘贴") },
          placeholder = { Text("先点此处弹出键盘，再切换「拾符符号键盘」或轻触边缘悬浮条...") },
          minLines = 3,
          maxLines = 5,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("guide_sandbox_input"),
        )
      }
    }

    // Version & Developer Info Card
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth().testTag("about_developer_card"),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "软件版本与开发者信息",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "当前版本",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "拾符 v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.MailOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(
            modifier =
              Modifier.weight(1f).clickable {
                val email = "gaoder@hotmail.com"
                val intent =
                  Intent(Intent.ACTION_SENDTO).apply { data = Uri.parse("mailto:$email") }
                try {
                  context.startActivity(intent)
                } catch (_: Exception) {
                  AppContainer.copyToClipboard(context, email, vibrate = true)
                  copiedNotice = "已复制邮箱"
                }
              }
          ) {
            Text(
              text = "开发者邮箱",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "gaoder@hotmail.com",
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier =
              Modifier.clip(RoundedCornerShape(10.dp))
                .clickable {
                  AppContainer.copyToClipboard(context, "gaoder@hotmail.com", vibrate = true)
                  copiedNotice = "已复制邮箱"
                }
                .testTag("copy_developer_email_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "复制开发者邮箱",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "复制",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }

    // Tip / Buy Developer a Bottle of Water Card
    DonateSupportCard(
      onNotify = { message -> copiedNotice = message },
    )
    }

    AnimatedVisibility(
      visible = copiedNotice != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 16.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmeraldSuccessContainer,
        shadowElevation = 4.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = EmeraldSuccessDarkText,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = copiedNotice ?: "",
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldSuccessDarkText,
          )
        }
      }
    }
  }
}

@Composable
private fun GuideStepCard(
  stepNumber: String,
  icon: ImageVector,
  title: String,
  description: String,
  actionContent: (@Composable () -> Unit)? = null,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "STEP $stepNumber",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (actionContent != null) {
        Spacer(modifier = Modifier.height(2.dp))
        actionContent()
      }
    }
  }
}
