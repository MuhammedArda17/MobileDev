package com.example.mobiledev.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Eén reservatie, zoals ze in Firestore staat (collectie "reservations").
 * Verplichte velden: bagId, storeId, customerId, quantity, pickupCode, status, createdAt.
 * bagTitle, storeName, pickupStart en pickupEnd zijn extra en bewust gekopieerd uit het pakket:
 * zo kan "Mijn bestellingen" alles tonen zonder het pakket apart op te vragen.
 */
data class Reservation(
    @DocumentId val id: String = "",
    val bagId: String = "",
    val storeId: String = "",          // = uid van de handelaar (winkel-id = uid)
    val customerId: String = "",
    val quantity: Int = 0,
    val pickupCode: String = "",       // 6 tekens, toont de klant in de winkel (K9)
    val status: String = ReservationStatus.RESERVED.value,
    val createdAt: Timestamp? = null,
    // extra velden (gekopieerd uit het pakket)
    val bagTitle: String = "",
    val storeName: String = "",
    val pickupStart: Timestamp? = null,
    val pickupEnd: Timestamp? = null
)

/** De drie mogelijke statussen van een reservatie. */
enum class ReservationStatus(val value: String) {
    RESERVED("reserved"),
    COLLECTED("collected"),
    CANCELLED("cancelled");

    companion object {
        /** Zet de tekst uit Firestore om naar een status. Onbekend of leeg: RESERVED. */
        fun fromValue(value: String?): ReservationStatus = entries.firstOrNull { it.value == value } ?: RESERVED
    }
}
