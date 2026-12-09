package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import com.example.model.OverlaySettings

private val DarkColorScheme =
  darkColorScheme(
    primary = BrightCobalt,
    onPrimary = ObsidianBackground,
    primaryContainer = BrightCobaltContainer,
    onPrimaryContainer = OnBrightCobaltContainer,
    secondary = MutedGrayText,
    onSecondary = ObsidianBackground,
    secondaryContainer = GraphiteElevated,
    onSecondaryContainer = OffWhiteText,
    background = ObsidianBackground,
    onBackground = OffWhiteText,
    surface = GraphiteSurface,
    onSurface = OffWhiteText,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = MutedGrayText,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = CobaltAccent,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = SlateSecondary,
    onSecondary = Color.White,
    secondaryContainer = SoftSurfaceVariant,
    onSecondaryContainer = InkPrimary,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = SlateSecondary,
    outline = HairlineOutline,
    outlineVariant = HairlineOutline,
  )

@Composable
fun MinimalSymbolsTheme(
  overlaySettings: OverlaySettings = OverlaySettings(),
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      overlaySettings.syncThemeWithBadge ->
        buildCustomColorScheme(
          bgColor = Color(overlaySettings.badgeBgColorArgb),
          lineColor = Color(overlaySettings.badgeLineColorArgb),
          darkTheme = darkTheme,
        )
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

private fun buildCustomColorScheme(
  bgColor: Color,
  lineColor: Color,
  darkTheme: Boolean,
): ColorScheme {
  val accentSeed = pickChromaticSeed(bgColor, lineColor)
  val hsl = FloatArray(3)
  ColorUtils.colorToHSL(accentSeed.toArgb(), hsl)

  return if (darkTheme) {
    // Ensure bright legible accent in dark mode
    val primaryHsl = floatArrayOf(hsl[0], hsl[1].coerceAtLeast(0.45f).coerceAtMost(0.92f), 0.66f)
    val primary = Color(ColorUtils.HSLToColor(primaryHsl))
    val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF141518) else Color.White

    val containerHsl = floatArrayOf(hsl[0], hsl[1].coerceAtMost(0.55f), 0.24f)
    val primaryContainer = Color(ColorUtils.HSLToColor(containerHsl))
    val onPrimaryContainer = lerp(primary, Color.White, 0.72f)

    val tintedBg = lerp(ObsidianBackground, accentSeed, 0.04f)
    val tintedSurface = lerp(GraphiteSurface, accentSeed, 0.05f)
    val tintedSurfaceVariant = lerp(GraphiteElevated, accentSeed, 0.07f)
    val tintedOutline = lerp(DarkOutline, accentSeed, 0.16f)

    darkColorScheme(
      primary = primary,
      onPrimary = onPrimary,
      primaryContainer = primaryContainer,
      onPrimaryContainer = onPrimaryContainer,
      secondary = MutedGrayText,
      onSecondary = ObsidianBackground,
      secondaryContainer = tintedSurfaceVariant,
      onSecondaryContainer = OffWhiteText,
      background = tintedBg,
      onBackground = OffWhiteText,
      surface = tintedSurface,
      onSurface = OffWhiteText,
      surfaceVariant = tintedSurfaceVariant,
      onSurfaceVariant = MutedGrayText,
      outline = tintedOutline,
      outlineVariant = tintedOutline,
    )
  } else {
    // Ensure rich accessible accent in light mode (avoid overly pale yellow/white primary text)
    val targetLightness =
      when {
        hsl[1] < 0.12f -> 0.26f // near-neutral ink
        hsl[0] in 38f..68f -> 0.38f // amber/yellow darkened to rich bronze-amber for text contrast
        else -> hsl[2].coerceIn(0.32f, 0.44f)
      }
    val primaryHsl = floatArrayOf(hsl[0], hsl[1].coerceAtMost(0.88f), targetLightness)
    val primary = Color(ColorUtils.HSLToColor(primaryHsl))
    val onPrimary = if (primary.luminance() > 0.55f) Color(0xFF141518) else Color.White

    val containerHsl = floatArrayOf(hsl[0], hsl[1].coerceAtMost(0.75f), 0.90f)
    val primaryContainer = Color(ColorUtils.HSLToColor(containerHsl))
    val onPrimaryContainer =
      Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1].coerceAtMost(0.85f), 0.20f)))

    val tintedBg = lerp(PaperBackground, accentSeed, 0.035f)
    val tintedSurface = Color.White
    val tintedSurfaceVariant = lerp(SoftSurfaceVariant, accentSeed, 0.06f)
    val tintedOutline = lerp(HairlineOutline, accentSeed, 0.14f)

    lightColorScheme(
      primary = primary,
      onPrimary = onPrimary,
      primaryContainer = primaryContainer,
      onPrimaryContainer = onPrimaryContainer,
      secondary = SlateSecondary,
      onSecondary = Color.White,
      secondaryContainer = tintedSurfaceVariant,
      onSecondaryContainer = InkPrimary,
      background = tintedBg,
      onBackground = InkPrimary,
      surface = tintedSurface,
      onSurface = InkPrimary,
      surfaceVariant = tintedSurfaceVariant,
      onSurfaceVariant = SlateSecondary,
      outline = tintedOutline,
      outlineVariant = tintedOutline,
    )
  }
}

private fun pickChromaticSeed(bgColor: Color, lineColor: Color): Color {
  val bgHsl = FloatArray(3)
  val lineHsl = FloatArray(3)
  ColorUtils.colorToHSL(bgColor.toArgb(), bgHsl)
  ColorUtils.colorToHSL(lineColor.toArgb(), lineHsl)
  // Pick whichever color has higher chromaticity & isn't near pure black/white
  val bgScore = bgHsl[1] * (1f - kotlin.math.abs(bgHsl[2] - 0.5f))
  val lineScore = lineHsl[1] * (1f - kotlin.math.abs(lineHsl[2] - 0.5f))
  return if (lineScore > bgScore + 0.08f) lineColor else bgColor
}
