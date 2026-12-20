package com.example.mobiledev.ui.customer

import com.example.mobiledev.data.model.LatLon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests voor de toestand van het tabblad Kaart (K4) en de straal-slider (K6). */
class MapUiStateTest {

    private val store = StoreOnMap(
        storeId = "s1",
        storeName = "Bakkerij Centrum",
        location = LatLon(51.22, 4.40),
        bags = listOf(MapBagItem("b1", "Brood", 3.5, 2))
    )

    @Test
    fun selectedStore_isFound_whenIdMatches() {
        val state = MapUiState(stores = listOf(store), selectedStoreId = "s1")
        assertEquals("Bakkerij Centrum", state.selectedStore?.storeName)
    }

    @Test
    fun selectedStore_isNull_whenNothingSelected() {
        assertNull(MapUiState(stores = listOf(store)).selectedStore)
    }

    @Test
    fun selectedStore_isNull_whenStoreLeftTheRadius() {
        // De winkel valt weg (slider kleiner gezet): het kaartje mag niet blijven staan
        val state = MapUiState(stores = emptyList(), selectedStoreId = "s1")
        assertNull(state.selectedStore)
    }

    @Test
    fun defaultRadius_isInsideTheSliderRange() {
        assertTrue(MapUiState.DEFAULT_RADIUS_KM in MapUiState.MIN_RADIUS_KM..MapUiState.MAX_RADIUS_KM)
        assertEquals(MapUiState.DEFAULT_RADIUS_KM, MapUiState().radiusKm)
    }
}
