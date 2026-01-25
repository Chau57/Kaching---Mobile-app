package com.chulo.kaching.compose_demo

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Kaching App Theme - Material 3 with Kawaii colors.
 */

private val KachingLightColorScheme = lightColorScheme(
    primary = CoralPink,                      // #FF6B8A
    onPrimary = Color.White,
    primaryContainer = CoralPinkLight,        // #FFB5C5
    onPrimaryContainer = Color(0xFF3E001D),
    
    secondary = Peach,                        // #FFB366
    onSecondary = Color.White,
    secondaryContainer = PeachLight,          // #FFD4A8
    onSecondaryContainer = Color(0xFF2D1600),
    
    tertiary = Mint,                          // #7DD3C0
    onTertiary = Color.White,
    tertiaryContainer = MintLight,            // #B5E8DD
    onTertiaryContainer = Color(0xFF002019),
    
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onError = Color.White,
    onErrorContainer = Color(0xFF410002),
    
    background = BackgroundPrimary,           // #FAFAFA
    onBackground = TextPrimary,               // #2D2D2D
    
    surface = BackgroundCard,                 // #FFFFFF
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF3DDE1),
    onSurfaceVariant = TextSecondary,         // #666666
    
    outline = Color(0xFF847376),
    outlineVariant = Color(0xFFD6C2C5),
    
    inversePrimary = CoralPinkLight,
    inverseSurface = Color(0xFF352F30),
    inverseOnSurface = Color(0xFFFAEEEF),
    
    surfaceTint = CoralPink,
    scrim = Color.Black
)

@Composable
fun KachingComposeTheme(
    darkTheme: Boolean = false, // Force light theme for now
    content: @Composable () -> Unit
) {
    val colorScheme = KachingLightColorScheme
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = BackgroundPrimary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
