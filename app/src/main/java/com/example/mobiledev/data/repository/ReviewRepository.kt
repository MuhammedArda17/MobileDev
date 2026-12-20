package com.example.mobiledev.data.repository

import com.example.mobiledev.data.model.Review
import com.example.mobiledev.data.model.ReservationStatus
import com.example.mobiledev.data.model.StoreRating
import com.example.mobiledev.data.model.calculateRating
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

/** Wat er mis kan gaan bij het beoordelen. De ViewModel zet elke fout om naar een tekst voor de gebruiker. */
sealed class ReviewError : Exception() {
    object NotLoggedIn : ReviewError()
    object NotCollected : ReviewError()   // enkel opgehaalde bestellingen kan je beoordelen
    object Network : ReviewError()
    object Unknown : ReviewError()
}

/** Extra feature: klanten beoordelen een winkel (1-5 sterren) nadat ze hun pakket ophaalden. */
class ReviewRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    companion object {
        const val MAX_COMMENT_LENGTH = 300
    }

    /** Realtime gemiddelde score van één winkel. */
    fun observeStoreRating(storeId: String): Flow<StoreRating> = callbackFlow {
        val registration = db.collection("reviews")
            .whereEqualTo("storeId", storeId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val ratings = snapshot?.documents?.mapNotNull { it.getLong("rating")?.toInt() }.orEmpty()
                trySend(calculateRating(ratings))
            }
        awaitClose { registration.remove() }
    }

    /** Alle beoordelingen van één winkel (voor het scherm van de handelaar), realtime. */
    fun observeStoreReviews(storeId: String): Flow<List<Review>> = callbackFlow {
        val registration = db.collection("reviews")
            .whereEqualTo("storeId", storeId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObjects(Review::class.java).orEmpty())
            }
        awaitClose { registration.remove() }
    }

    /** De ids van de bestellingen die de ingelogde klant al beoordeeld heeft. */
    fun observeMyReviewedIds(): Flow<Set<String>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptySet())
        return callbackFlow {
            val registration = db.collection("reviews")
                .whereEqualTo("customerId", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val ids = snapshot?.documents?.mapNotNull { it.getString("reservationId") }.orEmpty().toSet()
                    trySend(ids)
                }
            awaitClose { registration.remove() }
        }
    }

    /** Beoordeling opslaan. Id = reservatie-id, dus een tweede keer beoordelen kan niet. */
    suspend fun submit(reservationId: String, rating: Int, comment: String) {
        val uid = auth.currentUser?.uid ?: throw ReviewError.NotLoggedIn
        if (rating !in 1..5) throw ReviewError.Unknown
        try {
            val reservation = db.collection("reservations").document(reservationId).get().await()
            if (reservation.getString("status") != ReservationStatus.COLLECTED.value) throw ReviewError.NotCollected
            val storeId = reservation.getString("storeId") ?: throw ReviewError.Unknown
            val review = Review(
                reservationId = reservationId,
                storeId = storeId,
                customerId = uid,
                rating = rating,
                comment = comment.take(MAX_COMMENT_LENGTH),
                createdAt = Timestamp.now()
            )
            db.collection("reviews").document(reservationId).set(review).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ReviewError) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            throw if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) ReviewError.Network else ReviewError.Unknown
        } catch (e: Exception) {
            throw ReviewError.Unknown
        }
    }
}
