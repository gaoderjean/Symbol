package com.example.model

enum class SymbolCategory(val id: String, val label: String) {
  ALL("all", "全部"),
  RECENT("recent", "常用"),
  FAVORITES("favorites", "收藏"),
  PUNCTUATION("punctuation", "标点"),
  GREEK("greek", "希腊"),
  ARROWS("arrows", "箭头"),
  MATH("math", "数学"),
  NUMBERS("numbers", "序号"),
  CURRENCY("currency", "货币单位"),
  SHAPES("shapes", "星标几何"),
  BOX_DECOR("box_decor", "框线图案"),
  PHONETIC("phonetic", "拼音音标"),
  KAOMOJI("kaomoji", "颜文字"),
  CUSTOM("custom", "自定义"),
}

data class SymbolItem(
  val char: String,
  val name: String,
  val keywords: String,
  val category: SymbolCategory,
  val englishName: String = "",
  val isCustom: Boolean = false,
) {
  val unicodeLabel: String
    get() =
      char
        .codePoints()
        .toArray()
        .joinToString(" ") { cp -> "U+" + cp.toString(16).uppercase().padStart(4, '0') }
}

data class GreekLetterPair(
  val englishTitle: String,
  val chineseTitle: String,
  val upper: SymbolItem,
  val lower: SymbolItem,
)

enum class DockEdgePreference(val id: String, val label: String) {
  NEAREST("nearest", "自动贴近"),
  LEFT("left", "靠左边缘"),
  RIGHT("right", "靠右边缘"),
}

enum class HandleSizeOption(
  val id: String,
  val label: String,
  val bubbleDp: Int,
  val tabWidthDp: Int,
  val tabHeightDp: Int,
) {
  COMPACT("compact", "小巧", 40, 14, 48),
  STANDARD("standard", "标准", 46, 18, 56),
  COMFORT("comfort", "舒适", 52, 22, 64),
}

enum class TapBehaviorOption(val id: String, val label: String) {
  INSTANT_COPY("instant", "单击即复制"),
  COMPOSER("composer", "加入拼接栏"),
}

data class ThemePalettePreset(
  val id: String,
  val name: String,
  val bgColorArgb: Long,
  val lineColorArgb: Long,
)

object ThemePalettePresets {
  val all: List<ThemePalettePreset> =
    listOf(
      ThemePalettePreset("amber_ink", "琥珀玄墨", 0xFFF59E0BL, 0xFF18181BL),
      ThemePalettePreset("cinnabar_gold", "朱砂赤金", 0xFFD9381EL, 0xFFFFF7E6L),
      ThemePalettePreset("cobalt_gold", "钴蓝耀金", 0xFF1D4ED8L, 0xFFFFE26AL),
      ThemePalettePreset("emerald_gold", "翠玉流金", 0xFF059669L, 0xFFFEF08AL),
      ThemePalettePreset("paper_ink", "宣纸墨韵", 0xFFF3EFE6L, 0xFF1E293BL),
      ThemePalettePreset("obsidian_gold", "松烟夜金", 0xFF1C2026L, 0xFFFBBF24L),
    )

  fun findById(id: String): ThemePalettePreset? = all.find { it.id == id }
}

data class OverlaySettings(
  val autoDockEnabled: Boolean = true,
  val autoDockDelayMs: Long = 2200L,
  val edgeOpacity: Float = 0.45f,
  val handleSize: HandleSizeOption = HandleSizeOption.STANDARD,
  val autoCollapseAfterCopy: Boolean = true,
  val collapseOnOutsideTouch: Boolean = true,
  val dockEdgePreference: DockEdgePreference = DockEdgePreference.NEAREST,
  val tapBehavior: TapBehaviorOption = TapBehaviorOption.INSTANT_COPY,
  val hapticFeedbackEnabled: Boolean = true,
  val lastSavedEdgeIsRight: Boolean = true,
  val lastSavedYFraction: Float = 0.42f,
  val palettePresetId: String = "amber_ink",
  val badgeBgColorArgb: Long = 0xFFF59E0BL,
  val badgeLineColorArgb: Long = 0xFF18181BL,
  val syncThemeWithBadge: Boolean = true,
)
