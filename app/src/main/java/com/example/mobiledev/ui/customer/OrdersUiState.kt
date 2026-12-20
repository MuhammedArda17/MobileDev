package com.example.mobiledev.ui.customer

import androidx.annotation.StringRes
import com.example.mobiledev.data.model.ReservationStatus

/** Eén bestelling in de lijst, klaar om te tonen. */
data class OrderItem(
    val id: String,
    val bagTitle: String,
    val storeName: String,
    val pickupCode: String,
    val quantity: Int,
    val pickupDay: String,     // "02/12"
    val pickupStart: String,   // "17:00"
    val pickupEnd: String,     // "18:30"
    val status: ReservationStatus,
    val isActive: Boolean,     // gereserveerd en het ophaalvenster is nog niet voorbij
    val canCancel: Boolean,    // K11: enkel zolang het ophaalvenster niet begonnen is
    val canReview: Boolean,    // extra: opgehaald en nog niet beoordeeld
    val isReviewed: Boolean    // extra: al beoordeeld
)

/** Alles wat het tabblad Bestellingen toont: actieve en vroegere bestellingen, de offline-melding en de vensters om te annuleren of te beoordelen. */
data class OrdersUiState(
    val isLoading: Boolean = true,
    val active: List<OrderItem> = emptyList(),   // gereserveerd en nog op te halen
    val past: List<OrderItem> = emptyList(),     // opgehaald, geannuleerd of verlopen
    val isOffline: Boolean = false,              // we tonen de bewaarde kopie uit Room
    val cancellingId: String? = null,            // welke bestelling wordt nu geannuleerd
    val confirmCancelId: String? = null,         // venster "Zeker annuleren?" tonen
    val reviewOrderId: String? = null,           // extra: venster "Beoordeel" tonen voor deze bestelling
    val reviewRating: Int = 0,                   // gekozen sterren (0 = nog niets gekozen)
    val reviewComment: String = "",
    val isSubmittingReview: Boolean = false,
    @StringRes val messageRes: Int? = null
)
