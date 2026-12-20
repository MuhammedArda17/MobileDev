package com.example.mobiledev.data.repository

import com.example.mobiledev.data.model.Bag
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/** Fouten bij het beheren van pakketten. De ViewModel zet ze om naar een tekst voor de gebruiker. */
sealed class BagError : Exception() {
    object NotLoggedIn : BagError()
    object NoStore : BagError()      // handelaar heeft nog geen winkel (H1)
    object Network : BagError()
    object Unknown : BagError()
    object QuantityTooLow : BagError() // aantal lager dan wat al gereserveerd is
    object LockedByReservations : BagError() // titel/ophaaluur kunnen niet meer wijzigen
}

/** Uitkomst van de transactie in updateBag. */
private enum class UpdateResult { OK, QUANTITY_TOO_LOW, LOCKED }

/** Alle Firestore-code voor pakketten (collectie "bags"). */
class BagRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val bags get() = db.collection("bags")

    /** H3 + H4: nieuw pakket opslaan. Geeft het id van het nieuwe document terug. */
    suspend fun createBag(
        title: String,
        description: String,
        price: Double,
        originalValue: Double,
        quantity: Int,
        pickupStart: Timestamp,
        pickupEnd: Timestamp,
        photoBase64: String
    ): String {
        val uid = auth.currentUser?.uid ?: throw BagError.NotLoggedIn
        try {
            // 1) De winkel van deze handelaar opzoeken (één winkel per handelaar)
            val store = db.collection("stores")
                .whereEqualTo("ownerId", uid)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull() ?: throw BagError.NoStore

            // 2) Pakket samenstellen: storeName en location kopiëren we uit de winkel
            val bag = Bag(
                storeId = store.id,
                storeName = store.getString("name") ?: "",
                title = title,
                description = description,
                price = price,
                originalValue = originalValue,
                quantityTotal = quantity,
                quantityLeft = quantity,      // in het begin is er nog niets gereserveerd
                pickupStart = pickupStart,
                pickupEnd = pickupEnd,
                location = store.getGeoPoint("location"),
                category = store.getString("category") ?: "",
                active = true,
                photoBase64 = photoBase64,
                ownerId = uid
            )

            // 3) Opslaan: Firestore maakt zelf een uniek id
            return bags.add(bag).await().id
        } catch (e: CancellationException) {
            throw e // coroutine werd gestopt: gewoon doorgeven
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** H5: realtime alle pakketten van de ingelogde handelaar (nieuwste eerst). */
    fun observeMyBags(): Flow<List<Bag>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        return bags
            .whereEqualTo("ownerId", uid)
            .snapshots() // Flow: geeft een nieuwe lijst bij elke wijziging in Firestore
            .map { snapshot ->
                snapshot.toObjects(Bag::class.java)
                    .sortedByDescending { it.pickupStart } // lokaal sorteren: geen index nodig
            }
    }

    /** K3 + K5: realtime alle actieve pakketten van alle winkels. */
    fun observeAvailableBags(): Flow<List<Bag>> =
        bags
            .whereEqualTo("active", true)
            .snapshots() // nieuwe lijst bij elke wijziging (bv. iemand reserveert het laatste pakket)
            .map { snapshot -> snapshot.toObjects(Bag::class.java) }

    /** K7: één pakket realtime volgen (bv. het aantal "nog over" daalt als iemand reserveert). */
    fun observeBag(bagId: String): Flow<Bag?> =
        bags.document(bagId)
            .snapshots()
            .map { snapshot -> snapshot.toObject(Bag::class.java) }

    /** H7: één pakket ophalen om aan te passen. */
    suspend fun getBag(bagId: String): Bag? = try {
        bags.document(bagId).get().await().toObject(Bag::class.java)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw mapError(e)
    }

    /**
     * H7: pakket aanpassen. In een transactie, zodat een reservatie op hetzelfde
     * moment niet overschreven wordt. Het nieuwe aantal mag niet lager zijn dan
     * wat al gereserveerd is.
     */
    suspend fun updateBag(
        bagId: String,
        title: String,
        description: String,
        price: Double,
        originalValue: Double,
        quantity: Int,
        pickupStart: Timestamp,
        pickupEnd: Timestamp,
        photoBase64: String
    ) {
        val uid = auth.currentUser?.uid ?: throw BagError.NotLoggedIn
        val ref = bags.document(bagId)
        try {
            val result = db.runTransaction<UpdateResult?> { tx ->
                val bag = tx.get(ref).toObject(Bag::class.java)
                if (bag == null || bag.ownerId != uid) {
                    null
                } else {
                    val reserved = bag.quantityTotal - bag.quantityLeft
                    when {
                        quantity < reserved -> UpdateResult.QUANTITY_TOO_LOW
                        // Reservaties bewaren een kopie van titel en ophaaluur: die mogen dan niet meer wijzigen
                        reserved > 0 && (title != bag.title ||
                            pickupStart != bag.pickupStart ||
                            pickupEnd != bag.pickupEnd) -> UpdateResult.LOCKED
                        else -> {
                            tx.update(
                                ref, mapOf(
                                    "title" to title,
                                    "description" to description,
                                    "price" to price,
                                    "originalValue" to originalValue,
                                    "quantityTotal" to quantity,
                                    "quantityLeft" to quantity - reserved,
                                    "pickupStart" to pickupStart,
                                    "pickupEnd" to pickupEnd,
                                    "photoBase64" to photoBase64
                                )
                            )
                            UpdateResult.OK
                        }
                    }
                }
            }.await()
            when (result) {
                UpdateResult.OK -> Unit
                UpdateResult.QUANTITY_TOO_LOW -> throw BagError.QuantityTooLow
                UpdateResult.LOCKED -> throw BagError.LockedByReservations
                null -> throw BagError.Unknown
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** H7: pakket offline halen (active = false) of weer online zetten. */
    suspend fun setBagActive(bagId: String, active: Boolean) {
        try {
            bags.document(bagId).update("active", active).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapError(e)
        }
    }

    /** Zet Firestore- en netwerkfouten om naar een BagError. */
    private fun mapError(e: Exception): BagError = when {
        e is BagError -> e
        e is FirebaseNetworkException -> BagError.Network
        e is FirebaseFirestoreException &&
            e.code == FirebaseFirestoreException.Code.UNAVAILABLE -> BagError.Network
        else -> BagError.Unknown
    }
}
