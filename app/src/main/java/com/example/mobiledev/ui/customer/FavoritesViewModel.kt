package com.example.mobiledev.ui.customer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobiledev.data.local.AppDatabase
import com.example.mobiledev.data.local.FavoriteStore
import com.example.mobiledev.data.repository.FavoriteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Wat het tabblad Favorieten toont: de lijst met favoriete winkels. */
data class FavoritesUiState(
    val isLoading: Boolean = true,
    val favorites: List<FavoriteStore> = emptyList()
)

/** ViewModel voor het tabblad "Favorieten" (K12): leest enkel uit Room. */
class FavoritesViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = FavoriteRepository(AppDatabase.getInstance(application).favoriteStoreDao())

    /** Room-Flow -> UiState. stateIn houdt de laatste waarde bij (ook na rotatie). */
    val state: StateFlow<FavoritesUiState> = repo.observeAll()
        .map { FavoritesUiState(isLoading = false, favorites = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState())

    /** Haalt een winkel uit de favorieten. */
    fun onRemove(storeId: String) {
        viewModelScope.launch { repo.remove(storeId) }
    }
}
