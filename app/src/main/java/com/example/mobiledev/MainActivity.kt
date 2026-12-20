package com.example.mobiledev

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobiledev.data.local.ThemePreferences
import com.example.mobiledev.data.local.isDark
import com.example.mobiledev.ui.auth.AuthViewModel
import com.example.mobiledev.ui.map.OsmConfig
import com.example.mobiledev.ui.navigation.AppNavigation
import com.example.mobiledev.ui.theme.MobiledevTheme

/** Enige activity van de app. Stelt kaart en thema in en toont AppNavigation; elk scherm is een Compose-scherm. */
class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OsmConfig.init(this) // week 2: OSMDroid instellen (User-Agent + cache)
        ThemePreferences.init(this) // G4: gekozen thema inlezen VOOR het eerste scherm
        setContent {
            val themeMode by ThemePreferences.mode.collectAsStateWithLifecycle()
            MobiledevTheme(darkTheme = themeMode.isDark(isSystemInDarkTheme())) {
                AppNavigation(authViewModel)
            }
        }
    }
}