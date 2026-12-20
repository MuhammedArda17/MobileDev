package com.example.mobiledev.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * De lokale Room-database van de app (één singleton) met de drie tabellen uit de opgave:
 * - CachedAddress: resultaten van reverse geocoding hergebruiken (week 2)
 * - FavoriteStore: favoriete winkels (K12, week 6)
 * - CachedReservation: bestellingen offline tonen (K10, week 6)
 */
@Database(
    entities = [CachedAddress::class, FavoriteStore::class, CachedReservation::class],
    version = 2, // week 6: twee tabellen bij -> versie omhoog
    exportSchema = false
)
/** De lokale Room-database (SQLite) van de app met drie tabellen: bewaarde adressen, favoriete winkels en bewaarde bestellingen. */
abstract class AppDatabase : RoomDatabase() {

    /** Toegang tot de tabel met bewaarde adressen. */
    abstract fun cachedAddressDao(): CachedAddressDao
    /** Toegang tot de tabel met favoriete winkels. */
    abstract fun favoriteStoreDao(): FavoriteStoreDao
    /** Toegang tot de tabel met bewaarde bestellingen. */
    abstract fun cachedReservationDao(): CachedReservationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Geeft de enige database van de app. De eerste keer wordt ze aangemaakt (thread-safe), daarna krijg je steeds dezelfde. */
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mobiledev.db"
                )
                    // tijdens het project: bij een nieuwe versie gewoon opnieuw beginnen
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
