package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RoyalEmpireColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianBlack,
    primaryContainer = DeepGold,
    onPrimaryContainer = ChampagneWhite,
    secondary = BrightGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = ChampagneWhite,
    tertiary = PureWhite,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = ChampagneWhite,
    surface = RichCarbon,
    onSurface = ChampagneWhite,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = SoftSilver,
    outline = GlassGoldBorder,
    outlineVariant = ElevatedSlate,
    error = CrimsonAlert,
    onError = PureWhite,
)

private val RoyalShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun SheruEmpireTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RoyalEmpireColorScheme,
        typography = Typography,
        shapes = RoyalShapes,
        content = content,
    )
}
