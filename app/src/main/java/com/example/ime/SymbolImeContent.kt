package com.example.ime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.ShifuEmblemBadge
import com.example.ui.theme.EmeraldSuccessContainer
import com.example.ui.theme.EmeraldSuccessDarkText
import com.example.ui.theme.MinimalSymbolsTheme

@Composable
fun SymbolImeKeyboard(
  settings: OverlaySettings,
  recentSymbols: List<String>,
  favoriteSymbols: List<String>,
  customSymbols: List<SymbolItem>,
  lastInsertedBadge: String?,
  onCommitSymbol: (SymbolItem) -> Unit,
  onCommitSpace: () -> Unit,
  onCommitEnter: () -> Unit,
  onBackspace: () -> Unit,
  onSwitchBack: () -> Unit,
  onShowPicker: () -> Unit,
  onHideKeyboard: () -> Unit,
) {
  var selectedCategory by remember {
    mutableStateOf(
      if (recentSymbols.isNotEmpty()) SymbolCategory.RECENT else SymbolCategory.FAVORITES
    )
  }

  val allCatalog = remember(customSymbols) { customSymbols + SymbolCatalog.builtInSymbols }
  val symbolByChar = remember(allCatalog) { allCatalog.associateBy { it.char } }

  val displayedSymbols =
    remember(selectedCategory, recentSymbols, favoriteSymbols, customSymbols, allCatalog) {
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

  val imeCategories = remember {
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

  MinimalSymbolsTheme(overlaySettings = settings) {
    Surface(
      color = MaterialTheme.colorScheme.background,
      modifier = Modifier.fillMaxWidth().height(324.dp).navigationBarsPadding(),
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
        // Top Utility Bar: Brand + Inserted Pill + Switch Back to Gboard + Hide
        Row(
          modifier = Modifier.fillMaxWidth().height(36.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ShifuEmblemBadge(
            bgColor = Color(settings.badgeBgColorArgb),
            lineColor = Color(settings.badgeLineColorArgb),
            size = 24.dp,
          )
          Text(
            text = "拾符直输",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
          )

          AnimatedVisibility(
            visible = lastInsertedBadge != null,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Surface(shape = RoundedCornerShape(8.dp), color = EmeraldSuccessContainer) {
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
                  text = "已输入 ${lastInsertedBadge ?: ""}",
                  fontSize = 11.sp,
                  color = EmeraldSuccessDarkText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          Spacer(modifier = Modifier.weight(1f))

          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier =
              Modifier.height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSwitchBack)
                .semantics { contentDescription = "切回上一个输入法" },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "切回键盘",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier =
              Modifier.size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onHideKeyboard)
                .semantics { contentDescription = "收起键盘" },
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.KeyboardHide,
                contentDescription = "收起键盘",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Category Tabs
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
          items(imeCategories, key = { it.id }) { category ->
            val selected = category == selectedCategory
            Surface(
              shape = RoundedCornerShape(8.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface,
              border =
                BorderStroke(
                  0.8.dp,
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline,
                ),
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp)).clickable { selectedCategory = category },
            ) {
              Text(
                text = category.label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color =
                  if (selected) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Symbol Grid (Greek Paired Dual Cards or Compact Grid)
        if (selectedCategory == SymbolCategory.GREEK) {
          LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(
              items = SymbolCatalog.greekPairs,
              key = { "ime_pair_${it.englishTitle}" },
            ) { pair ->
              ImeGreekPairCard(
                pair = pair,
                onTapUpper = { onCommitSymbol(pair.upper) },
                onTapLower = { onCommitSymbol(pair.lower) },
              )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
              Text(
                text = "常用变体 · Variants",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
              )
            }
            items(
              items = SymbolCatalog.greekVariants,
              key = { "ime_var_${it.char}" },
            ) { variant ->
              ImeSymbolKey(item = variant, onClick = { onCommitSymbol(variant) })
            }
          }
        } else if (displayedSymbols.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text =
                when (selectedCategory) {
                  SymbolCategory.RECENT -> "暂无最近输入，点按其他分类里的符号试试"
                  SymbolCategory.CUSTOM -> "可在「拾符」主应用中自定义常用符号或短语"
                  else -> "暂无符号"
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        } else {
          val isWide =
            selectedCategory == SymbolCategory.KAOMOJI ||
              displayedSymbols.any { it.char.length > 3 }
          LazyVerticalGrid(
            columns = GridCells.Fixed(if (isWide) 3 else 7),
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            items(
              items = displayedSymbols,
              key = { "ime_${it.category.id}_${it.char}" },
              span = { item ->
                if (item.char.length > 3 && !isWide) GridItemSpan(2) else GridItemSpan(1)
              },
            ) { item ->
              ImeSymbolKey(item = item, onClick = { onCommitSymbol(item) })
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bottom Keyboard Editing Action Row: Picker | Space | Enter | Backspace
        Row(
          modifier = Modifier.fillMaxWidth().height(38.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ImeActionKey(
            label = "输入法",
            icon = Icons.Rounded.Language,
            onClick = onShowPicker,
            modifier = Modifier.weight(1.1f),
          )
          ImeActionKey(
            label = "空格",
            icon = Icons.Rounded.SpaceBar,
            onClick = onCommitSpace,
            modifier = Modifier.weight(2f),
          )
          ImeActionKey(
            label = "换行",
            icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
            onClick = onCommitEnter,
            modifier = Modifier.weight(1f),
          )
          ImeActionKey(
            label = "退格",
            icon = Icons.AutoMirrored.Rounded.Backspace,
            onClick = onBackspace,
            highlighted = true,
            modifier = Modifier.weight(1.1f),
          )
        }
      }
    }
  }
}

@Composable
private fun ImeSymbolKey(
  item: SymbolItem,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(9.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
    modifier =
      Modifier.height(42.dp)
        .clip(RoundedCornerShape(9.dp))
        .clickable(onClick = onClick)
        .semantics { contentDescription = "${item.name} ${item.englishName} ${item.char}" },
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
      Text(
        text = item.char,
        fontSize = if (item.char.length > 3) 12.sp else 19.sp,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun ImeGreekPairCard(
  pair: GreekLetterPair,
  onTapUpper: () -> Unit,
  onTapLower: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(9.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().height(54.dp),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .clickable(onClick = onTapUpper)
              .semantics { contentDescription = "输入大写 ${pair.englishTitle} ${pair.upper.char}" },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = pair.upper.char,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        VerticalDivider(
          thickness = 0.6.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
          modifier = Modifier.padding(vertical = 5.dp),
        )
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .clickable(onClick = onTapLower)
              .semantics { contentDescription = "输入小写 ${pair.englishTitle} ${pair.lower.char}" },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = pair.lower.char,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
      HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
      )
      Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = pair.englishTitle,
          fontSize = 9.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun ImeActionKey(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  highlighted: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(9.dp),
    color =
      if (highlighted) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxHeight().clip(RoundedCornerShape(9.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint =
          if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(15.dp),
      )
      Spacer(modifier = Modifier.width(3.dp))
      Text(
        text = label,
        fontSize = 11.sp,
        color =
          if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}
