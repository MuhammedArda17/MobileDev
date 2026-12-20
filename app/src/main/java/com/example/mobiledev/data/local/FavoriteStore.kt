package com.example.mobiledev.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * K12: een favoriete winkel. Wordt enkel lokaal (op dit toestel) bewaard in Room.
 */
@Entity(tableName = "favorite_stores")
data class FavoriteStore(
    @PrimaryKey val storeId: String,
    val name: String,
    val address: String,
    val addedAt: Long          // tijdstip in milliseconden (om te sorteren)
)

/** Opdrachten voor de favoriete winkels (K12). Ze staan enkel op dit toestel. */
@Dao
interface FavoriteStoreDao {

    /** Alle favorieten, nieuwste eerst. Flow: het scherm wordt vanzelf bijgewerkt. */
    @Query("SELECT * FROM favorite_stores ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteStore>>

    /** Is deze winkel een favoriet? (voor het hartje op het detailscherm) */
    @Query("SELECT EXISTS(SELECT 1 FROM favorite_stores WHERE storeId = :storeId)")
    fun observeIsFavorite(storeId: String): Flow<Boolean>

    /** Voegt een winkel toe aan de favorieten. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(store: FavoriteStore)

    /** Haalt een winkel uit de favorieten. */
    @Query("DELETE FROM favorite_stores WHERE storeId = :storeId")
    suspend fun delete(storeId: String)
}
