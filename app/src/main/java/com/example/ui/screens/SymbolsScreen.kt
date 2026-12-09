package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SymbolCatalog
import com.example.model.GreekLetterPair
import com.example.model.SymbolCategory
import com.example.model.SymbolItem
import com.example.ui.MainUiState
import com.example.ui.components.ShifuEmblemBadge
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.EmeraldSuccessDarkText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SymbolsScreen(
  uiState: MainUiState,
  hasOverlayPermission: Boolean,
  onRequestOverlayPermission: () -> Unit,
  onStartOverlay: () -> Unit,
  onExpandOverlay: () -> Unit,
  onStopOverlay: () -> Unit,
  onSelectCategory: (SymbolCategory) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onToggleShowEnglishNames: () -> Unit,
  onSymbolTap: (SymbolItem) -> Unit,
  onCopyText: (String) -> Unit,
  onToggleComposerMode: () -> Unit,
  onBackspaceComposer: () -> Unit,
  onClearComposer: () -> Unit,
  onCopyComposer: () -> Unit,
  onAppendToComposer: (String) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onAddCustomSymbol: (String, String) -> Unit,
  onRemoveCustomSymbol: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var detailSymbol by remember { mutableStateOf<SymbolItem?>(null) }
  var showAddCustomDialog by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Spacer(modifier = Modifier.height(8.dp))

    // Top Header + Copied Toast Pill
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "拾符",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "点按复制 · 长按详情 · 右侧 EN 切换英文对照",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      AnimatedVisibility(
        visible = uiState.copiedBadgeText != null,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = EmeraldSuccessContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              tint = EmeraldSuccessDarkText,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "已复制 ${uiState.copiedBadgeText ?: ""}",
              style = MaterialTheme.typography.labelMedium,
              color = EmeraldSuccessDarkText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Floating Overlay Quick Controller Card
    OverlayControllerCard(
      hasPermission = hasOverlayPermission,
      isRunning = uiState.isOverlayRunning,
      badgeBgColor = Color(uiState.overlaySettings.badgeBgColorArgb),
      badgeLineColor = Color(uiState.overlaySettings.badgeLineColorArgb),
      onRequestPermission = onRequestOverlayPermission,
      onStartOverlay = onStartOverlay,
      onExpandOverlay = onExpandOverlay,
      onStopOverlay = onStopOverlay,
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Search + EN Bilingual Toggle + Composer + Add Custom Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = {
          Text(
            text = "中英文搜索 (箭头 / Alpha / 约等于)",
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "搜索",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(
                imageVector = Icons.Rounded.Clear,
                contentDescription = "清空搜索",
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          ),
        modifier = Modifier.weight(1f).testTag("symbol_search_input"),
      )

      // EN Bilingual Card Mode Toggle
      Surface(
        shape = RoundedCornerShape(14.dp),
        color =
          if (uiState.showEnglishNames) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surface,
        border =
          BorderStroke(
            1.dp,
            if (uiState.showEnglishNames) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline,
          ),
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggleShowEnglishNames)
            .testTag("toggle_english_names_button")
            .semantics { contentDescription = "切换英文名称对照视图" },
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "EN",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color =
              if (uiState.showEnglishNames) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color =
          if (uiState.composerEnabled) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surface,
        border =
          BorderStroke(
            1.dp,
            if (uiState.composerEnabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline,
          ),
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggleComposerMode)
            .testTag("toggle_composer_button")
            .semantics { contentDescription = "切换连续拼接模式" },
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.EditNote,
            contentDescription = "连续拼接",
            tint =
              if (uiState.composerEnabled) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { showAddCustomDialog = true }
            .testTag("add_custom_symbol_button")
            .semantics { contentDescription = "添加自定义符号" },
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "添加自定义符号",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Composer Strip
    AnimatedVisibility(visible = uiState.composerEnabled || uiState.composerText.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = uiState.composerText.ifEmpty { "拼接模式已开启：点击多个符号组合后一键复制" },
            style = MaterialTheme.typography.bodyLarge,
            color =
              if (uiState.composerText.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
              else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (uiState.composerText.isNotEmpty()) {
            IconButton(onClick = onBackspaceComposer, modifier = Modifier.size(36.dp)) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "退格",
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(onClick = onClearComposer, modifier = Modifier.size(36.dp)) {
              Icon(
                imageVector = Icons.Rounded.Clear,
                contentDescription = "清空",
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
              onClick = onCopyComposer,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.height(36.dp).testTag("copy_composer_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("复制", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
    }

    // Live Bilingual Symbol Hint Bar (shows Chinese + English expression of the last tapped symbol)
    uiState.lastTappedSymbol?.let { tapped ->
      if (tapped.englishName.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = tapped.char,
              fontSize = 18.sp,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = tapped.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = tapped.englishName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .clickable { onCopyText(tapped.englishName) }
                  .semantics { contentDescription = "复制英文表达" },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentCopy,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "复制英文",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Category Chips
    if (uiState.searchQuery.isBlank()) {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(SymbolCategory.entries, key = { it.id }) { category ->
          val selected = category == uiState.selectedCategory
          Surface(
            shape = RoundedCornerShape(10.dp),
            color =
              if (selected) MaterialTheme.colorScheme.onBackground
              else MaterialTheme.colorScheme.surface,
            border =
              if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier.height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSelectCategory(category) }
                .testTag("category_${category.id}"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 14.dp),
            ) {
              Text(
                text = category.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color =
                  if (selected) MaterialTheme.colorScheme.background
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
    }

    // Symbol Grid (Special paired dual cards for Greek category!)
    val isGreekPairView =
      uiState.selectedCategory == SymbolCategory.GREEK && uiState.searchQuery.isBlank()

    if (isGreekPairView) {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
        val pairColumns = if (maxWidth >= 600.dp) 4 else if (maxWidth >= 340.dp) 3 else 2
        LazyVerticalGrid(
          columns = GridCells.Fixed(pairColumns),
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(
            items = SymbolCatalog.greekPairs,
            key = { "pair_${it.englishTitle}" },
          ) { pair ->
            GreekPairCard(
              pair = pair,
              showChineseName = uiState.showEnglishNames,
              isUpperFav = uiState.favoriteSymbols.contains(pair.upper.char),
              isLowerFav = uiState.favoriteSymbols.contains(pair.lower.char),
              onTapUpper = { onSymbolTap(pair.upper) },
              onTapLower = { onSymbolTap(pair.lower) },
              onLongPressUpper = { detailSymbol = pair.upper },
              onLongPressLower = { detailSymbol = pair.lower },
            )
          }

          item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
              text = "常用变体 · Variants",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
          }

          items(
            items = SymbolCatalog.greekVariants,
            key = { "variant_${it.char}" },
          ) { variant ->
            BilingualSymbolCard(
              item = variant,
              isFavorite = uiState.favoriteSymbols.contains(variant.char),
              compact = !uiState.showEnglishNames,
              onClick = { onSymbolTap(variant) },
              onLongClick = { detailSymbol = variant },
            )
          }
        }
      }
    } else if (uiState.displayedSymbols.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(24.dp),
        ) {
          Text(
            text = "⌘",
            fontSize = 40.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text =
              when {
                uiState.searchQuery.isNotBlank() -> "没有找到匹配「${uiState.searchQuery}」的符号"
                uiState.selectedCategory == SymbolCategory.RECENT -> "还没有最近使用记录，点按任意符号即可记录"
                uiState.selectedCategory == SymbolCategory.CUSTOM -> "还没有自定义符号"
                else -> "此分类暂无符号"
              },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          if (uiState.selectedCategory == SymbolCategory.CUSTOM) {
            Spacer(modifier = Modifier.height(12.dp))
            FilledTonalButton(onClick = { showAddCustomDialog = true }) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("添加自定义符号")
            }
          }
        }
      }
    } else if (uiState.showEnglishNames) {
      // 2-column Bilingual Card View showing Symbol + Chinese + English expression
      BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
        val columns = if (maxWidth >= 640.dp) 3 else 2
        LazyVerticalGrid(
          columns = GridCells.Fixed(columns),
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(
            items = uiState.displayedSymbols,
            key = { "${it.category.id}_${it.char}" },
          ) { item ->
            BilingualSymbolCard(
              item = item,
              isFavorite = uiState.favoriteSymbols.contains(item.char),
              compact = false,
              onClick = { onSymbolTap(item) },
              onLongClick = { detailSymbol = item },
            )
          }
        }
      }
    } else {
      // Standard Ultra-Compact Symbol Grid
      BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
        val columns =
          when {
            maxWidth >= 600.dp -> 8
            maxWidth >= 420.dp -> 6
            else -> 5
          }
        val isKaomoji = uiState.selectedCategory == SymbolCategory.KAOMOJI
        LazyVerticalGrid(
          columns = GridCells.Fixed(if (isKaomoji) 2 else columns),
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(
            items = uiState.displayedSymbols,
            key = { "${it.category.id}_${it.char}" },
            span = { item ->
              if (item.char.length > 3 && !isKaomoji) GridItemSpan(2) else GridItemSpan(1)
            },
          ) { item ->
            val isFav = uiState.favoriteSymbols.contains(item.char)
            SymbolTile(
              item = item,
              isFavorite = isFav,
              onClick = { onSymbolTap(item) },
              onLongClick = { detailSymbol = item },
            )
          }
        }
      }
    }
  }

  // Symbol Detail Bottom Sheet (Always displays Chinese + English expression + Unicode)
  detailSymbol?.let { symbol ->
    val isFav = uiState.favoriteSymbols.contains(symbol.char)
    ModalBottomSheet(
      onDismissRequest = { detailSymbol = null },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.size(88.dp),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
            Text(
              text = symbol.char,
              fontSize = if (symbol.char.length > 3) 20.sp else 40.sp,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              textAlign = TextAlign.Center,
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = symbol.name,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (symbol.englishName.isNotBlank()) {
          Spacer(modifier = Modifier.height(6.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier =
              Modifier.clip(RoundedCornerShape(10.dp))
                .clickable { onCopyText(symbol.englishName) },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = symbol.englishName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "复制英文名称",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = symbol.unicodeLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(20.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onToggleFavorite(symbol.char) },
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isFav) "已收藏" else "收藏")
          }
          Button(
            onClick = {
              onCopyText(symbol.char)
              detailSymbol = null
            },
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("复制符号")
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = {
              onAppendToComposer(symbol.char)
              detailSymbol = null
            },
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.EditNote,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("加入拼接栏")
          }

          if (symbol.isCustom) {
            OutlinedButton(
              onClick = {
                onRemoveCustomSymbol(symbol.char)
                detailSymbol = null
              },
              colors =
                ButtonDefaults.outlinedButtonColors(
                  contentColor = MaterialTheme.colorScheme.error
                ),
              modifier = Modifier.weight(1f).height(46.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("删除")
            }
          }
        }
      }
    }
  }

  // Add Custom Symbol Dialog
  if (showAddCustomDialog) {
    AddCustomSymbolDialog(
      onDismiss = { showAddCustomDialog = false },
      onConfirm = { ch, label ->
        onAddCustomSymbol(ch, label)
        showAddCustomDialog = false
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GreekPairCard(
  pair: GreekLetterPair,
  showChineseName: Boolean,
  isUpperFav: Boolean,
  isLowerFav: Boolean,
  onTapUpper: () -> Unit,
  onTapLower: () -> Unit,
  onLongPressUpper: () -> Unit,
  onLongPressLower: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().height(76.dp),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
        // Left Half: Uppercase
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .combinedClickable(onClick = onTapUpper, onLongClick = onLongPressUpper)
              .semantics { contentDescription = "大写 ${pair.englishTitle} ${pair.upper.char}" },
          contentAlignment = Alignment.Center,
        ) {
          if (isUpperFav) {
            Box(
              modifier =
                Modifier.align(Alignment.TopStart)
                  .padding(5.dp)
                  .size(4.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
            )
          }
          Text(
            text = pair.upper.char,
            fontSize = 21.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        VerticalDivider(
          thickness = 0.7.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.75f),
          modifier = Modifier.padding(vertical = 8.dp),
        )

        // Right Half: Lowercase
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .combinedClickable(onClick = onTapLower, onLongClick = onLongPressLower)
              .semantics { contentDescription = "小写 ${pair.englishTitle} ${pair.lower.char}" },
          contentAlignment = Alignment.Center,
        ) {
          if (isLowerFav) {
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(5.dp)
                  .size(4.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
            )
          }
          Text(
            text = pair.lower.char,
            fontSize = 21.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      HorizontalDivider(
        thickness = 0.6.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
      )

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (showChineseName) "${pair.englishTitle} · ${pair.chineseTitle}" else pair.englishTitle,
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BilingualSymbolCard(
  item: SymbolItem,
  isFavorite: Boolean,
  compact: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
    modifier =
      Modifier.fillMaxWidth()
        .height(if (compact) 58.dp else 64.dp)
        .clip(RoundedCornerShape(12.dp))
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .semantics { contentDescription = "${item.name} ${item.englishName} ${item.char}" },
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = item.char,
          fontSize = if (item.char.length > 3) 12.sp else 20.sp,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = item.name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isFavorite) {
            Spacer(modifier = Modifier.width(4.dp))
            Box(
              modifier =
                Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
            )
          }
        }
        if (item.englishName.isNotBlank()) {
          Text(
            text = item.englishName,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun OverlayControllerCard(
  hasPermission: Boolean,
  isRunning: Boolean,
  badgeBgColor: Color,
  badgeLineColor: Color,
  onRequestPermission: () -> Unit,
  onStartOverlay: () -> Unit,
  onExpandOverlay: () -> Unit,
  onStopOverlay: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ShifuEmblemBadge(
        bgColor = badgeBgColor,
        lineColor = badgeLineColor,
        size = 42.dp,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, badgeLineColor.copy(alpha = 0.25f)),
      )

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isRunning) {
            Box(
              modifier = Modifier.size(8.dp).clip(CircleShape).background(EmeraldSuccess)
            )
            Spacer(modifier = Modifier.width(6.dp))
          }
          Text(
            text =
              when {
                !hasPermission -> "需要悬浮窗权限"
                isRunning -> "悬浮球运行中"
                else -> "全局悬浮符号球"
              },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text =
            when {
              !hasPermission -> "授权后即可在微信、备忘录等任意应用顶层呼出"
              isRunning -> "已自动贴靠边缘隐身，轻触边缘小条即可展开"
              else -> "贴边自动隐藏，配合 Gboard 一键输入特殊符号"
            },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      if (!hasPermission) {
        Button(
          onClick = onRequestPermission,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.height(40.dp).testTag("grant_overlay_permission_button"),
        ) {
          Text("去授权", style = MaterialTheme.typography.labelMedium)
        }
      } else if (isRunning) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilledTonalButton(
            onClick = onExpandOverlay,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.height(40.dp).testTag("expand_overlay_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("展开", style = MaterialTheme.typography.labelMedium)
          }
          OutlinedButton(
            onClick = onStopOverlay,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.height(40.dp).testTag("stop_overlay_button"),
          ) {
            Text("关闭", style = MaterialTheme.typography.labelMedium)
          }
        }
      } else {
        Button(
          onClick = onStartOverlay,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.height(40.dp).testTag("start_overlay_button"),
        ) {
          Text("开启", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SymbolTile(
  item: SymbolItem,
  isFavorite: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
    modifier =
      Modifier.height(54.dp)
        .clip(RoundedCornerShape(12.dp))
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .semantics { contentDescription = "${item.name} ${item.englishName} ${item.char}" },
  ) {
    Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
      if (isFavorite) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(3.dp)
              .size(5.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
        )
      }
      Text(
        text = item.char,
        fontSize = if (item.char.length > 3) 14.sp else 22.sp,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.align(Alignment.Center),
      )
    }
  }
}

@Composable
private fun AddCustomSymbolDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String) -> Unit,
) {
  var symbolText by remember { mutableStateOf("") }
  var labelText by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("添加自定义符号 / 常用短语") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = symbolText,
          onValueChange = { symbolText = it },
          label = { Text("符号或文本") },
          placeholder = { Text("例如: ⌘、꧁꧂、邮箱签名") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_symbol_input"),
        )
        OutlinedTextField(
          value = labelText,
          onValueChange = { labelText = it },
          label = { Text("名称备注 (便于搜索)") },
          placeholder = { Text("例如: 装饰花边") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_symbol_label_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(symbolText, labelText) },
        enabled = symbolText.isNotBlank(),
        modifier = Modifier.testTag("confirm_add_custom_symbol"),
      ) {
        Text("保存")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}
