package com.example.mobiledev.data.repository

import com.example.mobiledev.data.model.Bag
import com.example.mobiledev.data.model.Reservation
import com.example.mobiledev.data.model.ReservationStatus
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

sealed class ReservationError : Exception() {
    object NotLoggedIn : ReservationError()
    object NotAvailable : ReservationError()   // pakket offline of ophaalvenster voorbij
    object NotEnoughLeft : ReservationError()  // iemand anders was sneller
    object Network : ReservationError()
    object Unknown : ReservationError()
}

/** Alle Firestore-code voor reservaties (collectie "reservations"). */
class ReservationRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val reservations get() = db.collection("reservations")
    private val bags get() = db.collection("bags")

    /**
     * K8 + K9: een pakket reserveren.
     * We gebruiken een TRANSACTIE: Firestore leest het pakket, controleert of er nog genoeg over is
     * en schrijft dan in één keer (1) het nieuwe aantal en (2) de reservatie.
     * Reserveren twee klanten tegelijk het laatste pakket, dan lukt het maar voor één van hen.
     */
    suspend fun reserve(bagId: String, quantity: Int): Reservation {
        val uid = auth.currentUser?.uid ?: throw ReservationError.NotLoggedIn
        val bagRef = bags.document(bagId)
        val reservationRef = reservations.document() // nieuw id, nog niets opgeslagen

        try {
            val reservation = db.runTransaction { transaction ->
                val bag = transaction.get(bagRef).toObject(Bag::class.java)
                    ?: throw ReservationError.NotAvailable
                val now = Timestamp.now()
                val pickupEnd = bag.pickupEnd
                if (!bag.active || pickupEnd == null || pickupEnd <= now) throw ReservationError.NotAvailable
                if (quantity < 1 || quantity > bag.quantityLeft) throw ReservationError.NotEnoughLeft

                val newReservation = Reservation(
                    bagId = bagId,
                    storeId = bag.storeId,
                    customerId = uid,
                    quantity = quantity,
                    pickupCode = generatePickupCode(),
                    status = ReservationStatus.RESERVED.value,
                    createdAt = now,
                    bagTitle = bag.title,
                    storeName = bag.storeName,
                    pickupStart = bag.pickupStart,
                    pickupEnd = bag.pickupEnd
                )
                transaction.update(bagRef, "quantityLeft", bag.quantityLeft - quantity)
                transaction.set(reservationRef, newReservation)
                newReservation
            }.await()
            return reservation.copy(id = reservationRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** 6 tekens, zonder tekens die op elkaar lijken (0/O, 1/I). */
    private fun generatePickupCode(): String =
        (1..6).map { CODE_CHARS[random.nextInt(CODE_CHARS.length)] }.joinToString("")

    /** Fouten uit Firebase omzetten naar onze eigen fouten (ook als ze in de transactie gegooid zijn). */
    private fun mapError(e: Exception): ReservationError {
        val cause = e.cause
        return when {
            e is ReservationError -> e
            cause is ReservationError -> cause
            e is FirebaseNetworkException -> ReservationError.Network
            e is FirebaseFirestoreException &&
                e.code == FirebaseFirestoreException.Code.UNAVAILABLE -> ReservationError.Network
            else -> ReservationError.Unknown
        }
    }

    companion object {
        private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val random = SecureRandom()
    }
}
