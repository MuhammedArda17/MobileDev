package com.example.mobiledev.data.repository

import com.example.mobiledev.data.local.FavoriteStore
import com.example.mobiledev.data.local.FavoriteStoreDao
import kotlinx.coroutines.flow.Flow

/** K12: favoriete winkels, enkel lokaal in Room (op dit toestel). */
class FavoriteRepository(private val dao: FavoriteStoreDao) {

    fun observeAll(): Flow<List<FavoriteStore>> = dao.observeAll()

    fun observeIsFavorite(storeId: String): Flow<Boolean> = dao.observeIsFavorite(storeId)

    suspend fun add(storeId: String, name: String, address: String) =
        dao.insert(FavoriteStore(storeId, name, address, addedAt = System.currentTimeMillis()))

    suspend fun remove(storeId: String) = dao.delete(storeId)
}
