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
import com.example.mobiledev.data.repository.ReviewError
import com.example.mobiledev.data.repository.ReviewRepository
import com.example.mobiledev.util.NetworkUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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

    private val reviewRepo = ReviewRepository()

    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    init {
        observeRoom()
        startSync()
    }

    /** Room -> scherm (werkt ook zonder internet). Elke 30 s opnieuw indelen in actief/vroeger. */
    private fun observeRoom() {
        viewModelScope.launch {
            // Ook de beoordelingen volgen: zo verdwijnt de knop "Beoordeel" meteen na het versturen
            val reviewed = reviewRepo.observeMyReviewedIds().catch { emit(emptySet()) }
            combine(repo.observeCachedOrders(), ticker(), reviewed) { orders, now, reviewedIds ->
                Triple(orders, now, reviewedIds)
            }
                .collect { (orders, now, reviewedIds) ->
                    val items = orders.map { it.toItem(now, reviewedIds) }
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

    /** Elke 30 seconden een nieuw tijdstip, zodat bestellingen vanzelf van actief naar vroeger verhuizen. */
    private fun ticker() = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000)
        }
    }

    /** Zet een bewaarde bestelling om naar een item voor het scherm, met de tijdstippen als tekst en of ze actief, annuleerbaar of te beoordelen is. */
    private fun CachedReservation.toItem(now: Long, reviewedIds: Set<String>): OrderItem {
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
            canCancel = status == ReservationStatus.RESERVED && now < pickupStart,
            canReview = status == ReservationStatus.COLLECTED && id !in reviewedIds,
            isReviewed = status == ReservationStatus.COLLECTED && id in reviewedIds
        )
    }

    /** Zet milliseconden om naar tekst volgens het patroon (bv. "HH:mm"). Zonder tijd: "--". */
    private fun format(pattern: String, millis: Long): String =
        if (millis == 0L) "--" else SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))

    // --- Beoordelen (extra feature) ---

    /** De klant drukte op "Beoordeel": open het venster voor deze bestelling, zonder sterren gekozen. */
    fun onReviewClick(id: String) =
        _state.update { it.copy(reviewOrderId = id, reviewRating = 0, reviewComment = "", messageRes = null) }

    /** Het venster om te beoordelen sluiten zonder te versturen. */
    fun onReviewDismiss() = _state.update { it.copy(reviewOrderId = null) }

    /** De klant koos 1 tot 5 sterren. */
    fun onReviewRatingChange(stars: Int) = _state.update { it.copy(reviewRating = stars) }

    /** De opmerking verandert; we kappen ze af op het maximum van de repository. */
    fun onReviewCommentChange(text: String) =
        _state.update { it.copy(reviewComment = text.take(ReviewRepository.MAX_COMMENT_LENGTH)) }

    /** Beoordeling versturen. Eerst controleren we sterren en internet, daarna slaat de repository ze op. Een fout wordt omgezet naar een melding. */
    fun onReviewSubmit() {
        val current = _state.value
        val id = current.reviewOrderId ?: return
        if (current.reviewRating !in 1..5 || current.isSubmittingReview) return
        if (!NetworkUtils.isOnline(getApplication<Application>())) {
            _state.update { it.copy(reviewOrderId = null, messageRes = R.string.error_no_internet) }
            return
        }
        _state.update { it.copy(isSubmittingReview = true) }
        viewModelScope.launch {
            try {
                reviewRepo.submit(id, current.reviewRating, current.reviewComment.trim())
                _state.update { it.copy(isSubmittingReview = false, reviewOrderId = null, messageRes = R.string.info_review_sent) }
            } catch (e: ReviewError) {
                val message = when (e) {
                    ReviewError.NotCollected -> R.string.error_review_not_collected
                    ReviewError.Network -> R.string.error_no_internet
                    ReviewError.NotLoggedIn -> R.string.error_not_logged_in
                    ReviewError.Unknown -> R.string.error_review_failed
                }
                _state.update { it.copy(isSubmittingReview = false, reviewOrderId = null, messageRes = message) }
            }
        }
    }

    // --- Annuleren (K11) ---

    /** De klant wil annuleren: eerst een bevestiging tonen (K11). */
    fun onCancelClick(id: String) = _state.update { it.copy(confirmCancelId = id, messageRes = null) }

    /** Het bevestigingsvenster sluiten zonder te annuleren. */
    fun onCancelDismiss() = _state.update { it.copy(confirmCancelId = null) }

    /** Annuleert de bestelling na bevestiging (K11). Zonder internet krijgt de klant een melding. */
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
