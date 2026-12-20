package com.example.mobiledev.data.repository

import com.example.mobiledev.data.local.CachedReservation
import com.example.mobiledev.data.local.CachedReservationDao
import com.example.mobiledev.data.model.Bag
import com.example.mobiledev.data.model.Reservation
import com.example.mobiledev.data.model.ReservationStatus
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

/** Fouten bij reserveren en annuleren. De ViewModel zet ze om naar een tekst voor de gebruiker. */
sealed class ReservationError : Exception() {
    object NotLoggedIn : ReservationError()
    object NotAvailable : ReservationError()   // pakket offline of ophaalvenster voorbij
    object NotEnoughLeft : ReservationError()  // iemand anders was sneller
    object CannotCancel : ReservationError()   // ophaalvenster al begonnen of niet meer "reserved"
    object Network : ReservationError()
    object Unknown : ReservationError()
}

/**
 * Alle code voor reservaties:
 * - Firestore (collectie "reservations") = de echte, gedeelde data
 * - Room (CachedReservation) = kopie voor de klant, zodat "Mijn bestellingen" offline werkt (K10)
 */
class ReservationRepository(
    private val cacheDao: CachedReservationDao,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val reservations get() = db.collection("reservations")
    private val bags get() = db.collection("bags")

    // ---------- Klant: mijn bestellingen (K10) ----------

    /** Het scherm "Bestellingen" leest ENKEL uit Room. */
    fun observeCachedOrders(): Flow<List<CachedReservation>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        return cacheDao.observeForCustomer(uid)
    }

    /**
     * Firestore -> Room: bij elke wijziging in Firestore (bv. de handelaar markeert iets als
     * opgehaald) schrijven we de nieuwe lijst naar Room. Loopt zolang de coroutine loopt.
     */
    suspend fun syncMyReservations() {
        val uid = auth.currentUser?.uid ?: return
        reservations
            .whereEqualTo("customerId", uid)
            .snapshots()
            .collect { snapshot ->
                // Offline krijg je soms een (lege) lijst uit de cache van Firestore.
                // Die mag de bestellingen in Room niet wissen: enkel echte serverdata overschrijft.
                if (!snapshot.metadata.isFromCache) {
                    val list = snapshot.toObjects(Reservation::class.java).map { it.toCached() }
                    cacheDao.replaceForCustomer(uid, list)
                }
            }
    }

    /**
     * K11: annuleren zolang het ophaalvenster niet begonnen is. Het pakket komt terug beschikbaar.
     * Ook een transactie: status wijzigen + quantityLeft verhogen gebeurt samen of helemaal niet.
     */
    suspend fun cancel(reservationId: String) {
        val uid = auth.currentUser?.uid ?: throw ReservationError.NotLoggedIn
        val reservationRef = reservations.document(reservationId)
        try {
            db.runTransaction { transaction ->
                val reservation = transaction.get(reservationRef).toObject(Reservation::class.java)
                    ?: throw ReservationError.Unknown
                val pickupStart = reservation.pickupStart
                if (reservation.customerId != uid ||
                    reservation.status != ReservationStatus.RESERVED.value ||
                    pickupStart == null || pickupStart <= Timestamp.now()
                ) throw ReservationError.CannotCancel

                // In een transactie: eerst alles lezen, dan pas schrijven
                val bagRef = bags.document(reservation.bagId)
                val bag = transaction.get(bagRef).toObject(Bag::class.java)

                transaction.update(reservationRef, "status", ReservationStatus.CANCELLED.value)
                if (bag != null) {
                    val newLeft = minOf(bag.quantityLeft + reservation.quantity, bag.quantityTotal)
                    transaction.update(bagRef, "quantityLeft", newLeft)
                }
                null
            }.await()
            // Meteen ook in Room aanpassen (niet wachten op de volgende sync)
            cacheDao.updateStatus(reservationId, ReservationStatus.CANCELLED.value)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    // ---------- Handelaar: ophaalcode controleren (H6) ----------

    /** Zoekt een reservatie in de EIGEN winkel met deze code. null = niet gevonden. */
    suspend fun findByCode(code: String): Reservation? {
        val uid = auth.currentUser?.uid ?: throw ReservationError.NotLoggedIn
        return try {
            reservations
                .whereEqualTo("storeId", uid) // winkel-id = uid van de handelaar
                .whereEqualTo("pickupCode", code.trim().uppercase())
                .limit(1)
                .get()
                .await()
                .toObjects(Reservation::class.java)
                .firstOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** H6: de klant heeft het pakket opgehaald. */
    suspend fun markCollected(reservationId: String) {
        try {
            reservations.document(reservationId)
                .update("status", ReservationStatus.COLLECTED.value)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** Zet een reservatie uit Firestore om naar de kopie die in Room bewaard wordt. */
    private fun Reservation.toCached() = CachedReservation(
        id = id,
        customerId = customerId,
        bagTitle = bagTitle,
        storeName = storeName,
        pickupCode = pickupCode,
        quantity = quantity,
        pickupStart = pickupStart?.toDate()?.time ?: 0L,
        pickupEnd = pickupEnd?.toDate()?.time ?: 0L,
        status = status,
        createdAt = createdAt?.toDate()?.time ?: 0L
    )

    // ---------- Klant: reserveren (K8 + K9) ----------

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
            val saved = reservation.copy(id = reservationRef.id)
            // Meteen in Room, zodat de bestelling direct (en offline) in "Bestellingen" staat
            cacheDao.insertAll(listOf(saved.toCached()))
            return saved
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
