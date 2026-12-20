package com.example.mobiledev.ui.customer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.mobiledev.R
import com.example.mobiledev.data.local.AppDatabase
import com.example.mobiledev.data.model.Bag
import com.example.mobiledev.data.model.LatLon
import com.example.mobiledev.data.repository.BagRepository
import com.example.mobiledev.data.repository.FavoriteRepository
import com.example.mobiledev.data.repository.ReservationError
import com.example.mobiledev.data.repository.ReservationRepository
import com.example.mobiledev.data.repository.ReviewRepository
import com.example.mobiledev.data.repository.StoreError
import com.example.mobiledev.data.repository.StoreRepository
import com.example.mobiledev.util.ImageUtils
import com.example.mobiledev.util.NetworkUtils
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * ViewModel voor het detailscherm van een pakket (K7) + reserveren (K8 + K9).
 * Het bagId komt uit de navigatie-route "bag/{bagId}" via de SavedStateHandle.
 */
class BagDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val bagId: String = checkNotNull(savedStateHandle["bagId"])

    private val database = AppDatabase.getInstance(application)
    private val bagRepo = BagRepository()
    private val storeRepo = StoreRepository()
    private val reservationRepo = ReservationRepository(database.cachedReservationDao())
    private val favoriteRepo = FavoriteRepository(database.favoriteStoreDao())
    private var favoriteJob: Job? = null
    private val reviewRepo = ReviewRepository()
    private var ratingJob: Job? = null

    private val _state = MutableStateFlow(BagDetailUiState())
    val state: StateFlow<BagDetailUiState> = _state.asStateFlow()

    // De foto maar één keer decoderen (niet bij elke wijziging van het pakket)
    private var decodedPhotoBase64: String? = null
    private var loadedStoreId: String? = null

    init {
        observeBag()
    }

    /** Realtime: reserveert iemand anders, dan daalt "nog over" meteen ook hier (K5). */
    private fun observeBag() {
        viewModelScope.launch {
            bagRepo.observeBag(bagId)
                .catch { _state.update { it.copy(isLoading = false, errorRes = R.string.error_load_bag) } }
                .collect { bag ->
                    if (bag == null) {
                        _state.update { it.copy(isLoading = false, isAvailable = false) }
                    } else {
                        showBag(bag)
                    }
                }
        }
    }

    /** Zet het pakket in de toestand: de foto wordt maar één keer gedecodeerd, het gekozen aantal blijft binnen wat er over is, en bij een nieuwe winkel halen we adres, favoriet en score op. */
    private suspend fun showBag(bag: Bag) {
        val photo = if (bag.photoBase64 != decodedPhotoBase64) {
            decodedPhotoBase64 = bag.photoBase64
            withContext(Dispatchers.Default) { ImageUtils.base64ToImageBitmap(bag.photoBase64) }
        } else {
            _state.value.photo
        }

        _state.update {
            it.copy(
                isLoading = false,
                title = bag.title,
                storeId = bag.storeId,
                storeName = bag.storeName,
                description = bag.description,
                price = bag.price,
                originalValue = bag.originalValue,
                pickupStart = bag.pickupStart.toTimeText(),
                pickupEnd = bag.pickupEnd.toTimeText(),
                quantityLeft = bag.quantityLeft,
                location = bag.location?.let { loc -> LatLon(loc.latitude, loc.longitude) },
                photo = photo,
                isAvailable = bag.canBeReservedAt(System.currentTimeMillis()),
                // gekozen aantal nooit hoger dan wat er nog is (K8)
                quantity = it.quantity.coerceIn(1, maxOf(1, bag.quantityLeft))
            )
        }

        if (bag.storeId != loadedStoreId) {
            loadedStoreId = bag.storeId
            loadStoreAddress(bag.storeId)
            observeFavorite(bag.storeId)
            observeRating(bag.storeId)
        }
    }

    // --- Favoriet (K12) ---

    /** Het hartje volgt Room: is deze winkel een favoriet? */
    private fun observeFavorite(storeId: String) {
        favoriteJob?.cancel()
        favoriteJob = viewModelScope.launch {
            favoriteRepo.observeIsFavorite(storeId).collect { isFavorite ->
                _state.update { it.copy(isFavorite = isFavorite) }
            }
        }
    }

    /** Tik op het hartje: favoriet aan of uit (enkel lokaal, werkt ook offline). */
    fun onToggleFavorite() {
        val s = _state.value
        if (s.storeId.isBlank()) return
        viewModelScope.launch {
            if (s.isFavorite) {
                favoriteRepo.remove(s.storeId)
            } else {
                favoriteRepo.add(s.storeId, s.storeName, s.address.orEmpty())
            }
        }
    }

    /** Het adres staat niet in het pakket, dus vragen we de winkel één keer op. */
    private fun loadStoreAddress(storeId: String) {
        viewModelScope.launch {
            try {
                val store = storeRepo.getStore(storeId) ?: return@launch
                val address = listOf(store.address, "${store.postcode} ${store.city}".trim())
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                _state.update { it.copy(address = address.ifBlank { null }) }
            } catch (e: StoreError) {
                // Geen adres: de rest van het scherm werkt gewoon
            }
        }
    }

    // --- Aantal kiezen (K8) ---

    /** Gekozen aantal +1, maximaal wat er nog over is. */
    fun onIncreaseQuantity() = _state.update {
        it.copy(quantity = minOf(it.quantity + 1, it.quantityLeft), errorRes = null)
    }

    /** Gekozen aantal -1, minimaal 1. */
    fun onDecreaseQuantity() = _state.update {
        it.copy(quantity = maxOf(it.quantity - 1, 1), errorRes = null)
    }

    // --- Reserveren (K8 + K9) ---

    /** Reserveert het gekozen aantal (K8) en toont daarna de ophaalcode (K9). Dat gebeurt niet zonder internet of als het pakket niet meer beschikbaar is. */
    fun reserve() {
        val s = _state.value
        if (s.isReserving || !s.isAvailable) return
        if (!NetworkUtils.isOnline(getApplication<Application>())) {
            _state.update { it.copy(errorRes = R.string.error_no_internet) }
            return
        }

        _state.update { it.copy(isReserving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                val reservation = reservationRepo.reserve(bagId, s.quantity)
                _state.update { it.copy(isReserving = false, reservedCode = reservation.pickupCode) }
            } catch (e: ReservationError) {
                val message = when (e) {
                    ReservationError.NotLoggedIn -> R.string.error_not_logged_in
                    ReservationError.NotAvailable -> R.string.error_bag_not_available
                    ReservationError.NotEnoughLeft -> R.string.error_bag_not_enough_left
                    ReservationError.CannotCancel -> R.string.error_unknown // kan hier niet voorkomen
                    ReservationError.Network -> R.string.error_no_internet
                    ReservationError.Unknown -> R.string.error_unknown
                }
                _state.update { it.copy(isReserving = false, errorRes = message) }
            }
        }
    }

    /** Het venster met de ophaalcode werd gesloten. */
    fun onCodeDialogClosed() = _state.update { it.copy(reservedCode = null, quantity = 1) }

    /** Extra feature "Beoordelingen": realtime gemiddelde score van de winkel. */
    private fun observeRating(storeId: String) {
        ratingJob?.cancel()
        ratingJob = viewModelScope.launch {
            reviewRepo.observeStoreRating(storeId)
                .catch { /* lukt het niet, dan tonen we gewoon geen score */ }
                .collect { rating ->
                    _state.update { it.copy(ratingAverage = rating.average, ratingCount = rating.count) }
                }
        }
    }

    /** Extra feature "Route": er is geen app gevonden om de route te openen. */
    fun onRouteAppMissing() = _state.update { it.copy(errorRes = R.string.error_no_maps_app) }

    /** Tijdstip als "17:00". Zonder tijdstip: "--:--". */
    private fun Timestamp?.toTimeText(): String =
        this?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(it.toDate()) } ?: "--:--"
}
