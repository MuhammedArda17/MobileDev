package com.example.mobiledev.ui.customer

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import com.example.mobiledev.data.model.LatLon

/** Alles wat het detailscherm van een pakket toont (K7 + K8 + K9). Zit in de ViewModel -> overleeft rotatie. */
data class BagDetailUiState(
    val isLoading: Boolean = true,
    // --- Pakket (K7) ---
    val title: String = "",
    val storeId: String = "",
    val storeName: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val originalValue: Double = 0.0,
    val pickupStart: String = "",        // "17:00"
    val pickupEnd: String = "",          // "18:30"
    val quantityLeft: Int = 0,
    val location: LatLon? = null,
    val photo: ImageBitmap? = null,
    val address: String? = null,         // komt uit de winkel (apart opgevraagd)
    val isAvailable: Boolean = true,     // false = uitverkocht, offline of ophaalvenster voorbij
    val isFavorite: Boolean = false,     // K12: hartje (uit Room)
    val ratingAverage: Double = 0.0,     // extra: gemiddelde score van de winkel
    val ratingCount: Int = 0,            // extra: aantal beoordelingen (0 = nog geen)
    // --- Reserveren (K8) ---
    val quantity: Int = 1,               // gekozen aantal
    val isReserving: Boolean = false,
    // --- Na reservatie (K9) ---
    val reservedCode: String? = null,    // != null -> venster met de ophaalcode tonen
    @StringRes val errorRes: Int? = null
)
