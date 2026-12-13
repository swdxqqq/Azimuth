package com.example.azimuth_mobile.presentation.theme

import android.os.Build
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

internal const val ThemeTransitionDurationMillis = 220

private val LightColorScheme = lightColorScheme(
    background = LightBackground,
    surface = LightCard,
    primary = LightAccent,
    onPrimary = LightText,
    onBackground = LightText,
    onSurface = LightText,
    secondary = LightSecondary,
    outline = LightBorder
)

private val DarkColorScheme = darkColorScheme(
    background = DarkBackground,
    surface = DarkCard,
    primary = DarkAccent,
    onPrimary = DarkText,
    onBackground = DarkText,
    onSurface = DarkText,
    secondary = DarkSecondary,
    outline = DarkBorder
)

/**
 * Применяет тему Azimuth: цветовую схему (динамическую или собственную) с анимацией
 * перехода между светлым и тёмным режимом и типографику приложения.
 */
@Composable
fun AzimuthmobileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorTransition = updateTransition(targetState = darkTheme, label = "theme-colors")
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> {
            val targetScheme = if (darkTheme) DarkColorScheme else LightColorScheme
            targetScheme.copy(
                background = colorTransition.animateThemeColor(
                    LightColorScheme.background,
                    DarkColorScheme.background,
                    "background"
                ),
                onBackground = colorTransition.animateThemeColor(
                    LightColorScheme.onBackground,
                    DarkColorScheme.onBackground,
                    "on-background"
                ),
                surface = colorTransition.animateThemeColor(
                    LightColorScheme.surface,
                    DarkColorScheme.surface,
                    "surface"
                ),
                onSurface = colorTransition.animateThemeColor(
                    LightColorScheme.onSurface,
                    DarkColorScheme.onSurface,
                    "on-surface"
                ),
                surfaceVariant = colorTransition.animateThemeColor(
                    LightColorScheme.surfaceVariant,
                    DarkColorScheme.surfaceVariant,
                    "surface-variant"
                ),
                onSurfaceVariant = colorTransition.animateThemeColor(
                    LightColorScheme.onSurfaceVariant,
                    DarkColorScheme.onSurfaceVariant,
                    "on-surface-variant"
                ),
                primary = colorTransition.animateThemeColor(
                    LightColorScheme.primary,
                    DarkColorScheme.primary,
                    "primary"
                ),
                onPrimary = colorTransition.animateThemeColor(
                    LightColorScheme.onPrimary,
                    DarkColorScheme.onPrimary,
                    "on-primary"
                ),
                secondary = colorTransition.animateThemeColor(
                    LightColorScheme.secondary,
                    DarkColorScheme.secondary,
                    "secondary"
                ),
                outline = colorTransition.animateThemeColor(
                    LightColorScheme.outline,
                    DarkColorScheme.outline,
                    "outline"
                ),
                outlineVariant = colorTransition.animateThemeColor(
                    LightColorScheme.outlineVariant,
                    DarkColorScheme.outlineVariant,
                    "outline-variant"
                ),
                error = colorTransition.animateThemeColor(
                    LightColorScheme.error,
                    DarkColorScheme.error,
                    "error"
                ),
                onError = colorTransition.animateThemeColor(
                    LightColorScheme.onError,
                    DarkColorScheme.onError,
                    "on-error"
                )
            )
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AzimuthTypography,
        content = content
    )
}

@Composable
private fun Transition<Boolean>.animateThemeColor(
    lightColor: Color,
    darkColor: Color,
    label: String
): Color = animateColor(
    transitionSpec = {
        tween(
            durationMillis = ThemeTransitionDurationMillis,
            easing = FastOutSlowInEasing
        )
    },
    label = label
) { isDark ->
    if (isDark) darkColor else lightColor
}.value
