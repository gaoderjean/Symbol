package com.example

import com.example.data.SymbolCatalog
import com.example.model.ThemePalettePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun catalog_hasUniqueCategoryCharKeys() {
    val keys = SymbolCatalog.builtInSymbols.map { "${it.category.id}_${it.char}" }
    assertEquals(keys.size, keys.toSet().size)
  }

  @Test
  fun catalog_allSymbolsHaveEnglishName() {
    assertTrue(SymbolCatalog.builtInSymbols.all { it.englishName.isNotBlank() })
  }

  @Test
  fun catalog_containsAllGreekLettersUppercaseAndLowercase() {
    val chars = SymbolCatalog.builtInSymbols.map { it.char }.toSet()
    val upperGreek = "ΑΒΓΔΕΖΗΘΙΚΛΜΝΞΟΠΡΣΤΥΦΧΨΩ".map { it.toString() }
    val lowerGreek = "αβγδεζηθικλμνξοπρσςτυφχψω".map { it.toString() }
    assertTrue(chars.containsAll(upperGreek))
    assertTrue(chars.containsAll(lowerGreek))
    assertEquals(24, SymbolCatalog.greekPairs.size)
  }

  @Test
  fun catalog_containsAllRomanNumeralsUppercaseAndLowercase() {
    val chars = SymbolCatalog.builtInSymbols.map { it.char }.toSet()
    val upperRoman = "ⅠⅡⅢⅣⅤⅥⅦⅧⅨⅩⅪⅫⅬⅭⅮⅯ".map { it.toString() }
    val lowerRoman = "ⅰⅱⅲⅳⅴⅵⅶⅷⅸⅹⅺⅻⅼⅽⅾⅿ".map { it.toString() }
    assertTrue(chars.containsAll(upperRoman))
    assertTrue(chars.containsAll(lowerRoman))
  }

  @Test
  fun themePalettePresets_areDistinctAndValid() {
    val presets = ThemePalettePresets.all
    assertTrue(presets.size >= 6)
    assertEquals(presets.size, presets.map { it.id }.toSet().size)
    presets.forEach { preset ->
      assertTrue(preset.name.isNotBlank())
      assertNotEquals(preset.bgColorArgb, preset.lineColorArgb)
    }
  }
}
