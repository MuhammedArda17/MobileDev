package com.example.mobiledev.ui.customer

import androidx.annotation.StringRes
import com.example.mobiledev.data.model.LatLon

/** Eén pakket in het kaartje onderaan als je op een winkel tikt. */
data class MapBagItem(
    val id: String,
    val title: String,
    val price: Double,
    val quantityLeft: Int
)

/** Eén winkel met beschikbare pakketten = één marker op de kaart (K4). */
data class StoreOnMap(
    val storeId: String,
    val storeName: String,
    val location: LatLon,
    val bags: List<MapBagItem>
)

data class MapUiState(
    val isLoading: Boolean = true,
    val stores: List<StoreOnMap> = emptyList(),
    val myLocation: LatLon? = null,
    val center: LatLon = DiscoverUiState.DEFAULT_CENTER,
    val selectedStoreId: String? = null,     // op welke marker werd getikt
    @StringRes val errorRes: Int? = null
) {
    /** De geselecteerde winkel, of null (bv. als het laatste pakket net weg is). */
    val selectedStore: StoreOnMap? get() = stores.firstOrNull { it.storeId == selectedStoreId }
}
