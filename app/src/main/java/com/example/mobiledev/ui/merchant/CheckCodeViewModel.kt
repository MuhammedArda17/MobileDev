package com.example.mobiledev.ui.merchant

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobiledev.R
import com.example.mobiledev.data.local.AppDatabase
import com.example.mobiledev.data.model.Reservation
import com.example.mobiledev.data.model.ReservationStatus
import com.example.mobiledev.data.repository.ReservationError
import com.example.mobiledev.data.repository.ReservationRepository
import com.example.mobiledev.util.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Alles wat het scherm "Ophaalcode controleren" toont (H6): de ingetypte code, de gevonden reservatie en de meldingen. */
data class CheckCodeUiState(
    val code: String = "",
    val isSearching: Boolean = false,
    val found: Reservation? = null,          // gevonden reservatie (null = nog niets gezocht)
    val isMarking: Boolean = false,
    @StringRes val errorRes: Int? = null,
    @StringRes val infoRes: Int? = null
)

/** H6: de handelaar controleert de ophaalcode en markeert de reservatie als opgehaald. */
class CheckCodeViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ReservationRepository(AppDatabase.getInstance(application).cachedReservationDao())

    private val _state = MutableStateFlow(CheckCodeUiState())
    val state: StateFlow<CheckCodeUiState> = _state.asStateFlow()

    /** Enkel letters en cijfers, max. 6, altijd in hoofdletters. */
    fun onCodeChange(value: String) {
        val clean = value.filter { it.isLetterOrDigit() }.uppercase().take(CODE_LENGTH)
        _state.update { it.copy(code = clean, found = null, errorRes = null, infoRes = null) }
    }

    /** Zoekt de reservatie met de ingetypte code (H6). De code moet volledig ingevuld zijn. */
    fun search() {
        val s = _state.value
        if (s.isSearching) return
        if (s.code.length != CODE_LENGTH) {
            _state.update { it.copy(errorRes = R.string.error_code_length) }
            return
        }
        if (!isOnline()) return

        _state.update { it.copy(isSearching = true, found = null, errorRes = null, infoRes = null) }
        viewModelScope.launch {
            try {
                val reservation = repo.findByCode(s.code)
                _state.update {
                    it.copy(
                        isSearching = false,
                        found = reservation,
                        errorRes = if (reservation == null) R.string.error_code_not_found else null
                    )
                }
            } catch (e: ReservationError) {
                _state.update { it.copy(isSearching = false, errorRes = e.toStringRes()) }
            }
        }
    }

    /** Zet de gevonden reservatie op "opgehaald" (H6). Dat kan enkel bij de status "gereserveerd" en met internet. */
    fun markCollected() {
        val reservation = _state.value.found ?: return
        if (reservation.status != ReservationStatus.RESERVED.value || _state.value.isMarking) return
        if (!isOnline()) return

        _state.update { it.copy(isMarking = true, errorRes = null) }
        viewModelScope.launch {
            try {
                repo.markCollected(reservation.id)
                _state.update {
                    it.copy(
                        isMarking = false,
                        found = reservation.copy(status = ReservationStatus.COLLECTED.value),
                        infoRes = R.string.info_marked_collected
                    )
                }
            } catch (e: ReservationError) {
                _state.update { it.copy(isMarking = false, errorRes = e.toStringRes()) }
            }
        }
    }

    /** Controleert of er internet is. Zo niet, dan komt er een foutmelding in de toestand. */
    private fun isOnline(): Boolean {
        val online = NetworkUtils.isOnline(getApplication<Application>())
        if (!online) _state.update { it.copy(errorRes = R.string.error_no_internet) }
        return online
    }

    /** Zet een ReservationError om naar de tekst die de handelaar ziet. */
    private fun ReservationError.toStringRes(): Int = when (this) {
        ReservationError.Network -> R.string.error_no_internet
        ReservationError.NotLoggedIn -> R.string.error_not_logged_in
        else -> R.string.error_unknown
    }

    companion object {
        const val CODE_LENGTH = 6
    }
}
