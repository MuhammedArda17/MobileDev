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
abstract class AppDatabase : RoomDatabase() {

    abstract fun cachedAddressDao(): CachedAddressDao
    abstract fun favoriteStoreDao(): FavoriteStoreDao
    abstract fun cachedReservationDao(): CachedReservationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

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
