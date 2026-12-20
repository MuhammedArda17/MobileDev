package com.example.mobiledev.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Een beoordeling van een winkel (extra feature), collectie "reviews".
 * Het document-id is het id van de reservatie: zo kan je een bestelling maar één keer beoordelen.
 */
data class Review(
    @DocumentId val id: String = "",
    val reservationId: String = "",
    val storeId: String = "",
    val customerId: String = "",
    val rating: Int = 0,              // 1 tot 5 sterren
    val comment: String = "",         // optioneel, maximum 300 tekens
    val createdAt: Timestamp? = null
)

/** Gemiddelde score van een winkel. count = 0 betekent: nog geen beoordelingen. */
data class StoreRating(val average: Double = 0.0, val count: Int = 0)

/** Berekent het gemiddelde van de sterren. Ongeldige waarden (buiten 1 tot 5) tellen niet mee. */
fun calculateRating(ratings: List<Int>): StoreRating {
    val valid = ratings.filter { it in 1..5 }
    if (valid.isEmpty()) return StoreRating()
    return StoreRating(average = valid.average(), count = valid.size)
}
