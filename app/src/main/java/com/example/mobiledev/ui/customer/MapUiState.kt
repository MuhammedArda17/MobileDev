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

/** Alles wat het tabblad Kaart toont. [stores] bevat enkel de winkels binnen de gekozen straal; [totalStores] telt ze allemaal, zodat we het verschil kunnen melden. */
data class MapUiState(
    val isLoading: Boolean = true,
    val stores: List<StoreOnMap> = emptyList(),   // enkel de winkels binnen de straal
    val totalStores: Int = 0,                     // alle winkels, ook buiten de straal
    val radiusKm: Int = DEFAULT_RADIUS_KM,        // gekozen straal (slider)
    val myLocation: LatLon? = null,
    val center: LatLon = DiscoverUiState.DEFAULT_CENTER,
    val selectedStoreId: String? = null,     // op welke marker werd getikt
    @StringRes val errorRes: Int? = null
) {
    /** De geselecteerde winkel, of null (bv. als het laatste pakket net weg is). */
    val selectedStore: StoreOnMap? get() = stores.firstOrNull { it.storeId == selectedStoreId }

    companion object {
        const val MIN_RADIUS_KM = 1
        const val MAX_RADIUS_KM = 25
        const val DEFAULT_RADIUS_KM = 5
    }
}
