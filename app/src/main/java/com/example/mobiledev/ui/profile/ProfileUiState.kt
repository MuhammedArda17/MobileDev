package com.example.mobiledev.ui.profile

import androidx.annotation.StringRes
import com.example.mobiledev.data.local.ThemeMode

/** Alles wat het scherm "Profiel" toont. */
data class ProfileUiState(
    val isLoading: Boolean = true,          // profiel aan het laden
    val name: String = "",
    val email: String = "",
    @StringRes val roleRes: Int? = null,    // "Klant" of "Handelaar"
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    @StringRes val errorRes: Int? = null
)
