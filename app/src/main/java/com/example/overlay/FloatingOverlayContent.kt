package com.example.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SymbolCatalog
import com.example.model.GreekLetterPair
import com.example.model.OverlaySettings
import com.example.model.SymbolCategory
import com.example.model.SymbolItem
import com.example.model.TapBehaviorOption
import com.example.ui.components.ShifuEmblemBadge
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.EmeraldSuccessDarkText
import com.example.ui.theme.MinimalSymbolsTheme

enum class OverlayMode {
  BUBBLE,
  DOCKED_TAB,
  EXPANDED_PANEL,
}

@Composable
fun FloatingOverlayRoot(
  mode: OverlayMode,
  isDockedRight: Boolean,
  settings: OverlaySettings,
  recentSymbols: List<String>,
  favoriteSymbols: List<String>,
  customSymbols: List<SymbolItem>,
  lastCopiedBadge: String?,
  isSearchFocusable: Boolean,
  onToggleSearchFocusable: (Boolean) -> Unit,
  onSymbolTap: (SymbolItem, isComposerActive: Boolean) -> Unit,
  onCopyComposerText: (String) -> Unit,
  onCollapseToEdge: () -> Unit,
  onStopService: () -> Unit,
) {
  MinimalSymbolsTheme(overlaySettings = settings) {
    val bgColor = Color(settings.badgeBgColorArgb)
    val lineColor = Color(settings.badgeLineColorArgb)
    when (mode) {
      OverlayMode.BUBBLE -> {
        FloatingBubbleHandle(
          sizeDp = settings.handleSize.bubbleDp,
          bgColor = bgColor,
          lineColor = lineColor,
        )
      }
      OverlayMode.DOCKED_TAB -> {
        DockedEdgeTab(
          isDockedRight = isDockedRight,
          opacity = settings.edgeOpacity,
          widthDp = settings.handleSize.tabWidthDp,
          heightDp = settings.handleSize.tabHeightDp,
          bgColor = bgColor,
          lineColor = lineColor,
        )
      }
      OverlayMode.EXPANDED_PANEL -> {
        ExpandedSymbolPanel(
          settings = settings,
          recentSymbols = recentSymbols,
          favoriteSymbols = favoriteSymbols,
          customSymbols = customSymbols,
          lastCopiedBadge = lastCopiedBadge,
          isSearchFocusable = isSearchFocusable,
          onToggleSearchFocusable = onToggleSearchFocusable,
          onSymbolTap = onSymbolTap,
          onCopyComposerText = onCopyComposerText,
          onCollapseToEdge = onCollapseToEdge,
          onStopService = onStopService,
        )
      }
    }
  }
}

@Composable
private fun FloatingBubbleHandle(
  sizeDp: Int,
  bgColor: Color,
  lineColor: Color,
) {
  ShifuEmblemBadge(
    bgColor = bgColor,
    lineColor = lineColor,
    size = sizeDp.dp,
    shape = CircleShape,
    border = BorderStroke(1.dp, lineColor.copy(alpha = 0.3f)),
    shadowElevation = 8.dp,
    modifier = Modifier.semantics { contentDescription = "悬浮符号球，点击展开或拖动停靠边缘" },
  )
}

@Composable
private fun DockedEdgeTab(
  isDockedRight: Boolean,
  opacity: Float,
  widthDp: Int,
  heightDp: Int,
  bgColor: Color,
  lineColor: Color,
) {
  val shape =
    if (isDockedRight) {
      RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 0.dp, bottomEnd = 0.dp)
    } else {
      RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 12.dp, bottomEnd = 12.dp)
    }

  Box(
    modifier =
      Modifier.width(widthDp.dp)
        .height(heightDp.dp)
        .alpha(opacity)
        .clip(shape)
        .background(bgColor.copy(alpha = 0.94f))
        .border(
          width = 0.8.dp,
          color = lineColor.copy(alpha = 0.38f),
          shape = shape,
        )
        .semantics { contentDescription = "已贴边隐藏的符号悬浮条，轻触展开" },
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.width(3.dp)
          .height((heightDp * 0.44f).dp)
          .clip(RoundedCornerShape(2.dp))
          .background(lineColor)
    )
  }
}

