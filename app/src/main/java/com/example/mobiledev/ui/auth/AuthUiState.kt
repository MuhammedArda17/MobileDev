package com.example.mobiledev.ui.auth

import androidx.annotation.StringRes
import com.example.mobiledev.data.model.UserRole

/** Toestand van de aanmeldschermen: laden, fout- of infomelding, de rol na het inloggen en de check bij het opstarten. */
data class AuthUiState(
    val isLoading: Boolean = false,
    @StringRes val errorRes: Int? = null,
    @StringRes val infoRes: Int? = null,
    val loggedInRole: UserRole? = null,   // zet navigatie in gang
    val isCheckingSession: Boolean = true // splash tijdens opstart-check
)