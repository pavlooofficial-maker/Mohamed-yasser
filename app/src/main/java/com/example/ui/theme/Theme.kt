package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.model.Competition

private val DarkColorScheme = darkColorScheme(
    primary = TurfEmerald,
    onPrimary = OnTurfEmerald,
    primaryContainer = TurfEmeraldContainer,
    onPrimaryContainer = OnTurfEmeraldContainer,
    secondary = FloodlightGold,
    onSecondary = OnFloodlightGold,
    secondaryContainer = FloodlightGoldContainer,
    onSecondaryContainer = OnFloodlightGoldContainer,
    tertiary = SkyBroadcast,
    onTertiary = OnSkyBroadcast,
    tertiaryContainer = SkyBroadcastContainer,
    onTertiaryContainer = OnSkyBroadcastContainer,
    error = LiveCrimson,
    onError = OnLiveCrimson,
    errorContainer = LiveCrimsonContainer,
    onErrorContainer = OnLiveCrimsonContainer,
    background = PitchObsidian,
    onBackground = InkWhite,
    surface = StadiumSurface,
    onSurface = InkWhite,
    surfaceVariant = FloodlitCard,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = StadiumSurface,
    surfaceContainer = FloodlitCard,
    surfaceContainerHigh = FloodlitCardHigh,
    outline = TouchlineBorder,
    outlineVariant = TouchlineBorder.copy(alpha = 0.6f),
)

private val LightColorScheme = lightColorScheme(
    primary = DaylightTurf,
    onPrimary = Color.White,
    primaryContainer = DaylightTurfContainer,
    onPrimaryContainer = OnDaylightTurfContainer,
    secondary = DaylightGold,
    onSecondary = Color.White,
    secondaryContainer = DaylightGoldContainer,
    onSecondaryContainer = OnDaylightGoldContainer,
    tertiary = Color(0xFF006783),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFBDE9FF),
    onTertiaryContainer = Color(0xFF001F2A),
    error = Color(0xFFD12237),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF410008),
    background = DaylightPaper,
    onBackground = DaylightInk,
    surface = DaylightSurface,
    onSurface = DaylightInk,
    surfaceVariant = DaylightCard,
    onSurfaceVariant = DaylightMuted,
    surfaceContainerLow = DaylightSurface,
    surfaceContainer = DaylightCard,
    surfaceContainerHigh = DaylightCardHigh,
    outline = DaylightBorder,
    outlineVariant = DaylightBorder.copy(alpha = 0.7f),
)

val PitchlineShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PitchlineTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = PitchlineShapes,
        content = content,
    )
}

@Composable
fun CompetitionTheme(
    competition: Competition,
    content: @Composable () -> Unit,
) {
    val primary = Color(competition.primaryHex)
    val secondary = Color(competition.secondaryHex)
    val bg = Color(competition.heroBottomHex)
    val surface = Color(competition.surfaceHex)
    val card = Color(
        red = ((surface.red * 0.85f) + 0.06f).coerceIn(0f, 1f),
        green = ((surface.green * 0.85f) + 0.06f).coerceIn(0f, 1f),
        blue = ((surface.blue * 0.85f) + 0.06f).coerceIn(0f, 1f),
        alpha = 1f,
    )
    val cardHigh = Color(
        red = ((surface.red * 0.85f) + 0.11f).coerceIn(0f, 1f),
        green = ((surface.green * 0.85f) + 0.11f).coerceIn(0f, 1f),
        blue = ((surface.blue * 0.85f) + 0.11f).coerceIn(0f, 1f),
        alpha = 1f,
    )
    val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF0A0F14) else Color.White
    val onSecondary = if (secondary.luminance() > 0.45f) Color(0xFF0A0F14) else Color.White

    val customScheme = darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.22f),
        onPrimaryContainer = Color.White,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondary.copy(alpha = 0.2f),
        onSecondaryContainer = Color.White,
        tertiary = secondary,
        onTertiary = onSecondary,
        background = bg,
        onBackground = InkWhite,
        surface = surface,
        onSurface = InkWhite,
        surfaceVariant = card,
        onSurfaceVariant = SlateMuted,
        surfaceContainerLow = surface,
        surfaceContainer = card,
        surfaceContainerHigh = cardHigh,
        outline = primary.copy(alpha = 0.35f),
        outlineVariant = primary.copy(alpha = 0.18f),
        error = LiveCrimson,
        onError = OnLiveCrimson,
        errorContainer = LiveCrimsonContainer,
        onErrorContainer = OnLiveCrimsonContainer,
    )

    MaterialTheme(
        colorScheme = customScheme,
        typography = AppTypography,
        shapes = PitchlineShapes,
        content = content,
    )
}
