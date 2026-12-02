package com.example.mobiledev.ui.customer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobiledev.R
import com.example.mobiledev.data.model.Bag
import com.example.mobiledev.data.model.LatLon
import com.example.mobiledev.data.repository.BagRepository
import com.example.mobiledev.data.repository.CustomerLocation
import com.example.mobiledev.data.repository.LocationError
import com.example.mobiledev.data.repository.LocationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel voor het tabblad "Kaart" (K4 + K5). */
class MapViewModel(application: Application) : AndroidViewModel(application) {

    private val bagRepo = BagRepository()
    private val locationRepo = LocationRepository(application)

    private val _state = MutableStateFlow(
        MapUiState(center = CustomerLocation.current.value ?: DiscoverUiState.DEFAULT_CENTER)
    )
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    // De kaart maar één keer automatisch naar de klant verplaatsen (daarna mag hij zelf schuiven)
    private var centeredOnCustomer = CustomerLocation.current.value != null

    init {
        observeStores()
        observeMyLocation()
    }

    /** K4 + K5: realtime een marker per winkel met minstens één beschikbaar pakket. */
    private fun observeStores() {
        viewModelScope.launch {
            combine(bagRepo.observeAvailableBags(), ticker()) { bags, now -> toStores(bags, now) }
                .flowOn(Dispatchers.Default)
                .catch { _state.update { it.copy(isLoading = false, errorRes = R.string.error_load_bags) } }
                .collect { stores ->
                    _state.update { it.copy(isLoading = false, stores = stores, errorRes = null) }
                }
        }
    }

    /** Pakketten groeperen per winkel. Pakketten zonder locatie kunnen niet op de kaart. */
    private fun toStores(bags: List<Bag>, now: Long): List<StoreOnMap> =
        bags.filter { it.canBeReservedAt(now) && it.location != null }
            .groupBy { it.storeId }
            .map { (storeId, storeBags) ->
                val first = storeBags.first()
                StoreOnMap(
                    storeId = storeId,
                    storeName = first.storeName,
                    location = LatLon(first.location!!.latitude, first.location.longitude),
                    bags = storeBags
                        .sortedBy { it.pickupStart }
                        .map { MapBagItem(it.id, it.title, it.price, it.quantityLeft) }
                )
            }

    /** Elke 30 s: pakketten waarvan het ophaalvenster voorbij is, verdwijnen van de kaart. */
    private fun ticker() = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000)
        }
    }

    /**
     * Eigen locatie: dezelfde als in "Ontdekken" (CustomerLocation).
     * Is er nog geen, maar hebben we wel al toestemming? Dan zoeken we ze zelf op.
     */
    private fun observeMyLocation() {
        viewModelScope.launch {
            CustomerLocation.current.collect { location ->
                if (location == null) return@collect
                _state.update {
                    if (centeredOnCustomer) it.copy(myLocation = location)
                    else it.copy(myLocation = location, center = location)
                }
                centeredOnCustomer = true
            }
        }
        if (CustomerLocation.current.value == null && locationRepo.hasAnyPermission()) {
            viewModelScope.launch {
                try {
                    CustomerLocation.set(locationRepo.getCurrentLocation())
                } catch (e: LocationError) {
                    // Geen locatie: de kaart blijft op Antwerpen, zonder blauwe stip
                }
            }
        }
    }

    fun onMarkerClick(storeId: String) = _state.update { it.copy(selectedStoreId = storeId) }

    fun onCloseStoreCard() = _state.update { it.copy(selectedStoreId = null) }
}
