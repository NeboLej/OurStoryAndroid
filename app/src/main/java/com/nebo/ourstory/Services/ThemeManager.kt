package com.nebo.ourstory.Services

import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.nebo.ourstory.Extensions.OurStoryColors
import com.nebo.ourstory.Resources.Font.ourStoryTypography
import com.nebo.ourstory.Resources.Localization.L10n

enum class AppTheme {
    Dark, Light, System;

    fun title(strings: L10n) = when (this) {
        Dark -> strings.themeDark
        Light -> strings.themeLight
        System -> strings.themeSystem
    }

    fun isDark(systemDark: Boolean) = when (this) {
        Dark -> true
        Light -> false
        System -> systemDark
    }
}

class ThemeManager(private val preferences: SharedPreferences) {
    private var theme by mutableStateOf(
        AppTheme.entries.find { it.name.lowercase() == preferences.getString("appTheme", null) }
            ?: AppTheme.Dark
    )
    var currentTheme: AppTheme
        get() = theme
        set(value) {
            theme = value
            preferences.edit().putString("appTheme", value.name.lowercase()).apply()
        }
}

val LocalColors = staticCompositionLocalOf { OurStoryColors(dark = true) }

@Composable
fun OurStoryTheme(theme: AppTheme, content: @Composable () -> Unit) {
    val dark = theme.isDark(isSystemInDarkTheme())
    val palette = remember(dark) { OurStoryColors(dark) }
    val scheme = remember(palette) {
        val base = if (dark) darkColorScheme() else lightColorScheme()
        with(palette) {
            base.copy(
                primary = myPrimatyMulticolor,
                onPrimary = backgroundFill,
                primaryContainer = myPrimaryColor,
                onPrimaryContainer = titleDarkColor,
                secondary = myAccentColor1,
                onSecondary = titleDarkColor,
                tertiary = myAccentColor2,
                onTertiary = titleDarkColor,
                background = backgroundFill,
                onBackground = textMulticolor,
                surface = backgroundFill,
                onSurface = textMulticolor,
                surfaceTint = myPrimatyMulticolor
            )
        }
    }
    CompositionLocalProvider(LocalColors provides palette) {
        MaterialTheme(colorScheme = scheme, typography = ourStoryTypography, content = content)
    }
}
