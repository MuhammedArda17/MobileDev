package com.example.mobiledev.ui.customer

import com.example.mobiledev.data.model.StoreCategory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests voor DiscoverUiState.hasFilters: bepaalt welke "lege lijst"-melding je ziet. */
class DiscoverUiStateTest {

    @Test
    fun withoutFiltersOrSearch_hasFiltersIsFalse() {
        assertFalse(DiscoverUiState().hasFilters)
    }

    @Test
    fun distanceFilter_countsAsFilter() {
        assertTrue(DiscoverUiState(maxDistanceKm = 5).hasFilters)
    }

    @Test
    fun categoryFilter_countsAsFilter() {
        assertTrue(DiscoverUiState(category = StoreCategory.BAKER).hasFilters)
    }

    @Test
    fun searchText_countsAsFilter() {
        assertTrue(DiscoverUiState(searchQuery = "brood").hasFilters)
    }

    @Test
    fun onlySpacesInSearch_doesNotCountAsFilter() {
        assertFalse(DiscoverUiState(searchQuery = "   ").hasFilters)
    }
}
