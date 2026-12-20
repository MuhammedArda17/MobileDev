package com.example.mobiledev.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobiledev.R
import com.example.mobiledev.data.model.UserRole
import com.example.mobiledev.data.repository.AuthError
import com.example.mobiledev.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel voor inloggen, registreren, wachtwoord herstellen en uitloggen. Controleert eerst de invoer en roept daarna de AuthRepository aan. */
class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        checkSession()
    }

    /** Bij het opstarten: is er al iemand ingelogd? Dan gaat de app meteen naar het juiste startscherm. */
    private fun checkSession() = viewModelScope.launch {
        try {
            val role = repo.getCurrentRole()
            _state.update { it.copy(loggedInRole = role, isCheckingSession = false) }
        } catch (e: AuthError) {
            // bv. geen internet bij opstart: toon loginscherm
            _state.update { it.copy(isCheckingSession = false) }
        }
    }

    /** Inloggen, na controle van het e-mailadres en het wachtwoord. */
    fun login(email: String, password: String) {
        if (!validateEmail(email)) return
        if (password.isBlank()) return setError(R.string.error_password_empty)

        launchAuth { repo.login(email.trim(), password) }
    }

    /** Registreren, na controle van naam, e-mailadres en wachtwoord (minstens 6 tekens). */
    fun register(name: String, email: String, password: String, role: UserRole) {
        if (name.isBlank()) return setError(R.string.error_name_empty)
        if (!validateEmail(email)) return
        if (password.length < 6) return setError(R.string.error_password_short)

        launchAuth { repo.register(name.trim(), email.trim(), password, role) }
    }

    /** Stuurt een mail om het wachtwoord te herstellen, na controle van het e-mailadres. */
    fun resetPassword(email: String) {
        if (!validateEmail(email)) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorRes = null, infoRes = null) }
            try {
                repo.sendPasswordReset(email.trim())
                _state.update { it.copy(isLoading = false, infoRes = R.string.info_reset_sent) }
            } catch (e: AuthError) {
                _state.update { it.copy(isLoading = false, errorRes = e.toStringRes()) }
            }
        }
    }

    /** Uitloggen en de toestand leegmaken. */
    fun logout() {
        repo.logout()
        _state.update { AuthUiState(isCheckingSession = false) }
    }

    /** Verwijdert de fout- en infomelding van het scherm. */
    fun clearMessages() = _state.update { it.copy(errorRes = null, infoRes = null) }

    /** Gemeenschappelijk deel van inloggen en registreren: laadindicator aan, uitvoeren, daarna de rol of een fout in de toestand zetten. */
    private fun launchAuth(block: suspend () -> UserRole) = viewModelScope.launch {
        _state.update { it.copy(isLoading = true, errorRes = null) }
        try {
            val role = block()
            _state.update { it.copy(isLoading = false, loggedInRole = role) }
        } catch (e: AuthError) {
            _state.update { it.copy(isLoading = false, errorRes = e.toStringRes()) }
        }
    }

    /** Is het e-mailadres geldig? Zo niet, dan komt er een foutmelding in de toestand. */
    private fun validateEmail(email: String): Boolean {
        val ok = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
        if (!ok) setError(R.string.error_email_invalid)
        return ok
    }

    /** Zet een foutmelding in de toestand. */
    private fun setError(res: Int) = _state.update { it.copy(errorRes = res) }

    /** Zet een AuthError om naar de tekst die de gebruiker ziet. */
    private fun AuthError.toStringRes(): Int = when (this) {
        AuthError.InvalidCredentials -> R.string.error_invalid_credentials
        AuthError.EmailInUse -> R.string.error_email_in_use
        AuthError.WeakPassword -> R.string.error_password_short
        AuthError.Network -> R.string.error_no_internet
        AuthError.UserNotFound -> R.string.error_invalid_credentials
        AuthError.ProfileMissing -> R.string.error_profile_missing
        AuthError.Unknown -> R.string.error_unknown
    }
}