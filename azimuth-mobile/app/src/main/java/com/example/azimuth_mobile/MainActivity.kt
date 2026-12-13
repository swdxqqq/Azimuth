package com.example.azimuth_mobile

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.azimuth_mobile.domain.model.AppTheme
import com.example.azimuth_mobile.presentation.navigation.AzimuthNavigation
import com.example.azimuth_mobile.presentation.settings.AppSettingsViewModel
import com.example.azimuth_mobile.presentation.theme.AzimuthmobileTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Точка входа приложения: применяет сохранённые язык и тему и показывает навигацию Azimuth.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: AppSettingsViewModel = hiltViewModel()
            val settings by settingsViewModel.settings.collectAsState()
            LaunchedEffect(settings?.language) {
                settings?.language?.let { language ->
                    val localeTags = language.languageTag
                    if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != localeTags) {
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(localeTags)
                        )
                    }
                }
            }
            val selectedTheme = settings?.theme ?: AppTheme.SYSTEM
            AzimuthmobileTheme(
                darkTheme = when (selectedTheme) {
                    AppTheme.SYSTEM -> isSystemInDarkTheme()
                    AppTheme.LIGHT -> false
                    AppTheme.DARK -> true
                },
                dynamicColor = false
            ) {
                AzimuthNavigation()
            }
        }
    }
}
