package com.example.mobiledev.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/** Opdrachten voor de tabel met bewaarde adressen (cache van de Nominatim-antwoorden). */
@Dao
interface CachedAddressDao {

    /** Zoekt een bewaard adres op sleutel (afgeronde coördinaten). Geeft null als het er niet staat. */
    @Query("SELECT * FROM cached_addresses WHERE `key` = :key LIMIT 1")
    suspend fun get(key: String): CachedAddress?

    /** Bewaart een adres. Een bestaand adres met dezelfde sleutel wordt vervangen. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(address: CachedAddress)
}
