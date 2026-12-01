package io.github.xpertsavenue.ridevault.app

import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Xprts-Ave-Farbschema (Material 3), Werte aus dem Design System "XpertsAvenue" (tokens.json). */

/** Exaktes Logo-Grün; nur für Logo/Icon, nicht für Bedienelemente (dafür gibt es primary). */
val XaBrandGreen = Color(0xFF016E53)

/** Standard-Akzentfarbe der App; entspricht dem Xprts-Ave-Schema. */
const val XaSeedColor: Int = 0xFF016E53.toInt()

val XaLightColors = lightColorScheme(
    primary = Color(0xFF006C51), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9DF4D1), onPrimaryContainer = Color(0xFF00513C),
    secondary = Color(0xFF466558), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC8EADA), onSecondaryContainer = Color(0xFF2E4D41),
    tertiary = Color(0xFF785900), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDF9D), onTertiaryContainer = Color(0xFF5B4300),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF6FAF6), onBackground = Color(0xFF181D1A),
    surface = Color(0xFFF6FAF6), onSurface = Color(0xFF181D1A), onSurfaceVariant = Color(0xFF3E4944),
    surfaceVariant = Color(0xFFDFE3DF),
    surfaceDim = Color(0xFFD7DBD7), surfaceBright = Color(0xFFF6FAF6),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF1F5F0),
    surfaceContainer = Color(0xFFEBEFEB), surfaceContainerHigh = Color(0xFFE5E9E5),
    surfaceContainerHighest = Color(0xFFDFE3DF),
    outline = Color(0xFF6E7A74), outlineVariant = Color(0xFFBEC9C2),
    inverseSurface = Color(0xFF2D312F), inverseOnSurface = Color(0xFFEEF2ED), inversePrimary = Color(0xFF81D7B6),
    scrim = Color(0xFF000000),
)

val XaDarkColors = darkColorScheme(
    primary = Color(0xFF81D7B6), onPrimary = Color(0xFF003829),
    primaryContainer = Color(0xFF00513C), onPrimaryContainer = Color(0xFF9DF4D1),
    secondary = Color(0xFFACCEBE), onSecondary = Color(0xFF17362B),
    secondaryContainer = Color(0xFF2E4D41), onSecondaryContainer = Color(0xFFC8EADA),
    tertiary = Color(0xFFF2BF48), onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = Color(0xFF5B4300), onTertiaryContainer = Color(0xFFFFDF9D),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101412), onBackground = Color(0xFFDFE3DF),
    surface = Color(0xFF101412), onSurface = Color(0xFFDFE3DF), onSurfaceVariant = Color(0xFFBEC9C2),
    surfaceVariant = Color(0xFF313633),
    surfaceDim = Color(0xFF101412), surfaceBright = Color(0xFF363A38),
    surfaceContainerLowest = Color(0xFF0B0F0D), surfaceContainerLow = Color(0xFF181D1A),
    surfaceContainer = Color(0xFF1C211E), surfaceContainerHigh = Color(0xFF262B28),
    surfaceContainerHighest = Color(0xFF313633),
    outline = Color(0xFF88938D), outlineVariant = Color(0xFF3E4944),
    inverseSurface = Color(0xFFDFE3DF), inverseOnSurface = Color(0xFF2D312F), inversePrimary = Color(0xFF006C51),
    scrim = Color(0xFF000000),
)

/** Formen laut Design System: Chips 8, Cards 12, FAB 16, Dialoge/Sheets 28 dp. */
val XaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
