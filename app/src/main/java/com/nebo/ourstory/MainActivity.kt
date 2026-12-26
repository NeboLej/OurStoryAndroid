package com.nebo.ourstory

import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import com.nebo.ourstory.Services.BackupService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nebo.ourstory.App.AppStore
import com.nebo.ourstory.Repositories.RepositoryFactory
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Services.LocaleManager
import com.nebo.ourstory.Services.OurStoryTheme
import com.nebo.ourstory.Services.ProvideLanguage
import com.nebo.ourstory.Services.ThemeManager
import com.nebo.ourstory.UI.ScreenBuilder
import com.nebo.ourstory.UI.ScreenType

class MainActivity : ComponentActivity() {
    private val preferences by lazy { getSharedPreferences("OurStory", MODE_PRIVATE) }
    val themeManager by lazy { ThemeManager(preferences) }
    val localeManager by lazy { LocaleManager(preferences) }

    private val appStore by viewModels<AppStore> {
        val context = applicationContext
        val settings = preferences
        viewModelFactory {
            initializer {
                AppStore(RepositoryFactory(DatabaseManager.shared(context)), UserDefaultsManager(settings)) {
                    L10n(LocaleManager(settings).currentLanguage.localizedContext(context).resources)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            if (appStore.isLoaded) LaunchedEffect(appStore) {
                val backups = appStore.backups(filesDir.resolve(BackupService.DIRECTORY))
                lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    try {
                        backups.createIfNeeded()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Log.w("OurStory", "Automatic backup failed", error)
                    }
                }
            }
            val theme = themeManager.currentTheme
            val dark = theme.isDark(isSystemInDarkTheme())
            ProvideLanguage(localeManager.currentLanguage) {
                OurStoryTheme(theme) {
                    Surface {
                        ScreenBuilder(appStore, themeManager, localeManager) { screen ->
                            WindowCompat.getInsetsController(window, window.decorView).apply {
                                isAppearanceLightStatusBars = screen == ScreenType.Home || !dark
                                isAppearanceLightNavigationBars = !dark
                            }
                        }
                    }
                }
            }
        }
    }
}
