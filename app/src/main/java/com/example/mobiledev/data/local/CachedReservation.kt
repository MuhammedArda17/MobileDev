package com.example.mobiledev.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * K10: kopie van een reservatie uit Firestore, zodat "Mijn bestellingen" ook offline werkt.
 * Verplichte velden: id, bagTitle, storeName, pickupCode, pickupStart, pickupEnd, status.
 * Extra: customerId (zodat je enkel je eigen bestellingen ziet als er iemand anders inlogt
 * op hetzelfde toestel), quantity en createdAt.
 */
@Entity(tableName = "cached_reservations")
data class CachedReservation(
    @PrimaryKey val id: String,
    val customerId: String,
    val bagTitle: String,
    val storeName: String,
    val pickupCode: String,
    val quantity: Int,
    val pickupStart: Long,     // milliseconden
    val pickupEnd: Long,       // milliseconden
    val status: String,        // "reserved", "collected" of "cancelled"
    val createdAt: Long
)

/** Opdrachten voor de tabel met bewaarde bestellingen (K10), zodat Bestellingen ook offline werkt. */
@Dao
abstract class CachedReservationDao {

    /** Het scherm "Bestellingen" leest ENKEL hieruit (zo werkt het ook offline). */
    @Query("SELECT * FROM cached_reservations WHERE customerId = :customerId ORDER BY pickupStart DESC")
    abstract fun observeForCustomer(customerId: String): Flow<List<CachedReservation>>

    /** Voegt bestellingen toe. Bestellingen met hetzelfde id worden vervangen. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(reservations: List<CachedReservation>)

    /** Wist alle bewaarde bestellingen van één klant. */
    @Query("DELETE FROM cached_reservations WHERE customerId = :customerId")
    abstract suspend fun deleteForCustomer(customerId: String)

    /** Past enkel de status van één bestelling aan, bijvoorbeeld na het annuleren. */
    @Query("UPDATE cached_reservations SET status = :status WHERE id = :id")
    abstract suspend fun updateStatus(id: String, status: String)

    /**
     * Nieuwe lijst uit Firestore -> Room. In één transactie, zodat het scherm
     * nooit even een lege lijst ziet tussen het wissen en het invoegen.
     */
    @Transaction
    open suspend fun replaceForCustomer(customerId: String, reservations: List<CachedReservation>) {
        deleteForCustomer(customerId)
        insertAll(reservations)
    }
}
