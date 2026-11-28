package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = MintPrimary,
  onPrimary = MintOnPrimary,
  primaryContainer = MintPrimaryContainer,
  onPrimaryContainer = MintOnPrimaryContainer,
  secondary = EmeraldSecondary,
  onSecondary = EmeraldOnSecondary,
  secondaryContainer = EmeraldSecondaryContainer,
  onSecondaryContainer = EmeraldOnSecondaryContainer,
  tertiary = DanaTertiary,
  onTertiary = DanaOnTertiary,
  tertiaryContainer = DanaTertiaryContainer,
  onTertiaryContainer = DanaOnTertiaryContainer,
  error = CoralError,
  onError = CoralOnError,
  errorContainer = CoralErrorContainer,
  onErrorContainer = CoralOnErrorContainer,
  background = LightBackground,
  onBackground = LightOnBackground,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkMintPrimary,
  onPrimary = DarkMintOnPrimary,
  primaryContainer = DarkMintPrimaryContainer,
  onPrimaryContainer = DarkMintOnPrimaryContainer,
  secondary = DarkEmeraldSecondary,
  onSecondary = DarkEmeraldOnSecondary,
  secondaryContainer = DarkEmeraldSecondaryContainer,
  onSecondaryContainer = DarkEmeraldOnSecondaryContainer,
  tertiary = DarkDanaTertiary,
  onTertiary = DarkDanaOnTertiary,
  tertiaryContainer = DarkDanaTertiaryContainer,
  onTertiaryContainer = DarkDanaOnTertiaryContainer,
  error = DarkCoralError,
  onError = DarkCoralOnError,
  errorContainer = DarkCoralErrorContainer,
  onErrorContainer = DarkCoralOnErrorContainer,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
)

private val KosKuShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KosKuTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = KosKuTypography,
    shapes = KosKuShapes,
    content = content,
  )
}
