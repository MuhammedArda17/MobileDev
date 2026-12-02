package com.example.mobiledev.ui.customer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobiledev.R
import com.example.mobiledev.data.local.AppDatabase
import com.example.mobiledev.data.local.CachedReservation
import com.example.mobiledev.data.model.ReservationStatus
import com.example.mobiledev.data.repository.ReservationError
import com.example.mobiledev.data.repository.ReservationRepository
import com.example.mobiledev.util.NetworkUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel voor het tabblad "Bestellingen" (K10 + K11).
 * Het scherm leest ENKEL uit Room. Firestore wordt op de achtergrond naar Room gekopieerd.
 */
class OrdersViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ReservationRepository(AppDatabase.getInstance(application).cachedReservationDao())

    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    init {
        observeRoom()
        startSync()
    }

    /** Room -> scherm (werkt ook zonder internet). Elke 30 s opnieuw indelen in actief/vroeger. */
    private fun observeRoom() {
        viewModelScope.launch {
            combine(repo.observeCachedOrders(), ticker()) { orders, now -> orders to now }
                .collect { (orders, now) ->
                    val items = orders.map { it.toItem(now) }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            active = items.filter { item -> item.isActive }
                                .sortedBy { item -> item.pickupStart }, // eerst op te halen bovenaan
                            past = items.filterNot { item -> item.isActive }
                        )
                    }
                }
        }
    }

    /** Firestore -> Room. Lukt dat niet (bv. geen internet), dan tonen we gewoon wat in Room staat. */
    private fun startSync() {
        _state.update { it.copy(isOffline = !NetworkUtils.isOnline(getApplication<Application>())) }
        viewModelScope.launch {
            try {
                repo.syncMyReservations()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isOffline = true) }
            }
        }
    }

    private fun ticker() = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000)
        }
    }

    private fun CachedReservation.toItem(now: Long): OrderItem {
        val status = ReservationStatus.fromValue(status)
        return OrderItem(
            // Actief = nog gereserveerd en het ophaalvenster is nog niet voorbij
            isActive = status == ReservationStatus.RESERVED && pickupEnd > now,
            id = id,
            bagTitle = bagTitle,
            storeName = storeName,
            pickupCode = pickupCode,
            quantity = quantity,
            pickupDay = format("dd/MM", pickupStart),
            pickupStart = format("HH:mm", pickupStart),
            pickupEnd = format("HH:mm", pickupEnd),
            status = status,
            canCancel = status == ReservationStatus.RESERVED && now < pickupStart
        )
    }

    private fun format(pattern: String, millis: Long): String =
        if (millis == 0L) "--" else SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))

    // --- Annuleren (K11) ---

    fun onCancelClick(id: String) = _state.update { it.copy(confirmCancelId = id, messageRes = null) }

    fun onCancelDismiss() = _state.update { it.copy(confirmCancelId = null) }

    fun onCancelConfirm() {
        val id = _state.value.confirmCancelId ?: return
        _state.update { it.copy(confirmCancelId = null) }
        if (!NetworkUtils.isOnline(getApplication<Application>())) {
            _state.update { it.copy(messageRes = R.string.error_no_internet) }
            return
        }
        _state.update { it.copy(cancellingId = id, messageRes = null) }
        viewModelScope.launch {
            try {
                repo.cancel(id)
                _state.update { it.copy(cancellingId = null, messageRes = R.string.info_order_cancelled) }
            } catch (e: ReservationError) {
                val message = when (e) {
                    ReservationError.CannotCancel -> R.string.error_cannot_cancel
                    ReservationError.Network -> R.string.error_no_internet
                    ReservationError.NotLoggedIn -> R.string.error_not_logged_in
                    else -> R.string.error_unknown
                }
                _state.update { it.copy(cancellingId = null, messageRes = message) }
            }
        }
    }
}
