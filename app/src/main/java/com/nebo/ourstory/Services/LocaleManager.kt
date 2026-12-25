package com.nebo.ourstory.Services

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.nebo.ourstory.Resources.Localization.L10n
import java.util.Locale

enum class AppLanguage(val code: String, val title: String) {
    Russian("ru", "Русский"),
    English("en", "English"),
    Spanish("es", "Español");

    val locale: Locale = Locale.forLanguageTag(code)

    fun localizedContext(context: Context): Context {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration)
    }
}

class LocaleManager(private val preferences: SharedPreferences) {
    private var language by mutableStateOf(
        AppLanguage.entries.find { it.code == preferences.getString("appLanguage", null) }
            ?: AppLanguage.Russian
    )
    var currentLanguage: AppLanguage
        get() = language
        set(value) {
            language = value
            preferences.edit().putString("appLanguage", value.code).apply()
        }
}

val LocalL10n = staticCompositionLocalOf<L10n> { error("Missing OurStory localization") }

@Composable
fun ProvideLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val localized = remember(context, configuration, language) { language.localizedContext(context) }
    val strings = remember(localized) { L10n(localized.resources) }
    CompositionLocalProvider(
        LocalResources provides localized.resources,
        LocalConfiguration provides localized.resources.configuration,
        LocalL10n provides strings,
        content = content
    )
}