@Composable
private fun ExpandedSymbolPanel(
  settings: OverlaySettings,
  recentSymbols: List<String>,
  favoriteSymbols: List<String>,
  customSymbols: List<SymbolItem>,
  lastCopiedBadge: String?,
  isSearchFocusable: Boolean,
  onToggleSearchFocusable: (Boolean) -> Unit,
  onSymbolTap: (SymbolItem, isComposerActive: Boolean) -> Unit,
  onCopyComposerText: (String) -> Unit,
  onCollapseToEdge: () -> Unit,
  onStopService: () -> Unit,
) {
  var selectedCategory by remember {
    mutableStateOf(
      if (recentSymbols.isNotEmpty()) SymbolCategory.RECENT else SymbolCategory.FAVORITES
    )
  }
  var searchQuery by remember { mutableStateOf("") }
  var composerEnabled by remember(settings.tapBehavior) {
    mutableStateOf(settings.tapBehavior == TapBehaviorOption.COMPOSER)
  }
  var composerBuffer by remember { mutableStateOf("") }
  var lastTappedItem by remember { mutableStateOf<SymbolItem?>(null) }

  val allCatalog = remember(customSymbols) { customSymbols + SymbolCatalog.builtInSymbols }
  val symbolByChar = remember(allCatalog) { allCatalog.associateBy { it.char } }

  val filteredSymbols =
    remember(
      selectedCategory,
      searchQuery,
      recentSymbols,
      favoriteSymbols,
      customSymbols,
      allCatalog,
    ) {
      if (searchQuery.isNotBlank()) {
        val q = searchQuery.trim().lowercase()
        allCatalog.filter {
          it.char.lowercase().contains(q) ||
            it.name.lowercase().contains(q) ||
            it.englishName.lowercase().contains(q) ||
            it.keywords.lowercase().contains(q)
        }
      } else {
        when (selectedCategory) {
          SymbolCategory.ALL -> allCatalog
          SymbolCategory.RECENT ->
            recentSymbols.map { ch ->
              symbolByChar[ch]
                ?: SymbolItem(
                  char = ch,
                  name = "常用符号",
                  keywords = ch,
                  category = SymbolCategory.RECENT,
                  englishName = "Recent symbol",
                )
            }
          SymbolCategory.FAVORITES ->
            favoriteSymbols.map { ch ->
              symbolByChar[ch]
                ?: SymbolItem(
                  char = ch,
                  name = "收藏符号",
                  keywords = ch,
                  category = SymbolCategory.FAVORITES,
                  englishName = "Favorite symbol",
                )
            }
          SymbolCategory.CUSTOM -> customSymbols
          else -> allCatalog.filter { it.category == selectedCategory }
        }
      }
    }

  val overlayCategories = remember {
    listOf(
      SymbolCategory.RECENT,
      SymbolCategory.FAVORITES,
      SymbolCategory.PUNCTUATION,
      SymbolCategory.GREEK,
      SymbolCategory.ARROWS,
      SymbolCategory.MATH,
      SymbolCategory.NUMBERS,
      SymbolCategory.CURRENCY,
      SymbolCategory.SHAPES,
      SymbolCategory.BOX_DECOR,
      SymbolCategory.PHONETIC,
      SymbolCategory.KAOMOJI,
      SymbolCategory.CUSTOM,
      SymbolCategory.ALL,
    )
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
    tonalElevation = 8.dp,
    shadowElevation = 12.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
      // Top Header Bar
      Row(
        modifier = Modifier.fillMaxWidth().height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.DragIndicator,
          contentDescription = "拖动面板",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "拾符",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.width(8.dp))

        AnimatedVisibility(
          visible = lastCopiedBadge != null,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = EmeraldSuccessContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = EmeraldSuccessDarkText,
                modifier = Modifier.size(12.dp),
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = "已复制 ${lastCopiedBadge ?: ""}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = EmeraldSuccessDarkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Composer Mode Toggle
        Surface(
          shape = RoundedCornerShape(8.dp),
          color =
            if (composerEnabled) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
          modifier =
            Modifier.clickable { composerEnabled = !composerEnabled }
              .semantics { contentDescription = "切换连续拼接模式" },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.EditNote,
              contentDescription = null,
              tint =
                if (composerEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
              text = "拼接",
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color =
                if (composerEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
          onClick = {
            if (isSearchFocusable) {
              searchQuery = ""
              onToggleSearchFocusable(false)
            } else {
              onToggleSearchFocusable(true)
            }
          },
          modifier = Modifier.size(30.dp),
        ) {
          Icon(
            imageVector = if (isSearchFocusable) Icons.Rounded.Clear else Icons.Rounded.Search,
            contentDescription = if (isSearchFocusable) "关闭搜索" else "搜索符号",
            tint =
              if (isSearchFocusable) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp),
          )
        }

        IconButton(onClick = onCollapseToEdge, modifier = Modifier.size(30.dp)) {
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = "贴边收起",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }

        IconButton(onClick = onStopService, modifier = Modifier.size(28.dp)) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "关闭悬浮球",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
          )
        }
      }

      // Optional Inline Search Box
      if (isSearchFocusable) {
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().height(36.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (searchQuery.isEmpty()) {
                Text(
                  text = "中英文搜索 (如: 箭头 / Alpha / star)",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                textStyle =
                  MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                  ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
              )
            }
            if (searchQuery.isNotEmpty()) {
              Icon(
                imageVector = Icons.Rounded.Clear,
                contentDescription = "清除",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp).clickable { searchQuery = "" },
              )
            }
          }
        }
      }

      // Composer Buffer Bar
      if (composerEnabled || composerBuffer.isNotEmpty()) {
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().height(38.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = composerBuffer.ifEmpty { "点击下方符号连续拼接..." },
              style = MaterialTheme.typography.bodyMedium,
              color =
                if (composerBuffer.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (composerBuffer.isNotEmpty()) {
              IconButton(onClick = { composerBuffer = "" }, modifier = Modifier.size(28.dp)) {
                Icon(
                  imageVector = Icons.Rounded.Clear,
                  contentDescription = "清空拼接",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(15.dp),
                )
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier =
                  Modifier.clickable {
                    onCopyComposerText(composerBuffer)
                    composerBuffer = ""
                  },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "复制拼接内容",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp),
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = "复制",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Category Strip
      if (searchQuery.isBlank()) {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
          items(overlayCategories, key = { it.id }) { category ->
            val selected = category == selectedCategory
            Surface(
              shape = RoundedCornerShape(8.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
              modifier = Modifier.clickable { selectedCategory = category },
            ) {
              Text(
                text = category.label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color =
                  if (selected) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
      }

      // Symbol Grid (Greek category renders Paired Dual Cards!)
      val isGreekPairView =
        selectedCategory == SymbolCategory.GREEK && searchQuery.isBlank()

      val handleTap: (SymbolItem) -> Unit = { item ->
        lastTappedItem = item
        if (composerEnabled) {
          composerBuffer += item.char
        } else {
          onSymbolTap(item, false)
        }
      }

      if (isGreekPairView) {
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          modifier = Modifier.fillMaxWidth().weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(
            items = SymbolCatalog.greekPairs,
            key = { "ov_pair_${it.englishTitle}" },
          ) { pair ->
            OverlayGreekPairCard(
              pair = pair,
              onTapUpper = { handleTap(pair.upper) },
              onTapLower = { handleTap(pair.lower) },
            )
          }

          item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
              text = "常用变体 · Variants",
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 4.dp),
            )
          }

          items(
            items = SymbolCatalog.greekVariants,
            key = { "ov_var_${it.char}" },
          ) { variant ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
              modifier =
                Modifier.height(42.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { handleTap(variant) },
            ) {
              Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = variant.char,
                  fontSize = 18.sp,
                  color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = variant.englishName,
                  fontSize = 11.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      } else if (filteredSymbols.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text =
              when {
                searchQuery.isNotBlank() -> "未找到匹配符号"
                selectedCategory == SymbolCategory.RECENT -> "暂无最近使用，先选个喜欢的符号吧"
                selectedCategory == SymbolCategory.CUSTOM -> "请在主应用「符号库」中添加自定义符号"
                else -> "暂无符号"
              },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      } else {
        val isKaomojiOrLong =
          selectedCategory == SymbolCategory.KAOMOJI ||
            filteredSymbols.any { it.char.length > 3 }
        LazyVerticalGrid(
          columns = GridCells.Fixed(if (isKaomojiOrLong) 2 else 6),
          modifier = Modifier.fillMaxWidth().weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(
            items = filteredSymbols,
            key = { "${it.category.id}_${it.char}" },
            span = { item ->
              if (item.char.length > 3 && !isKaomojiOrLong) GridItemSpan(3) else GridItemSpan(1)
            },
          ) { item ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
              modifier =
                Modifier.height(42.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { handleTap(item) }
                  .semantics { contentDescription = "${item.name} ${item.englishName} ${item.char}" },
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
              ) {
                Text(
                  text = item.char,
                  fontSize = if (item.char.length > 3) 13.sp else 19.sp,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
      }

      // Compact Bottom Bilingual Hint Strip inside Overlay
      lastTappedItem?.let { item ->
        if (item.englishName.isNotBlank()) {
          Spacer(modifier = Modifier.height(6.dp))
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "${item.char}  ${item.name} · ${item.englishName}",
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OverlayGreekPairCard(
  pair: GreekLetterPair,
  onTapUpper: () -> Unit,
  onTapLower: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
    modifier = Modifier.fillMaxWidth().height(58.dp),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .clickable(onClick = onTapUpper)
              .semantics { contentDescription = "大写 ${pair.englishTitle} ${pair.upper.char}" },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = pair.upper.char,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        VerticalDivider(
          thickness = 0.6.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
          modifier = Modifier.padding(vertical = 6.dp),
        )
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .clickable(onClick = onTapLower)
              .semantics { contentDescription = "小写 ${pair.englishTitle} ${pair.lower.char}" },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = pair.lower.char,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
      HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
      )
      Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = pair.englishTitle,
          fontSize = 10.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
