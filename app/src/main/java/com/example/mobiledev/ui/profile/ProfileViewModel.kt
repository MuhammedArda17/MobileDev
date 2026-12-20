package com.example.mobiledev.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobiledev.R
import com.example.mobiledev.data.local.ThemeMode
import com.example.mobiledev.data.local.ThemePreferences
import com.example.mobiledev.data.model.UserRole
import com.example.mobiledev.data.repository.AuthError
import com.example.mobiledev.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel voor het profiel: gegevens van de gebruiker + het gekozen thema (G4). */
class ProfileViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState(themeMode = ThemePreferences.mode.value))
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        observeTheme()
        loadProfile()
    }

    /** Het gekozen thema volgen, zodat de keuze in het scherm altijd klopt. */
    private fun observeTheme() {
        viewModelScope.launch {
            ThemePreferences.mode.collect { mode ->
                _state.update { it.copy(themeMode = mode) }
            }
        }
    }

    /** Haalt naam, e-mail en rol van de ingelogde gebruiker op en zet ze in de toestand. */
    private fun loadProfile() {
        viewModelScope.launch {
            try {
                val user = repo.getCurrentUser()
                _state.update {
                    it.copy(
                        isLoading = false,
                        name = user?.name.orEmpty(),
                        email = user?.email.orEmpty(),
                        roleRes = when (UserRole.fromValue(user?.role)) {
                            UserRole.CUSTOMER -> R.string.role_customer
                            UserRole.MERCHANT -> R.string.role_merchant
                            null -> null
                        }
                    )
                }
            } catch (e: AuthError) {
                val message = if (e == AuthError.Network) R.string.error_no_internet else R.string.error_unknown
                _state.update { it.copy(isLoading = false, errorRes = message) }
            }
        }
    }

    /** De gebruiker koos licht, donker of "zoals het toestel". */
    fun onThemeSelected(mode: ThemeMode) = ThemePreferences.set(mode)
}
