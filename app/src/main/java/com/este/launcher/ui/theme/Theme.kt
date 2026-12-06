package com.este.launcher.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.este.launcher.data.LauncherThemeMode

@Immutable
data class LauncherColors(
    val background: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val accent: Color,
    val isLight: Boolean,
    val useTextShadow: Boolean,
)

val LocalLauncherColors = staticCompositionLocalOf {
    LauncherColors(
        background = Color.Black,
        surface = Color(0xFF141416),
        textPrimary = Color(0xFFF4F4F6),
        textSecondary = Color(0xFF8E8E93),
        divider = Color(0xFF262629),
        accent = Color(0xFFFFFFFF),
        isLight = false,
        useTextShadow = false,
    )
}

private val LauncherTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 48.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp,
    ),
)

@Composable
fun MinimalLauncherTheme(
    themeMode: LauncherThemeMode,
    content: @Composable () -> Unit,
) {
    val launcherColors = when (themeMode) {
        LauncherThemeMode.PURE_BLACK -> LauncherColors(
            background = Color(0xFF000000),
            surface = Color(0xFF121214),
            textPrimary = Color(0xFFF4F4F6),
            textSecondary = Color(0xFF8E8E93),
            divider = Color(0xFF242428),
            accent = Color(0xFFFFFFFF),
            isLight = false,
            useTextShadow = false,
        )

        LauncherThemeMode.DARK -> LauncherColors(
            background = Color(0xFF141417),
            surface = Color(0xFF1F1F24),
            textPrimary = Color(0xFFF2F2F7),
            textSecondary = Color(0xFF9A9AA3),
            divider = Color(0xFF2E2E36),
            accent = Color(0xFFFFFFFF),
            isLight = false,
            useTextShadow = false,
        )

        LauncherThemeMode.LIGHT -> LauncherColors(
            background = Color(0xFFFAFAFA),
            surface = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF121214),
            textSecondary = Color(0xFF66666E),
            divider = Color(0xFFE5E5EA),
            accent = Color(0xFF121214),
            isLight = true,
            useTextShadow = false,
        )

        LauncherThemeMode.WALLPAPER -> LauncherColors(
            background = Color(0x4D000000),
            surface = Color(0xE6141417),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFD1D1D6),
            divider = Color(0x44FFFFFF),
            accent = Color(0xFFFFFFFF),
            isLight = false,
            useTextShadow = true,
        )
    }

    val materialScheme = if (launcherColors.isLight) {
        lightColorScheme(
            primary = launcherColors.accent,
            onPrimary = Color.White,
            background = launcherColors.background,
            onBackground = launcherColors.textPrimary,
            surface = launcherColors.surface,
            onSurface = launcherColors.textPrimary,
            surfaceVariant = Color(0xFFF0F0F4),
            onSurfaceVariant = launcherColors.textSecondary,
        )
    } else {
        darkColorScheme(
            primary = launcherColors.accent,
            onPrimary = Color.Black,
            background = launcherColors.background,
            onBackground = launcherColors.textPrimary,
            surface = launcherColors.surface,
            onSurface = launcherColors.textPrimary,
            surfaceVariant = Color(0xFF1E1E22),
            onSurfaceVariant = launcherColors.textSecondary,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = launcherColors.isLight
            insetsController.isAppearanceLightNavigationBars = launcherColors.isLight
        }
    }

    CompositionLocalProvider(LocalLauncherColors provides launcherColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = LauncherTypography,
            content = content,
        )
    }
}
