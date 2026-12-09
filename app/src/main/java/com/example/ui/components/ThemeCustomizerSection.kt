package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.model.OverlaySettings
import com.example.model.ThemePalettePresets

private val quickColorSwatches =
  listOf(
    0xFFF59E0BL, // Amber
    0xFFD9381EL, // Cinnabar
    0xFF1D4ED8L, // Cobalt
    0xFF059669L, // Emerald
    0xFF7C3AEDL, // Violet
    0xFFDB2777L, // Rose
    0xFF0891B2L, // Cyan
    0xFF18181BL, // Sumi Ink
    0xFF334155L, // Slate Ink
    0xFFFFF7E6L, // Warm Ivory
    0xFFF3EFE6L, // Rice Paper
    0xFFFBBF24L, // Bright Gold
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeCustomizerCard(
  settings: OverlaySettings,
  onUpdateSettings: ((OverlaySettings) -> OverlaySettings) -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingBackground by remember { mutableStateOf(true) }

  val bgColor = Color(settings.badgeBgColorArgb)
  val lineColor = Color(settings.badgeLineColorArgb)
  val contrastRatio = remember(settings.badgeBgColorArgb, settings.badgeLineColorArgb) {
    ColorUtils.calculateContrast(lineColor.toArgb(), bgColor.toArgb())
  }

  val activeColorArgb =
    if (editingBackground) settings.badgeBgColorArgb else settings.badgeLineColorArgb
  val hsv = remember(activeColorArgb) {
    FloatArray(3).also { AndroidColor.colorToHSV(Color(activeColorArgb).toArgb(), it) }
  }

  val updateCustomColor: (Long) -> Unit = { newArgb ->
    onUpdateSettings {
      if (editingBackground) {
        it.copy(palettePresetId = "custom", badgeBgColorArgb = newArgb)
      } else {
        it.copy(palettePresetId = "custom", badgeLineColorArgb = newArgb)
      }
    }
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth().testTag("theme_customizer_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      // Live Preview Row: Circle + Rounded Square + Color Hex Badges
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ShifuEmblemBadge(
          bgColor = bgColor,
          lineColor = lineColor,
          size = 52.dp,
          shape = CircleShape,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
          shadowElevation = 3.dp,
        )
        ShifuEmblemBadge(
          bgColor = bgColor,
          lineColor = lineColor,
          size = 52.dp,
          shape = RoundedCornerShape(15.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
          shadowElevation = 3.dp,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          val presetName =
            ThemePalettePresets.findById(settings.palettePresetId)?.name ?: "自由定制配色"
          Text(
            text = presetName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              "底色 ${formatHex(settings.badgeBgColorArgb)} · 线条 ${formatHex(settings.badgeLineColorArgb)}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable {
                onUpdateSettings {
                  it.copy(
                    palettePresetId = "custom",
                    badgeBgColorArgb = it.badgeLineColorArgb,
                    badgeLineColorArgb = it.badgeBgColorArgb,
                  )
                }
              }
              .testTag("swap_badge_colors"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.SwapHoriz,
              contentDescription = "对调底色与线条颜色",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // 6 Preset Palettes
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "精选配色方案",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ThemePalettePresets.all.forEach { preset ->
            val selected =
              settings.palettePresetId == preset.id &&
                settings.badgeBgColorArgb == preset.bgColorArgb &&
                settings.badgeLineColorArgb == preset.lineColorArgb
            Surface(
              shape = RoundedCornerShape(12.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              border =
                BorderStroke(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline,
                ),
              modifier =
                Modifier.clip(RoundedCornerShape(12.dp))
                  .clickable {
                    onUpdateSettings {
                      it.copy(
                        palettePresetId = preset.id,
                        badgeBgColorArgb = preset.bgColorArgb,
                        badgeLineColorArgb = preset.lineColorArgb,
                      )
                    }
                  }
                  .testTag("preset_${preset.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ShifuEmblemBadge(
                  bgColor = Color(preset.bgColorArgb),
                  lineColor = Color(preset.lineColorArgb),
                  size = 20.dp,
                  border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                )
                Text(
                  text = preset.name,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Free Color Customization: Target Switch (Background vs Line) + Swatches + HSV Sliders
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "自由调色（底色 / 线条颜色）",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ColorTargetButton(
            label = "底色",
            color = bgColor,
            selected = editingBackground,
            onClick = { editingBackground = true },
            modifier = Modifier.weight(1f).testTag("edit_bg_color_tab"),
          )
          ColorTargetButton(
            label = "线条颜色",
            color = lineColor,
            selected = !editingBackground,
            onClick = { editingBackground = false },
            modifier = Modifier.weight(1f).testTag("edit_line_color_tab"),
          )
        }

        // 12 Quick Swatches
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quickColorSwatches.forEach { swatchArgb ->
            val swatchColor = Color(swatchArgb)
            val isSelected = (swatchArgb and 0xFFFFFFL) == (activeColorArgb and 0xFFFFFFL)
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(swatchColor)
                  .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                  )
                  .clickable { updateCustomColor(swatchArgb) },
            ) {
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "已选中色块",
                  tint =
                    if (swatchColor.luminance() > 0.55f) Color(0xFF141518) else Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        // Hue Slider
        HsvSliderRow(
          label = "色相",
          value = hsv[0],
          valueRange = 0f..360f,
          gradientBrush =
            Brush.horizontalGradient(
              listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red,
              )
            ),
          onValueChange = { newHue ->
            val next = floatArrayOf(newHue, hsv[1].coerceAtLeast(0.05f), hsv[2].coerceAtLeast(0.10f))
            updateCustomColor(AndroidColor.HSVToColor(next).toLong() or 0xFF000000L)
          },
        )

        // Saturation Slider
        HsvSliderRow(
          label = "饱和度",
          value = hsv[1],
          valueRange = 0f..1f,
          gradientBrush =
            Brush.horizontalGradient(
              listOf(
                Color(AndroidColor.HSVToColor(floatArrayOf(hsv[0], 0f, hsv[2]))),
                Color(AndroidColor.HSVToColor(floatArrayOf(hsv[0], 1f, hsv[2]))),
              )
            ),
          onValueChange = { newSat ->
            val next = floatArrayOf(hsv[0], newSat, hsv[2])
            updateCustomColor(AndroidColor.HSVToColor(next).toLong() or 0xFF000000L)
          },
        )

        // Brightness / Value Slider
        HsvSliderRow(
          label = "明度",
          value = hsv[2],
          valueRange = 0.06f..1f,
          gradientBrush =
            Brush.horizontalGradient(
              listOf(
                Color(AndroidColor.HSVToColor(floatArrayOf(hsv[0], hsv[1], 0.06f))),
                Color(AndroidColor.HSVToColor(floatArrayOf(hsv[0], hsv[1], 1f))),
              )
            ),
          onValueChange = { newVal ->
            val next = floatArrayOf(hsv[0], hsv[1], newVal)
            updateCustomColor(AndroidColor.HSVToColor(next).toLong() or 0xFF000000L)
          },
        )

        if (contrastRatio < 2.2) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "当前底色与线条明暗较接近，建议拉开对比度会更醒目",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = "同步应用全局强调色",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "开启后，按钮与悬浮面板高亮色会随上述配色实时变化",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = settings.syncThemeWithBadge,
          onCheckedChange = { checked ->
            onUpdateSettings { it.copy(syncThemeWithBadge = checked) }
          },
          modifier = Modifier.testTag("switch_sync_theme"),
        )
      }

      Text(
        text = "注：手机桌面启动图标受安卓系统规范限制固定为琥珀玄墨，此处配色会实时应用于悬浮球、贴边隐藏条、悬浮面板及软件内视觉。",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ColorTargetButton(
  label: String,
  color: Color,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border =
      BorderStroke(
        1.dp,
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      ),
    modifier = modifier.height(42.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier.size(16.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.8.dp, MaterialTheme.colorScheme.outline, CircleShape)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun HsvSliderRow(
  label: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  gradientBrush: Brush,
  onValueChange: (Float) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(44.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(gradientBrush)
            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
      )
      Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors =
          SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
          ),
        modifier = Modifier.height(28.dp),
      )
    }
  }
}

private fun formatHex(argb: Long): String {
  val rgb = (argb and 0xFFFFFFL).toInt()
  return "#%06X".format(rgb)
}
