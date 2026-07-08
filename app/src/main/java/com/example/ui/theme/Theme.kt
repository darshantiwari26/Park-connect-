package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaPrimaryDark,
    onPrimary = OnTerracottaPrimaryDark,
    primaryContainer = DeepRustPrimaryContainerDark,
    onPrimaryContainer = PeachOnPrimaryContainerDark,
    secondary = TaupeSecondaryDark,
    onSecondary = OnTaupeSecondaryDark,
    secondaryContainer = CocoaSecondaryContainerDark,
    onSecondaryContainer = SoftPeachOnSecondaryContainerDark,
    background = DarkCocoaBackground,
    onBackground = CreamOnBackgroundDark,
    surface = SoftCocoaSurface,
    onSurface = CreamOnBackgroundDark,
    surfaceVariant = CocoaSecondaryContainerDark,
    onSurfaceVariant = TaupeSecondaryDark,
    outline = OutlineClayBorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracottaPrimary,
    primaryContainer = PeachPrimaryContainer,
    onPrimaryContainer = DeepBrownOnPrimaryContainer,
    secondary = TaupeSecondary,
    onSecondary = OnTaupeSecondary,
    secondaryContainer = SoftPeachSecondaryContainer,
    onSecondaryContainer = CharcoalOnSecondaryContainer,
    background = ClayBackground,
    onBackground = CharcoalOnBackground,
    surface = PlainWhiteSurface,
    onSurface = CharcoalOnBackground,
    surfaceVariant = SoftPeachSecondaryContainer,
    onSurfaceVariant = TaupeSecondary,
    outline = OutlineClayBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // Disable dynamic colors to enforce the specific Natural Tones theme
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
